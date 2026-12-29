# Ɣơ-Q native self-hosting CI gate — acceptance specification

Status: approved implementation target; workflow not yet implemented.

## Scope

Add a dedicated, read-only verification job for the existing native compiler under `language/og/quantum/`. The job must not modify `main`, rewrite the seed, change canonical language data, or run arbitrary user-supplied programs.

## Provenance and seed reconstruction

1. Check out the exact commit under test and record its full commit SHA.
2. Verify every source file listed in `MANIFEST.sha256` against its declared SHA-256.
3. Reconstruct `ogc.wasm` only from the committed `ogc-wasm-parts/part-*` payloads, using the documented concatenation and Base64 decoding procedure.
4. Verify the reconstructed seed's exact byte length and SHA-256 against the committed manifest and transport README.
5. Stop immediately on missing parts, malformed Base64, a manifest mismatch, unexpected files, or a seed hash mismatch.

The committed source manifest currently names `ogc.wasm`, while the repository stores its transport payload as split Base64 parts. The workflow must explicitly reconstruct the seed before using it; it must not assume the binary exists as a normal checked-in file.

## Toolchain provenance

Use a pinned Wasmtime release and verify its published checksum or signature against the upstream release provenance before execution. Record the exact version and verified artifact digest. Do not use an unpinned latest release, mutable third-party action tag, or unverified installer.

If an independently verifiable pinned toolchain artifact cannot be obtained, fail the gate rather than silently falling back.

## Self-build and tests

1. Execute only the committed compiler source modules with the verified seed compiler.
2. Build the compiler output into a temporary path.
3. Compare the output byte-for-byte with the reconstructed seed using `cmp`.
4. Compile the committed `split.og`, `quantum.og`, `test.og`, and `runtime.og` test program.
5. Execute only that reviewed, committed test artifact under the pinned Wasmtime runtime.
6. Apply a strict workflow timeout and available process/memory limits.
7. Preserve seed and output hashes, toolchain identity, test output, and commit SHA as CI evidence.

Do not execute arbitrary examples, downloaded programs, artifacts supplied by untrusted pull-request authors, or network-fetched code. Initially trigger the gate only for reviewed pushes to protected `main` and manually dispatched runs against `main`; broaden trigger scope only after a separate threat review.

## Failure conditions

Fail closed on:
- any manifest or seed integrity mismatch;
- missing or extra source parts;
- toolchain provenance failure;
- nonzero compiler or test exit;
- byte-for-byte self-build mismatch;
- timeout or resource-limit breach.

Never overwrite the seed or manifest to make a failed comparison pass. Keep all generated files temporary and preserve the committed seed as the rollback point.

## Threefold Ascension evidence

- **Gas:** bounded runtime, job timeout, and resource usage evidence.
- **Mind state:** stage-specific diagnostics and test output that identify the failed gate.
- **Soulship:** commit-to-source-to-seed-to-output provenance, preserved seed identity, and immutable historical profile boundaries.

## Compatibility

This gate is additive. It must not alter OG/0, unresolved Ɣơ/1, Ɣơ/2, nibble-pair profiles, exchange profiles, canonical alphabets, byte fixtures, or historical decoders. It does not establish a deployed 12-hour scheduler, memory reclamation, execution fuel meter, sandbox, cryptographic implementation, or autonomous recovery system.
