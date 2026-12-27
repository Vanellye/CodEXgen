# Ɣơ-Q native

All source is Ɣơ (`.og`). `ogc.wasm` is the compiler, built by itself. Run it with any WASI
runtime that needs no JavaScript, such as Wasmtime. Run these in this folder.

Compile a program (it needs `fn main()`, and `runtime.og` at the end):

    cat program.og runtime.og | wasmtime ogc.wasm > program.wasm
    wasmtime program.wasm

Run the tests:

    cat split.og quantum.og test.og runtime.og | wasmtime ogc.wasm > test.wasm
    wasmtime test.wasm

Rebuild the compiler and check that it reproduces itself:

    cat lex.og parse.og compile.og self.og main.og runtime.og | wasmtime ogc.wasm > next.wasm
    cmp ogc.wasm next.wasm

`ogc.wasm` is the seed: keep a copy. Compiled programs never free memory, reserve 1 GB and
have no step limit, so do not run untrusted programs.
