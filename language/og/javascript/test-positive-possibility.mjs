import test from "node:test";
import assert from "node:assert/strict";
import { encodeExchange, decodeExchange, interpretSemanticState, validateExchangeVectors } from "./yoro-positive-possibility.mjs";

test("shared positive-possibility vectors and byte-exact round trips", () => {
  assert.equal(validateExchangeVectors(new URL("../test-vectors/yoro-positive-possibility-v1.tsv", import.meta.url)), 5);
});
test("all 256 byte values and source immutability", () => {
  const source = Uint8Array.from({ length: 256 }, (_, i) => i);
  const before = source.slice();
  const exchange = encodeExchange(source);
  assert.deepEqual(source, before);
  assert.deepEqual(decodeExchange(exchange), source);
});
test("rejects forged or incomplete provenance", () => {
  const exchange = encodeExchange(Uint8Array.from([0, 1]));
  const forged = structuredClone(exchange);
  forged.possibilities[0].byte_offset = 1;
  assert.throws(() => decodeExchange(forged), /provenance/);
  const badDigest = { ...exchange, source_sha256: "0".repeat(64) };
  assert.throws(() => decodeExchange(badDigest), /provenance|digest/);
});
test("semantic states retain raw values and receive constructive roles", () => {
  assert.deepEqual(interpretSemanticState({ kind: "signed", value: -7 }), { kind: "signed", raw_value: -7, positive_role: "boundary-signal" });
  assert.equal(interpretSemanticState({ kind: "signed", value: 0 }).positive_role, "origin-reference");
  assert.equal(interpretSemanticState({ kind: "null" }).positive_role, "explicit-absence");
  assert.equal(interpretSemanticState({ kind: "void" }).positive_role, "intentional-no-return");
  assert.equal(interpretSemanticState({ kind: "gap", capacity: 4 }).positive_role, "reserved-capacity");
  assert.equal(interpretSemanticState({ kind: "missing" }).positive_role, "unresolved-input");
  assert.equal(interpretSemanticState({ kind: "bytes", value: new Uint8Array() }).positive_role, "preserved-empty-content");
  assert.throws(() => interpretSemanticState({ kind: "signed", value: 1.5 }));
});
