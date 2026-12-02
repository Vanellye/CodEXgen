import test from "node:test";
import assert from "node:assert/strict";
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
  const staged = await rpc({ jsonrpc: "2.0", id: 3, method: "tools/call", params: { name: "dig_stage_request", arguments: { request_id: "test-001", operation: "verify_source", scope: ["commit-integrity"], dry_run: true } } });
  assert.equal(staged.body.result.isError, undefined);
  const value = JSON.parse(staged.body.result.content[0].text);
  assert.equal(value.accepted, true);
  assert.equal(value.state, "STAGED_HOLD");
  assert.equal(value.action_taken, false);
  const fetched = await rpc({ jsonrpc: "2.0", id: 4, method: "tools/call", params: { name: "dig_get_request", arguments: { request_id: "test-001" } } });
  assert.equal(JSON.parse(fetched.body.result.content[0].text).found, true);
});
test("rejects non-dry-run requests and never executes them", async () => {
  const r = await rpc({ jsonrpc: "2.0", id: 5, method: "tools/call", params: { name: "dig_stage_request", arguments: { request_id: "unsafe-001", operation: "verify_source", scope: ["repo"], dry_run: false } } });
  const value = JSON.parse(r.body.result.content[0].text);
  assert.equal(value.accepted, false);
  assert.equal(value.state, "REJECTED");
  assert.equal(value.action_taken, false);
});
