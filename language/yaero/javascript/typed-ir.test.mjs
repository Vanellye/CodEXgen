import test from "node:test";
import assert from "node:assert/strict";
import {compileYaero,canonicalSerialize,digest,optimizeReversible} from "./typed-ir.mjs";

test("lowers typed register and gate applications into provenance-carrying IR",()=>{
  const source="let pair: Register[2] = zero_state[2]; H on pair[0]; CNOT on pair[0, 1];";
  const result=compileYaero(source);
  assert.equal(result.valid,true,JSON.stringify(result.diagnostics));
  assert.equal(result.ir.body[0].kind,"Bind");
  assert.equal(result.ir.body[1].kind,"ApplyGate");
  assert.equal(result.ir.body[2].gate,"CNOT");
  assert.match(result.ir.source.sha256,/^[a-f0-9]{64}$/);
  assert.equal(result.irSha256,digest(result.ir));
});
test("rejects undeclared names, invalid gate targets and unregistered gates",()=>{
  const result=compileYaero("H on absent[0]; MAGIC on absent[0];");
  assert.equal(result.valid,false);
  assert.ok(result.diagnostics.some(d=>d.code==="E_UNBOUND"));
  assert.ok(result.diagnostics.some(d=>d.code==="E_GATE_UNREGISTERED"));
});
test("keeps measurement explicit and irreversible",()=>{
  const result=compileYaero("let pair: Register[1] = zero_state[1]; measure pair in computational_basis as bit ! measurement;");
  assert.equal(result.valid,true,JSON.stringify(result.diagnostics));
  const measure=result.ir.body[1];
  assert.deepEqual(measure.effects,["measurement"]);
  assert.equal(measure.reversible,false);
});
test("rejects excessive declared resources",()=>{
  const result=compileYaero("let pair: Register[3] = zero_state[3]; measure pair in computational_basis as bit ! measurement;",{maxQubits:2});
  assert.ok(result.diagnostics.some(d=>d.code==="E_RESOURCE_LIMIT"));
});
test("cancels only adjacent identical verified self-inverse gates",()=>{
  const source="let pair: Register[1] = zero_state[1]; H on pair[0]; H on pair[0];";
  const result=compileYaero(source);
  assert.equal(result.valid,true,JSON.stringify(result.diagnostics));
  assert.equal(result.ir.body.filter(n=>n.kind==="ApplyGate").length,0);
  assert.equal(result.ir.optimization.diagnostics[0].code,"O_SELF_INVERSE_CANCEL");
});
test("does not optimize across a measurement barrier",()=>{
  const source="let pair: Register[1] = zero_state[1]; H on pair[0]; measure pair in computational_basis as bit ! measurement; H on pair[0];";
  const result=compileYaero(source);
  assert.equal(result.ir.body.filter(n=>n.kind==="ApplyGate").length,2);
  assert.equal(result.ir.body[2].kind,"Measure");
});
test("canonical serialization is key-order independent",()=>{
  assert.equal(canonicalSerialize({b:2,a:1}),canonicalSerialize({a:1,b:2}));
});
test("unknown classical categories are not conflated with quantum state",()=>{
  const result=compileYaero("let bit: ClassicalBit = ☆;");
  assert.equal(result.valid,false);
  assert.ok(result.diagnostics.some(d=>d.code==="E_TYPE_MISMATCH"));
});

test("accepts explicitly typed state vectors with matching register dimensions",()=>{
  const result=compileYaero("let state: State[Register[2]] = zero_state[2];");
  assert.equal(result.valid,true,JSON.stringify(result.diagnostics));
});
test("accepts registered inverse notation and preserves its direction",()=>{
  const result=compileYaero("let pair: Register[1] = zero_state[1]; †H on pair[0];");
  assert.equal(result.valid,true,JSON.stringify(result.diagnostics));
  const gate=result.ir.body.find(n=>n.kind==="ApplyGate");
  assert.equal(gate.gate,"H");
  assert.equal(gate.inverse,true);
});
test("applies safe cancellation inside lexical scopes without crossing effects",()=>{
  const source="§local { let pair: Register[1] = zero_state[1]; H on pair[0]; H on pair[0]; }";
  const result=compileYaero(source);
  assert.equal(result.valid,true,JSON.stringify(result.diagnostics));
  assert.equal(result.ir.body[0].body.filter(n=>n.kind==="ApplyGate").length,0);
});
