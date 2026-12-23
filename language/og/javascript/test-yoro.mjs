import assert from "node:assert/strict";
import { encodeBytes, decodeBytes, validateVectors } from "./yoro-star-codec.mjs";
import { parse, tokenize } from "./yoro-parser.mjs";

const vectors = new URL("../test-vectors/yoro-star-v2.tsv", import.meta.url);
console.log("JavaScript shared vectors passed:", validateVectors(vectors));
for (let n = 0; n < 256; n++) {
  const bytes = Uint8Array.of(n);
  assert.deepEqual([...decodeBytes(encodeBytes(bytes))], [n]);
}
assert.throws(() => decodeBytes("Ɣơ/2:kkkk"));

const source = '§core { △(☆, k, ∞); "hello" → ∴ result; }';
const ast = parse(source);
assert.equal(ast.type, "Program");
assert.equal(ast.body[0].type, "Scope");
assert.equal(ast.body[0].body[0].type, "Triad");

// Regression: the literal k must not split identifiers beginning with k.
for (const name of ["key", "kind", "k0", "kernel_value"]) {
  assert.deepEqual(tokenize(name), [name]);
  assert.deepEqual(parse(name).body[0], { type: "Identifier", name });
}
assert.deepEqual(parse("k").body[0], { type: "Literal", value: "k" });
assert.deepEqual(parse("☆").body[0], { type: "Literal", value: "☆" });
assert.throws(() => parse("§ { k }"), /scope identifier/u);
assert.throws(() => parse("§scope { k"), /Unclosed scope/u);
assert.throws(() => parse("k @"), /Unexpected character/u);
assert.throws(() => parse("k k"), /Expected ';' between expressions/u);

console.log("JavaScript parser smoke and regression tests passed");
