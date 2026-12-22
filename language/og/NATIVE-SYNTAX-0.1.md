# Ɣơ Native Source Syntax — yoro-native-source/0.1

Status: proposed grammar contract; not yet accepted by a compiler.
This profile is distinct from OG/0 (byte envelope), Ɣơ/2 (AST prototype), and all exchange/codec profiles.

## Design principles

- Explicit types and bounded integers.
- Deterministic evaluation and canonical serialization.
- No implicit coercion, ambient authority or implicit I/O.
- Errors are typed values; malformed input fails closed.
- Effects require declared capabilities.
- Parsing and type-checking never execute source.

## Proposed lexical tokens

Identifiers: ASCII letter or underscore followed by letters, digits or underscore.
Integer literals: unsigned decimal by default; explicit typed constructors for U8/U16/U32/U64 and I8/I16/I32/I64.
Strings: UTF-8 quoted strings with JSON-compatible escapes.
Operators: `=`, `==`, `!=`, `<`, `<=`, `>`, `>=`, `+`, `-`, `*`, `/`, `%`, `&&`, `||`, `!`, `->`, `::`.
Delimiters: `()[]{},;:.<>`.

Ɣơ glyphs remain available as typed literals and profile markers, but existing glyph meanings cannot be reassigned by this source profile.

## Proposed grammar (EBNF)

```ebnf
module       = "language", "Ɣơ/native-0.1", ";",
               "module", identifier, "{", { declaration }, "}" ;
declaration  = type_decl | const_decl | fn_decl | capability_decl ;
type_decl    = "type", identifier, "=", type_expr, ";" ;
              (* enum declarations are type expressions *)
const_decl   = "const", identifier, ":", type_expr, "=", expression, ";" ;
capability_decl = "capability", identifier, "(", [ type_list ], ")", ";" ;
fn_decl      = "fn", identifier, "(", [ parameters ], ")", "->", type_expr, block ;
parameters   = parameter, { ",", parameter } ;
parameter    = identifier, ":", type_expr ;
type_list    = type_expr, { ",", type_expr } ;
type_expr    = identifier | "List", "<", type_expr, ">"
             | "Result", "<", type_expr, ",", type_expr, ">"
             | "Option", "<", type_expr, ">"
             | "enum", "{", identifier, { ",", identifier }, "}" ;
block        = "{", { statement }, "}" ;
statement    = "let", identifier, ":", type_expr, "=", expression, ";"
             | "return", expression, ";"
             | "if", "(", expression, ")", block, [ "else", block ]
             | "for", identifier, "in", expression, block
             | expression, ";" ;
expression   = literal | identifier | call | index | unary | binary | list | "(" , expression , ")" ;
call         = identifier, "(", [ arguments ], ")" ;
index        = expression, "[", expression, "]" ;
arguments    = expression, { ",", expression } ;
unary        = ("!" | "-"), expression ;
binary       = expression, operator, expression ;
list         = "[", [ arguments ], "]" ;
literal      = integer | string | "true" | "false" | "☆" | "k" ;
```

This grammar is intentionally a first contract draft. Precedence is: unary; multiplicative (* / %); additive (+ -); comparisons; equality; &&; ||. Binary operators are left-associative. Integer operations are checked for overflow; division by zero is an error. List indexing is zero-based and bounds checked. Iteration order is list order. Built-ins such as length, map, U8, U16, Ok and Err require typed standard-library signatures. Error propagation, generic inference and canonical AST serialization must be fully specified before compiler acceptance.

## Effect and capability rules

Pure functions are the default. File, network, process, clock, random, hardware, and credential operations are unavailable unless a future module declares a typed capability and receives an explicit scoped grant. The native compiler must reject undeclared effects.

Loops must have statically bounded iteration or consume an explicit finite work budget. No unbounded default loops.

## Conformance requirements

- Golden lexer and parser fixtures.
- AST canonical serialization is byte-stable.
- Type mismatch, overflow, unknown identifier, undeclared capability and malformed syntax reject deterministically.
- Parse-only mode cannot perform effects.
- Fuzzed malformed input cannot crash or exceed declared resource bounds.
- Same source and compiler version produce byte-identical IR.
