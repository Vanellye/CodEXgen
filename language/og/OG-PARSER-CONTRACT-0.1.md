# Ɣơ Parser Contract 0.1 (Experimental)

**Status:** Draft conformance contract; not a frozen language standard.  
**Profile:** Grammar prototype v2 only. This document does not define OG/0, Ɣơ/1, Ɣơ/2 byte encoding, or ERIA wire compatibility.  
**Purpose:** Give future native Ɣơ parser implementations a bounded, testable syntax contract without promoting the current JavaScript prototype into the target runtime.

## 1. Non-goals

- No evaluation, interpretation, compilation, code generation, filesystem access, network access, or process launch.
- No claim that this grammar is the complete Ɣơ language.
- No inference that the symbolic literal ∞ permits unbounded resource consumption.
- No conflation of ☆ with a physically absent value or a dropped zero byte. Its meaning is only the grammar-prototype literal.
- No Ɣơ/1 recovery or profile promotion.

## 2. Lexical rules

The source is Unicode text. The implementation must reject malformed Unicode input and enforce an implementation-defined maximum source byte length before tokenization.

Whitespace separates tokens and is otherwise ignored. Quoted strings use JSON-compatible string escaping and must decode to valid Unicode scalar sequences.

Reserved glyph tokens are ☆, k, ∞, △, §, ∴, &, and →.

Identifiers match [A-Za-z_][A-Za-z0-9_]*.

**Longest-match rule:** scan an entire identifier before classifying reserved word-like tokens. The exact token k is the literal; key, kind, and kernel_value are identifiers. Reserved glyphs are single-token symbols and cannot be embedded in identifiers.

Punctuation tokens are { } ( ) , ;. Any unrecognized character is a lexical error with a source offset. No token may be silently skipped.

## 3. Grammar (EBNF)

    program      = [ expression, { ";", expression }, [ ";" ] ] ;
    expression   = primary, { ( "&" | "→" ), primary } ;
    primary      = "☆" | "k" | "∞" | string | identifier
                 | "△", "(", expression, ",", expression, ",", expression, ")"
                 | "∴", primary
                 | "§", identifier, "{", [ expression, { ";", expression }, [ ";" ] ], "}" ;
    string       = JSON-compatible quoted string ;
    identifier   = letter, { letter | digit | "_" } ;

The grammar is intentionally small. It has no numeric literals, declarations, assignment, functions, loops, imports, mutation, I/O, or implicit host-language expressions.

& and → are parsed as left-associative chains at the same precedence in this experimental contract. A later grammar version may introduce precedence only through a versioned change with new fixtures. ∴ consumes one primary, not an unbounded remainder of the enclosing expression.

## 4. AST contract

Every successful parse returns a Program node with a body array. Node shapes:

- Literal: { type, value }, where value is exactly ☆, k, or ∞.
- Identifier: { type, name }.
- String: { type, value }, decoded from JSON string syntax.
- Triad: { type, items }, exactly three expressions in source order.
- Derived: { type, expression }, containing one primary.
- Scope: { type, name, body }.
- Compose: { type, left, right }.
- Transform: { type, left, right }.

The future native parser must add source spans to every node and preserve the source digest. The legacy AST shape is retained for compatibility tests; spans are an explicit native-parser requirement rather than an invented property of the old prototype.

## 5. Fail-closed behavior

Reject:
- unknown characters and malformed strings;
- missing operands or delimiters;
- a scope without a valid identifier;
- an unclosed scope;
- a triad with other than three expressions;
- unexpected adjacent expressions without a semicolon;
- source, token, nesting, or AST sizes exceeding configured limits.

The parser must return a structured diagnostic with stable error code, source offset/span when available, and a concise message. It must not repair or guess malformed input.

## 6. Required conformance cases

Positive cases:
- empty program;
- each reserved literal independently;
- identifiers key, kind, k0, and kernel_value;
- exact literal k;
- empty and non-empty scopes;
- triads with three ordered expressions;
- escaped JSON-compatible strings;
- composition and transformation chains;
- optional trailing semicolon.

Negative cases:
- unknown character;
- malformed escape or unterminated string;
- missing scope identifier;
- unclosed scope;
- missing triad argument or extra triad argument;
- missing operator operand;
- adjacent expressions without semicolon;
- deeply nested input beyond configured limit;
- source exceeding configured byte limit.

Every fixture must specify source bytes, expected AST or stable diagnostic code, and a fixture digest. Positive and negative corpora remain separate and versioned.

## 7. Implementation authority and migration

The current JavaScript parser is a legacy syntax prototype and regression reference only. It is not the native Ɣơ compiler, runtime, or Android application implementation. The new native parser must be authored in the approved Ɣơ toolchain and independently tested against this contract.

Do not delete or rewrite OG/0, Ɣơ/1, Ɣơ/2, or ERIA fixtures. The unresolved Ɣơ/1 profile remains unresolved until original source and exact historical fixtures meet the source-recovery acceptance gate.

No Kotlin or Python application/runtime dependency may be introduced into the target product path. Historical adapters may remain in compatibility CI until their responsibilities are replaced and independently reviewed.
