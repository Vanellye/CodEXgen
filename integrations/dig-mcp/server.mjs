import http from "node:http";
import crypto from "node:crypto";
import { pathToFileURL } from "node:url";

const PORT = Number(process.env.PORT || 8787);
const MAX_BODY = 64 * 1024;
const TTL_MS = Math.min(Math.max(Number(process.env.DIG_TRANSIENT_TTL_MS || 300000), 30000), 900000);
const PROTOCOL = "2025-03-26";
const requests = new Map();
const ALLOWED_OPERATIONS = new Set(["verify_source", "validate_contract", "inspect_status"]);

const tools = [
  { name: "dig_runtime_status", description: "Report transient DIG gateway state and capability limits. No operations are executed.", inputSchema: { type: "object", properties: {}, additionalProperties: false } },
  { name: "dig_stage_request", description: "Validate and stage a short-lived, dry-run DIG request. Staging does not execute it.", inputSchema: {
    type: "object",
    required: ["request_id", "operation", "scope", "dry_run"],
    properties: {
      request_id: { type: "string", minLength: 1, maxLength: 80, pattern: "^[A-Za-z0-9._:-]+$" },
      operation: { type: "string", enum: [...ALLOWED_OPERATIONS] },
      scope: { type: "array", minItems: 1, maxItems: 12, items: { type: "string", minLength: 1, maxLength: 120 } },
      source_commit: { type: "string", pattern: "^[0-9a-f]{40}$" },
      dry_run: { type: "boolean", const: true }
    }, additionalProperties: false
  }},
  { name: "dig_get_request", description: "Read the status of a staged request before its short TTL expires.", inputSchema: {
    type: "object", required: ["request_id"],
    properties: { request_id: { type: "string", minLength: 1, maxLength: 80 } }, additionalProperties: false
  }}
];

function rpc(id, result) { return { jsonrpc: "2.0", id, result }; }
function rpcError(id, code, message) { return { jsonrpc: "2.0", id, error: { code, message } }; }
function toolText(value) { return { content: [{ type: "text", text: JSON.stringify(value, null, 2) }] }; }
function authorized(req) {
  const token = process.env.DIG_MCP_BEARER_TOKEN || "";
  if (!token) return false;
  const h = req.headers.authorization || "";
  const candidate = Buffer.from(h.startsWith("Bearer ") ? h.slice(7) : "");
  const expected = Buffer.from(token);
  return candidate.length === expected.length && crypto.timingSafeEqual(candidate, expected);
}
async function readBody(req) {
  const chunks = []; let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > MAX_BODY) throw new Error("Request body too large");
    chunks.push(chunk);
  }
  return JSON.parse(Buffer.concat(chunks).toString("utf8"));
}
function purgeExpired(now = Date.now()) {
  for (const [id, item] of requests) if (item.expires_at_ms <= now) requests.delete(id);
}
function validate(args) {
  const issues = [];
  if (!args || typeof args !== "object" || Array.isArray(args)) return ["arguments must be an object"];
  if (typeof args.request_id !== "string" || !/^[A-Za-z0-9._:-]{1,80}$/.test(args.request_id)) issues.push("request_id must be 1-80 safe identifier characters");
  if (!ALLOWED_OPERATIONS.has(args.operation)) issues.push("operation is not in the transient allowlist");
  if (!Array.isArray(args.scope) || args.scope.length < 1 || args.scope.length > 12 || args.scope.some(s => typeof s !== "string" || !s.trim() || s.length > 120)) issues.push("scope must contain 1-12 non-empty strings of at most 120 characters");
  if (args.source_commit !== undefined && !/^[0-9a-f]{40}$/.test(args.source_commit)) issues.push("source_commit must be a 40-character lowercase Git SHA");
  if (args.dry_run !== true) issues.push("dry_run must be true; transient gateway does not execute operations");
  const allowed = new Set(["request_id", "operation", "scope", "source_commit", "dry_run"]);
  const extra = Object.keys(args).filter(k => !allowed.has(k));
  if (extra.length) issues.push("unknown fields: " + extra.join(", "));
  return issues;
}
function statusOf(item) {
  return { request_id: item.request_id, state: item.state, operation: item.operation, scope: item.scope, source_commit: item.source_commit ?? null, created_at: item.created_at, expires_at: item.expires_at, action_taken: false, execution_enabled: false };
}
async function callTool(name, args) {
  purgeExpired();
  if (name === "dig_runtime_status") return toolText({ service: "eria-dig-transient-gateway", version: "0.2.0", state: "READY_TRANSIENT", ttl_ms: TTL_MS, pending_requests: requests.size, operations: [...ALLOWED_OPERATIONS], execution_enabled: false, persistence: "in-memory only; expires automatically", disabled: ["shell execution", "filesystem writes", "git writes", "network fetch", "hardware", "wallets", "publishing", "arbitrary code"] });
  if (name === "dig_stage_request") {
    const issues = validate(args);
    if (issues.length) return toolText({ accepted: false, state: "REJECTED", issues, action_taken: false });
    if (requests.has(args.request_id)) return toolText({ accepted: false, state: "CONFLICT", issues: ["request_id already exists until expiry"], action_taken: false });
    const now = Date.now();
    const item = { request_id: args.request_id, operation: args.operation, scope: [...args.scope], source_commit: args.source_commit, state: "STAGED_HOLD", created_at: new Date(now).toISOString(), expires_at: new Date(now + TTL_MS).toISOString(), expires_at_ms: now + TTL_MS };
    requests.set(item.request_id, item);
    return toolText({ accepted: true, ...statusOf(item), note: "Staged for review only. No DIG command, repository operation, or external action was executed." });
  }
  if (name === "dig_get_request") {
    if (!args || typeof args.request_id !== "string" || Object.keys(args).some(k => k !== "request_id")) return toolText({ found: false, state: "REJECTED", action_taken: false });
    const item = requests.get(args.request_id);
    return toolText(item ? { found: true, ...statusOf(item) } : { found: false, state: "EXPIRED_OR_UNKNOWN", action_taken: false });
  }
  throw new Error("Unknown tool");
}
async function dispatch(message) {
  const id = message?.id;
  const method = message?.method;
  if (method === "initialize") return rpc(id, { protocolVersion: PROTOCOL, capabilities: { tools: {} }, serverInfo: { name: "eria-dig-transient-gateway", version: "0.2.0" }, instructions: "Transient, authenticated, dry-run-only staging gateway. Staging is not execution or authorization." });
  if (method === "notifications/initialized" || method === "notifications/cancelled") return null;
  if (method === "ping") return rpc(id, {});
  if (method === "tools/list") return rpc(id, { tools });
  if (method === "tools/call") {
    try { return rpc(id, await callTool(message.params?.name, message.params?.arguments ?? {})); }
    catch { return rpcError(id, -32602, "Invalid tool name or arguments"); }
  }
  return rpcError(id, -32601, "Method not found");
}

