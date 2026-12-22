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
