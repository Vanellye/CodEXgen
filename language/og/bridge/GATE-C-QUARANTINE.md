# Gate C Quarantine — 2026-12-16

**Authority:** GATE-C-QUARANTINE-2026-12-16  
**State:** QUARANTINED / FROZEN  
**Mode:** DENY ALL BRIDGE TRANSMISSION AND NETWORK HANDSHAKES

The controlling quarantine supersedes every earlier operational status and rollout claim for Gate C-dependent work.

## Enforced in the default branch

- sqeib.quarantine.py defines the immutable frozen policy.
- Bridge.transmit() fails closed before packet creation or channel send.
- DurableBridge construction fails closed before creating directories or SQLite stores.
- The Genesis38 feature branch also blocks its automation-core HTTP server before listener startup.
- The CodEXgen feature branch blocks SQEIB TCP server/client startup before database creation, socket binding, or peer connection.

## Preserved

All earlier commits, packet formats, keys, stores, lineage records, tests, and source files remain in history. Historical operational tests are explicitly skipped as active tests; new quarantine tests assert that no bridge transmission or durable store creation occurs. No historical source or evidence is purged.

## Future rule

No Gate C-dependent implementation, bridge, route, adapter, packet exchange, peer-sync, handshake, deployment, merge, or credential grant is authorized. Read-only inventory, evidence preservation, independent review, and non-operational replacement-gate design are allowed. No environment variable or request can unfreeze the policy.

A replacement must be built independently from reviewed contracts, least-privilege identity, explicit human approval, bounded execution, independent audit, replay protection, backup/restore, and rollback. No old keys, tokens, handshakes, routes, or approvals transfer.

## Coverage limit

These source guards cover the default branch and named feature branches in the connected repositories. They do not stop already-running external processes, remote deployments, private clones, forks, or services outside these repositories. Those require separate inventory and operator shutdown verification.
