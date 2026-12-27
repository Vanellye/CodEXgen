# Ŷæṛö Reversible and Quantum-Aware Grammar (Draft 0.2)

**Status:** additive language proposal; experimental grammar profile.  
**Lineage:** inherits symbolic and reversible design goals from Ɣơ/Yoro without rewriting historical encodings or claiming physical quantum execution.

## 1. Design laws

1. **Source preservation:** parsing and lowering never mutate source bytes. Every syntax node retains a source revision and exact byte span, or is marked synthetic.
2. **Reversibility by construction:** a reversible operation declares its inverse and must preserve the declared state space. A transform without a valid inverse is explicitly effectful.
3. **Meaning preservation:** optimization is legal only when the typed semantics are preserved. Cancellation and reordering require proof obligations, not textual resemblance.
4. **Superposition is not uncertainty:** a quantum register denotes a normalized state vector (or an explicitly selected density-operator representation); an unknown classical value is a different type.
5. **Measurement is a boundary:** measurement is an explicit irreversible effect. It cannot be moved across unitary operations or silently erased.
6. **Bounded execution:** dimensions, qubit counts, recursion, shots, and resource budgets are explicit and finite.
7. **Backend neutrality:** the grammar describes mathematical operations. A simulator, quantum device, or classical reference backend is selected separately and recorded.
8. **Provenance:** every derived value carries origin, transform identity/version, and evidence references.

## 2. Lexical and structural symbols

| Symbol | Grammar role | Constraint |
|---|---|---|
| `☆` | explicit zero / absence literal | not missing data |
| `k` | explicit one / presence literal | not interchangeable with boolean true |
| `△(a,b,c)` | ordered triadic relation | exactly three operands |
| `∞` | lazy continuation marker | finite runtime budget required |
| `§name { … }` | lexical scope | grants no ambient authority |
| `a & b` | typed composition | interfaces and types must unify |
| `a → b` | directed derivation | pure unless an effect is declared |
| `∴value` | provenance-bearing result | evidence link required |
| `↔` | bidirectional relation | both directions must be defined |
| `†` | inverse operator marker | only for a proven inverse |
| `⊕` | quantum-state superposition | amplitudes and normalization are typed |
| `⊗` | tensor product | register dimensions must match |
| `⟨…|…⟩` | bra-ket state notation | mathematical state, not a string literal |
| `!` | effect boundary | effects must be named and ordered |

These glyphs are project-local syntax. Their use does not imply physical behavior by itself.

## 3. EBNF core

The following is the normative shape of the draft grammar; implementations may use a different parser internally but must produce equivalent AST structure.

```ebnf
program       = { declaration | statement } ;
declaration   = scope | type_decl | gate_decl | transform_decl ;
scope         = "§", identifier, "{", { statement }, "}" ;
type_decl     = "type", identifier, "=", type_expr, ";" ;
gate_decl     = "gate", identifier, "(", [ parameters ], ")",
                ":", type_expr, "↔", type_expr, block ;
transform_decl= "transform", identifier, "(", [ parameters ], ")",
                ":", type_expr, "→", type_expr, block ;

statement     = let_stmt | compose_stmt | apply_stmt | measure_stmt
              | assert_stmt | return_stmt | effect_stmt ;
let_stmt      = "let", identifier, ":", type_expr, "=", expression, ";" ;
compose_stmt  = expression, "&", expression, ";" ;
apply_stmt    = expression, "on", expression, ";" ;
measure_stmt  = "measure", expression, "as", identifier, "!", effect_set, ";" ;
assert_stmt   = "assert", expression, ";" ;
return_stmt   = "return", expression, ";" ;
effect_stmt   = "!", effect_set, ";" ;

expression    = inverse | superposition | tensor | call | literal
              | identifier | group ;
inverse       = "†", expression ;
superposition= expression, "⊕", expression ;
tensor        = expression, "⊗", expression ;
call          = identifier, "(", [ arguments ], ")" ;
group         = "(", expression, ")" ;
literal       = "☆" | "k" | number | string ;
block         = "{", { statement }, "}" ;
type_expr     = identifier | type_expr, "⊗", type_expr
              | "Qubit" | "Register", "[", integer, "]"
              | "State", "[", type_expr, "]" ;
effect_set    = identifier, { ",", identifier } ;
parameters    = parameter, { ",", parameter } ;
parameter     = identifier, ":", type_expr ;
arguments     = expression, { ",", expression } ;
```

