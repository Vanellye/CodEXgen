import http from "node:http";
import crypto from "node:crypto";

const PORT = Number(process.env.PORT || 8787);
const TOKEN = process.env.DIG_MCP_BEARER_TOKEN || "";
const MAX_BODY = 1024 * 1024;
const PROTOCOL = "2025-03-26";

const tools = [
  {
    name: "dig_runtime_status",
    description: "Return the status and explicit limits of this DIG compatibility runtime. Does not claim the historical DIG implementation has been recovered.",
    inputSchema: { type: "object", properties: {}, additionalProperties: false }
  },
  {
    name: "dig_validate_envelope",
    description: "Validate a generic DIG request envelope without executing it. Missing authority or evidence is reported as HOLD.",
    inputSchema: {
      type: "object",
      required: ["request_id", "operation", "scope"],
      properties: {
        request_id: { type: "string", minLength: 1 },
        operation: { type: "string", minLength: 1 },
        scope: { type: "array", minItems: 1, items: { type: "string", minLength: 1 } },
        source_commit: { type: "string", pattern: "^[0-9a-f]{40}$" },
        approval_ref: { type: "string" },
        dry_run: { type: "boolean" }
      },
      additionalProperties: false
    }
  }
];

function jsonRpc(id, result) { return { jsonrpc: "2.0", id, result }; }
function errorRpc(id, code, message) { return { jsonrpc: "2.0", id, error: { code, message } }; }
function textResult(value) { return { content: [{ type: "text", text: JSON.stringify(value, null, 2) }] }; }
function authorized(req) {
  if (!TOKEN) return false;
  const header = req.headers.authorization || "";
  const candidate = Buffer.from(header.startsWith("Bearer ") ? header.slice(7) : "");
  const expected = Buffer.from(TOKEN);
  return candidate.length === expected.length && crypto.timingSafeEqual(candidate, expected);
}
async function readBody(req) {
  const chunks = [];
  let size = 0;
  for await (const chunk of req) {
    size += chunk.length;
    if (size > MAX_BODY) throw new Error("Request body too large");
    chunks.push(chunk);
  }
  return JSON.parse(Buffer.concat(chunks).toString("utf8"));
}
function validateEnvelope(args) {
  const allowed = new Set(["request_id", "operation", "scope", "source_commit", "approval_ref", "dry_run"]);
  const extra = Object.keys(args).filter(k => !allowed.has(k));
  const issues = [];
  if (extra.length) issues.push("Unknown fields: " + extra.join(", "));
  if (typeof args.request_id !== "string" || !args.request_id.trim()) issues.push("request_id is required");
  if (typeof args.operation !== "string" || !args.operation.trim()) issues.push("operation is required");
  if (!Array.isArray(args.scope) || args.scope.length === 0 || args.scope.some(x => typeof x !== "string" || !x.trim())) issues.push("scope must be a non-empty array of non-empty strings");
  if (args.source_commit !== undefined && !/^[0-9a-f]{40}$/.test(args.source_commit)) issues.push("source_commit must be a 40-character lowercase Git SHA");
  const authorizedScope = typeof args.approval_ref === "string" && args.approval_ref.trim().length > 0;
  return {
    valid: issues.length === 0,
    decision: issues.length ? "REJECTED" : (authorizedScope ? "REVIEW_REQUIRED" : "HOLD"),
    issues,
    action_taken: false,
    note: "An approval_ref is an unverified reference, not proof of authorization. This validator never executes operations."
  };
}
async function dispatch(message) {
  const { id, method, params = {} } = message;
  if (method === "initialize") {
    return jsonRpc(id, {
      protocolVersion: PROTOCOL,
      capabilities: { tools: {} },
      serverInfo: { name: "eria-dig-mcp-compat", version: "0.1.0" },
      instructions: "Read-only compatibility scaffold. Historical DIG contract is not yet recovered; no external or consequential actions are enabled."
    });
  }
  if (method === "ping") return jsonRpc(id, {});
  if (method === "tools/list") return jsonRpc(id, { tools });
  if (method === "tools/call") {
    const name = params.name;
    const args = params.arguments || {};
    if (name === "dig_runtime_status") {
      return jsonRpc(id, textResult({
        runtime: "eria-dig-mcp-compat",
        version: "0.1.0",
        state: "COMPATIBILITY_SCAFFOLD",
        historical_dig_recovered: false,
        transport: "MCP Streamable HTTP JSON-RPC POST",
        capabilities: ["runtime_status", "request_envelope_validation"],
        disabled: ["shell", "filesystem_mutation", "git_write", "network_fetch", "hardware", "publishing", "arbitrary_code"],
        authorization: "No consequential action is implemented."
      }));
    }
    if (name === "dig_validate_envelope") return jsonRpc(id, textResult(validateEnvelope(args)));
    return errorRpc(id, -32602, "Unknown tool: " + String(name));
  }
  if (method?.startsWith("notifications/")) return null;
  return errorRpc(id, -32601, "Method not found");
}

const server = http.createServer(async (req, res) => {
  if (req.url === "/health" && req.method === "GET") {
    res.writeHead(200, { "content-type": "application/json" });
    return res.end(JSON.stringify({ ok: true, service: "eria-dig-mcp-compat", state: "COMPATIBILITY_SCAFFOLD" }));
  }
  if (req.url !== "/mcp" || req.method !== "POST") {
    res.writeHead(404, { "content-type": "application/json" });
    return res.end(JSON.stringify({ error: "not_found" }));
  }
  if (!authorized(req)) {
    res.writeHead(401, { "content-type": "application/json", "www-authenticate": "Bearer" });
    return res.end(JSON.stringify({ error: "unauthorized" }));
  }
  try {
    const message = await readBody(req);
    if (Array.isArray(message)) {
      const replies = [];
      for (const item of message) {
        const reply = await dispatch(item);
        if (reply) replies.push(reply);
      }
      if (!replies.length) { res.writeHead(202); return res.end(); }
      res.writeHead(200, { "content-type": "application/json" });
      return res.end(JSON.stringify(replies));
    }
    const reply = await dispatch(message);
    if (!reply) { res.writeHead(202); return res.end(); }
    res.writeHead(200, { "content-type": "application/json" });
    return res.end(JSON.stringify(reply));
  } catch (error) {
    res.writeHead(400, { "content-type": "application/json" });
    return res.end(JSON.stringify({ error: "bad_request", message: error.message }));
  }
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`DIG MCP compatibility scaffold listening on :${PORT}`);
});