export function createServer() {
  return http.createServer(async (req, res) => {
    if (req.url === "/health" && req.method === "GET") {
      res.writeHead(200, { "content-type": "application/json", "cache-control": "no-store" });
      return res.end(JSON.stringify({ ok: true, service: "eria-dig-transient-gateway", state: "READY_TRANSIENT", execution_enabled: false }));
    }
    if (req.url !== "/mcp" || req.method !== "POST") {
      res.writeHead(404, { "content-type": "application/json", "cache-control": "no-store" });
      return res.end(JSON.stringify({ error: "not_found" }));
    }
    if (!authorized(req)) {
      res.writeHead(401, { "content-type": "application/json", "www-authenticate": "Bearer", "cache-control": "no-store" });
      return res.end(JSON.stringify({ error: "unauthorized" }));
    }
    const accept = req.headers.accept || "";
    if (!accept.includes("application/json") || req.headers["content-type"]?.split(";")[0] !== "application/json") {
      res.writeHead(406, { "content-type": "application/json" });
      return res.end(JSON.stringify({ error: "accept_and_content_type_must_allow_application_json" }));
    }
    try {
      const message = await readBody(req);
      if (Array.isArray(message)) {
        const replies = [];
        for (const entry of message) { const reply = await dispatch(entry); if (reply) replies.push(reply); }
        if (!replies.length) { res.writeHead(202, { "cache-control": "no-store" }); return res.end(); }
        res.writeHead(200, { "content-type": "application/json", "cache-control": "no-store" });
        return res.end(JSON.stringify(replies));
      }
      const reply = await dispatch(message);
      if (!reply) { res.writeHead(202, { "cache-control": "no-store" }); return res.end(); }
      res.writeHead(200, { "content-type": "application/json", "cache-control": "no-store" });
      return res.end(JSON.stringify(reply));
    } catch (error) {
      res.writeHead(400, { "content-type": "application/json", "cache-control": "no-store" });
      return res.end(JSON.stringify({ error: "bad_request", message: error.message }));
    }
  });
}

// Importing this module for tests or embedding must never start a listener.
// Start the HTTP service only when this file is the process entry point.
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const server = createServer();
  server.listen(PORT, "0.0.0.0", () => console.log("DIG transient gateway listening on :" + PORT));
}