Precedence from tightest to loosest: call/group/inverse; tensor product; superposition; composition; directed derivation. Parentheses are required when an expression could otherwise be read ambiguously. A complete parser must reject malformed arity, undeclared identifiers, invalid types, and unbounded resource declarations with stable diagnostics.

## 4. Quantum type and gate contract

- `Qubit` is a two-dimensional quantum subsystem; `Register[n]` has dimension `2^n`, subject to a configured maximum.
- `State[T]` is distinct from a classical bit, optional value, probability distribution, or unknown value.
- A unitary gate has a typed input and output over the same state space and exposes a mathematically valid adjoint/inverse.
- `H`, `X`, `Z`, and controlled operations such as `CNOT` are named gate declarations or standard-library bindings, not magic parser keywords.
- A gate may be cancelled with its adjoint only when target registers, control conditions, ordering, and intervening effects prove the pair adjacent in the same semantic region.
- Tensor composition requires disjoint or explicitly shared register semantics. Implicit aliasing is rejected.
- Measurement maps a quantum state to a classical outcome under a declared measurement basis and is marked with the `measure … ! measurement` effect. It is not invertible in the language's ordinary execution model.
- Classical randomness, simulator sampling, and physical measurement outcomes must carry distinct provenance labels.

## 5. Reversible transformation and optimization rules

A reversible declaration must provide either a structurally derived inverse or a separately verified inverse declaration. For a transformation (U), validation checks (U^{†}U = I) over the declared finite space (analytically where possible, otherwise with an explicitly bounded verification method and recorded limitations).

Permitted optimization candidates include:
- adjacent self-inverse gate cancellation, e.g. (H H = I), (X X = I), and (CNOT ; CNOT = I), only under matching operands and no intervening effect;
- inverse-pair cancellation (U^{†}U = I) when the inverse contract is verified;
- safe composition/fusion where the resulting operation has the same typed semantics and a proof or reproducible equivalence check;
- commutation/reordering only when the operations are proven to commute on the relevant registers and controls.

Forbidden implicit rewrites:
- crossing a measurement, I/O, randomness, or other declared effect;
- deleting global phase unless the selected semantic profile explicitly treats it as observationally irrelevant;
- treating probability amplitudes as ordinary scalar probabilities;
- converting superposition to a sampled classical value without an explicit measurement;
- changing register order, endianness, basis, precision, or normalization without a versioned conversion record.

## 6. Example

```yaero
§bell_pair {
  let pair: Register[2] = zero_state[2] ;
  H on pair[0];
  CNOT on pair[0, 1];
  assert normalized(pair);
  let readout: ClassicalBit = measure pair in computational_basis
    as outcome ! measurement;
  return ∴(outcome, source_span, transform_digest);
}
```

The example is illustrative syntax. It is not proof that a compiler, simulator, or quantum device backend is implemented.

## 7. IR requirements

The typed IR must represent, at minimum:
- classical scalar, optional, explicit-zero, and explicit-one values as distinct types;
- qubit, register, state-vector, density-operator, gate, and measurement nodes;
- tensor and superposition nodes with dimensions and normalization metadata;
- inverse/adjoint relationships and proof status;
- effect nodes and ordering barriers;
- register identity, operand order, basis, precision, and backend-independent semantics;
- exact source spans, source hash, grammar version, transform version, and evidence references.

Unknown constructs are retained as opaque nodes with diagnostics. They must not be dropped or guessed into executable operations.

## 8. Conformance gates

A conforming implementation must test:
1. parse/print stability and deterministic AST serialization;
2. accepted and rejected grammar corpus, precedence, arity, and ambiguity;
3. source-byte preservation and exact byte-span mapping;
4. type separation for zero, one, boolean, missing, unknown, probability, amplitude, and measured result;
5. inverse laws and gate cancellation on small exhaustive state spaces;
6. tensor dimensions, register order, normalization, and basis conversion;
7. measurement barriers and effect-order preservation;
8. differential comparison against an independent classical state-vector reference;
9. deterministic seeded simulation and explicit shot accounting;
10. bounded resource behavior, malformed input rejection, and provenance completeness.

Passing parser tests does not establish quantum hardware support or quantum advantage. Each such claim requires separate backend evidence and reproducible classical baselines.
