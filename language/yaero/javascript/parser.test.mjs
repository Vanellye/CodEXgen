import test from "node:test";
import assert from "node:assert/strict";
import {parseYaero, tokenizeYaero} from "./parser.mjs";

test("tokenizer preserves UTF-8 byte spans for multibyte glyphs",()=>{
  const source="☆ ⊕ k";
  const tokens=tokenizeYaero(source);
  assert.equal(tokens[0].start,0);
  assert.equal(tokens[1].start,5);
  assert.equal(tokens[2].value,"k");
});
test("parses a Bell-pair scope with typed register and measurement barrier",()=>{
  const source=`§bell_pair {
    let pair: Register[2] = zero_state[2];
    H on pair[0];
    CNOT on pair[0, 1];
    assert normalized(pair);
    let outcome: ClassicalBit = measure pair in computational_basis as outcome ! measurement;
    return ∴(outcome, source_span, transform_digest);
  }`;
  const ast=parseYaero(source);
  assert.equal(ast.body[0].type,"Scope");
  assert.equal(ast.body[0].body[0].type,"Let");
  assert.equal(ast.body[0].body[1].type,"Apply");
  assert.equal(ast.body[0].body[3].type,"Assert");
  assert.equal(ast.body[0].body[4].type,"Let");
  assert.equal(ast.body[0].body[4].value.type,"Measure");
  assert.equal(ast.body[0].body[4].value.irreversible,true);
  assert.equal(ast.body[0].body[5].type,"Return");
});
test("parses inverse, superposition and tensor expressions with precedence",()=>{
  const ast=parseYaero("let state: State[Qubit] = †H ⊗ (zero_state ⊕ one_state);");
  const value=ast.body[0].value;
  assert.equal(value.type,"Tensor");
  assert.equal(value.left.type,"Inverse");
  assert.equal(value.right.type,"Group");
  assert.equal(value.right.values[0].type,"Superposition");
});
test("rejects missing measurement effect and malformed input",()=>{
  assert.throws(()=>parseYaero("measure q in computational_basis as out ! io;"),/measurement effect/);
  assert.throws(()=>parseYaero("§broken { let x: Qubit = ☆;"),/Unclosed scope/);
  assert.throws(()=>parseYaero("let x: Qubit = @;"),/Unexpected character/);
});
test("source byte count is UTF-8 and AST parsing is non-evaluating",()=>{
  const source="let x: Qubit = ☆;";
  const ast=parseYaero(source);
  assert.equal(ast.sourceBytes,new TextEncoder().encode(source).length);
  assert.equal(ast.body[0].value.value,"☆");
});
