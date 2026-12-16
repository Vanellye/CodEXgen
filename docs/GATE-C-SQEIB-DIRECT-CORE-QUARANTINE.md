# SQEIB Direct-Core Quarantine Review

**Authority:** GATE-C-QUARANTINE-2026-12-16  
**Status:** SOURCE-LEVEL GUARDS ON AUDIT BRANCH; PR REQUIRED  
**Base:** `feature/yoro-og-contract-authority-20261212`

## Gap found

The older SQEIB feature branch guarded the demo server and client entry points, but direct construction and use of the underlying Python classes remained possible. In particular, the in-memory `Bridge`, `Endpoint`, `ClassicalChannel`, `LineageStore`, `DurableEndpoint`, and `DurableBridge` APIs were not all covered by the demo entry-point guard.

The direct `two_process_demo.py` launcher could also spawn a child process before the child reached its own server/client guard. Direct helper calls could create SQLite stores or identity files.

## Audit-branch controls

The audit branch adds fail-closed checks before:
- `Bridge` and `DurableBridge` construction;
- `Endpoint.emit`, `Endpoint.receive`, and `Bridge.transmit`;
- classical-channel packet send;
- `LineageStore` construction and append;
- `DurableEndpoint` construction, emit, receive, outcome recording, and peer reconciliation;
- direct endpoint helper construction and identity load-or-create;
- two-process launcher spawn;
- identity generation, signing, rotation, and private key/keyring file creation.

Read-only verification of existing lineage and signature records remains available for evidence review. Cleanup/close methods remain available so existing resources can be closed safely.

## Historical test handling

Historical operational tests remain in source and Git history but are marked skipped under quarantine. New tests assert that direct construction, packet operations, key creation, and process launch raise `GateCQuarantined` before creating files, directories, sockets, or child processes.

## Verification boundary

The new workflow compiles the SQEIB modules and runs the complete bridge test directory. Passing CI will prove these tested source paths fail closed on this branch. It will not prove that every fork, clone, deployment, or device copy is stopped. The audit branch must be reviewed and merged into the feature branch before this specific fix applies there.

No historical data, keys, source, or packet records are deleted or rewritten. No SQEIB script or server was executed during this review.
