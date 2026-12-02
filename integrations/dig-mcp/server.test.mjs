import test from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { createServer } from "./server.mjs";

const token = "test-only-token";
let server, base;
test.before(async () => {
  process.env.DIG_MCP_BEARER_TOKEN = token;
  server = createServer();
  await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
  base = "http://127.0.0.1:" + server.address().port;
});
test.after(async () => { server.closeAllConnections(); await new Promise(resolve => server.close(resolve)); });

async function rpc(body, auth = true) {
  const headers = { "content-type": "application/json", accept: "application/json, text/event-stream" };
  if (auth) headers.authorization = "Bearer " + token;
  const response = await fetch(base + "/mcp", { method: "POST", headers, body: JSON.stringify(body) });
  return { response, body: response.status === 202 ? null : await response.json() };
}
async function call(name, args, id = 20) {
  return rpc({ jsonrpc: "2.0", id, method: "tools/call", params: { name, arguments: args } });
}

test("health endpoint is available without exposing execution", async () => {
  const r = await fetch(base + "/health");
  assert.equal(r.status, 200);
  const body = await r.json();
  assert.equal(body.execution_enabled, false);
});
test("MCP endpoint rejects missing bearer token", async () => {
  const { response } = await rpc({ jsonrpc: "2.0", id: 1, method: "initialize" }, false);
  assert.equal(response.status, 401);
});
test("MCP initialize advertises protocol and tools", async () => {
  const { response, body } = await rpc({ jsonrpc: "2.0", id: 1, method: "initialize", params: { protocolVersion: "2025-03-26", capabilities: {}, clientInfo: { name: "test", version: "1" } } });
  assert.equal(response.status, 200);
  assert.equal(body.result.protocolVersion, "2025-03-26");
  const listed = await rpc({ jsonrpc: "2.0", id: 2, method: "tools/list" });
  assert.deepEqual(listed.body.result.tools.map(x => x.name), ["dig_runtime_status", "dig_stage_request", "dig_get_request"]);
});
test("stages dry-run request transiently and retrieves it", async () => {
  const staged = await call("dig_stage_request", { request_id: "test-001", operation: "verify_source", scope: ["commit-integrity"], dry_run: true }, 3);
  assert.equal(staged.body.result.isError, undefined);
  const value = JSON.parse(staged.body.result.content[0].text);
  assert.equal(value.accepted, true);
  assert.equal(value.state, "STAGED_HOLD");
  assert.equal(value.action_taken, false);
  const fetched = await call("dig_get_request", { request_id: "test-001" }, 4);
  assert.equal(JSON.parse(fetched.body.result.content[0].text).found, true);
});
test("rejects non-dry-run requests and never executes them", async () => {
  const r = await call("dig_stage_request", { request_id: "unsafe-001", operation: "verify_source", scope: ["repo"], dry_run: false }, 5);
  const value = JSON.parse(r.body.result.content[0].text);
  assert.equal(value.accepted, false);
  assert.equal(value.state, "REJECTED");
  assert.equal(value.action_taken, false);
});
test("rejects duplicate staged request IDs without replacing the first request", async () => {
  const args = { request_id: "duplicate-001", operation: "inspect_status", scope: ["ci"], dry_run: true };
  const first = await call("dig_stage_request", args, 6);
  const second = await call("dig_stage_request", args, 7);
  assert.equal(JSON.parse(first.body.result.content[0].text).accepted, true);
  const rejected = JSON.parse(second.body.result.content[0].text);
  assert.equal(rejected.accepted, false);
  assert.equal(rejected.state, "CONFLICT");
  const fetched = await call("dig_get_request", { request_id: "duplicate-001" }, 8);
  assert.equal(JSON.parse(fetched.body.result.content[0].text).state, "STAGED_HOLD");
});
test("rejects unknown fields and malformed source commit identifiers", async () => {
  const extra = await call("dig_stage_request", { request_id: "extra-001", operation: "verify_source", scope: ["repo"], dry_run: true, shell: "echo unsafe" }, 9);
  assert.equal(JSON.parse(extra.body.result.content[0].text).accepted, false);
  const badSha = await call("dig_stage_request", { request_id: "sha-001", operation: "verify_source", scope: ["repo"], source_commit: "not-a-sha", dry_run: true }, 10);
  assert.equal(JSON.parse(badSha.body.result.content[0].text).accepted, false);
});
test("rejects unsupported content negotiation", async () => {
  const response = await fetch(base + "/mcp", { method: "POST", headers: { authorization: "Bearer " + token, "content-type": "text/plain", accept: "text/plain" }, body: "{}" });
  assert.equal(response.status, 406);
});
test("unknown MCP methods return method-not-found", async () => {
  const result = await rpc({ jsonrpc: "2.0", id: 11, method: "resources/list" });
  assert.equal(result.body.error.code, -32601);
});
test("importing the gateway module exits without opening a listener", () => {
  const child = spawnSync(process.execPath, ["--input-type=module", "-e", "await import('./server.mjs')"], { cwd: process.cwd(), timeout: 3000, encoding: "utf8" });
  assert.equal(child.error, undefined, child.error?.message);
  assert.equal(child.status, 0, child.stderr);
});
