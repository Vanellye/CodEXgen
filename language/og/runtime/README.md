# Ɣơ runtime seed primitives

Status: experimental bootstrap foundation; not a VM, scheduler service, or production runtime.

The `lifecycle.py` module introduces four small, pure components:

- **Deterministic phase selection:** maps monotonic elapsed nanoseconds to a 12-hour hard-work / 12-hour soft-work cycle. It does not read wall-clock time, so daylight-saving changes cannot alter phase boundaries.
- **Finite resource accounting:** immutable CPU, memory, I/O, and worker-slot budgets. Debits return a new budget and reject negative or over-limit usage.
- **Typed capability grants:** named capabilities require an exact declared scope. There are no ambient grants and no filesystem, network, process, or credential operations.
- **Lifecycle transition guard:** a small explicit state graph for boot, sensing, work, repair, verification, and hibernation. Repair must pass through verification before returning to work.

## Current limitations

This seed does not create threads, enforce operating-system resource limits, persist checkpoints, schedule real jobs, authenticate grants, or execute Ɣơ source. The resource values are accounting units, not kernel-enforced quotas. Capability grants are in-memory policy values, not cryptographic credentials. The module is intentionally deterministic and side-effect free.

## Next implementation gates

1. Define the canonical typed IR and stable runtime event schema.
2. Add a deterministic event queue with bounded work per tick and explicit cancellation.
3. Add checkpoint serialization with content hashes, schema versions, and corruption tests.
4. Add a capability verifier tied to signed module manifests; deny by default.
5. Add fault-injection, replay, and differential tests.
6. Port the accepted semantics into the minimal systems-language bootstrap, then implement the native Ɣơ compiler and require two byte-identical self-hosted builds.

Do not treat this seed as proof of self-maintenance, self-hosting, cryptographic security, or production readiness. Preserve all existing language profiles and canonical fixtures.

## Polyform semantic exchange

The additive `yoro-polyform-exchange/0.1` prototype provides lossless representation transforms:

- **Anagram / permutation:** reorder bytes with a complete, explicit inverse-position map.
- **Reverse:** a convenience permutation that reverses byte order.
- **Flip:** bitwise complement each byte; applying the complement again restores it.
- **Intertwine:** keep multiple named strands independently reversible.
- **Exchange:** each form restores to the same canonical source byte sequence and is checked against its SHA-256 digest.

The transformations are not semantic equivalence for arbitrary programs. They establish byte-for-byte identity for the supplied payload. A future typed IR must separately prove that source-level rewrites preserve program meaning.

### Tamper resistance and privacy

Unsigned forms detect accidental or unauthenticated modification through the source digest, but a digest alone does not stop an attacker from replacing both data and digest. When a caller supplies an external secret key of at least 32 bytes, the prototype adds HMAC-SHA-256 authentication and rejects altered forms or missing/wrong keys. Keys are never embedded in the form.

This module does not encrypt payloads, hide metadata, or make artifacts undiscoverable. Confidentiality requires a separately reviewed authenticated-encryption envelope, key lifecycle, access control, and auditable authorization. The intended protection is against unauthorized reading and modification—not evasion of legitimate monitoring.

## Quantum Root research profile QBR/0.1

The additive `qbr.py` module defines typed provider contracts for hardware identity attestation and physical entropy. It validates challenge binding, provider identity, policy, source identity, exact output length, and health status. Unit tests use fake providers only. No hardware identity module, quantum random-number generator, post-quantum signature implementation, or QPUF is integrated. See `QUANTUM-ROOT-RESEARCH-0.1.md` for the complete research boundary and promotion gates.
