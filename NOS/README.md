# NOS — Network of Symbiotic Systems

Status: **foundation specification and integration placeholders**. This branch does not claim that runtime bridges, device agents, encryption services, or recovery automation are already deployed.

NOS is the shared trust and continuity standard for every existing and future bridge in this repository and its connected environments.

## Non-negotiable invariants

1. **Preserve before changing.** Capture an immutable, verifiable checkpoint before reset, migration, repair, or replacement.
2. **Trust is explicit.** No payload, bridge, repository, device, or identity is trusted because it is familiar, newer, or self-asserted.
3. **Open to the standard.** Gates accept traffic that satisfies published policy; they do not provide unrestricted access.
4. **Fail closed for execution, fail safe for continuity.** Unknown or failed verification is quarantined; the last verified state remains available.
5. **No silent mutation.** Repair proposals are separate from source. Human-approved, tested changes are required before promotion.
6. **Least privilege and purpose limitation.** Each bridge receives only the permissions and data needed for its declared purpose.
7. **Evidence over intent inference.** Quarantine decisions use verifiable signals and policy violations, not guesses about a sender's motives.
8. **Reversible evolution.** Every promoted change has provenance, tests, rollback information, and a responsible approver.
9. **Privacy by design.** Minimize collection; do not capture content or metadata merely because it is technically observable.
10. **Human authority remains.** NOS cannot grant itself permissions, rotate its own trust roots, approve its own release, or disable oversight.

## Architecture

- `FOUNDATION/`: versioned standard, trust-root policy, and identity contracts.
- `GATES/`: ingress, egress, reset, release, and policy checks.
- `BRIDGES/`: adapter contract and bridge inventory.
- `CLOAK_DAGGER/`: authorized inspection, evidence handling, and quarantine. No covert interception or unauthorized decryption.
- `RESTORATION/`: non-destructive diagnosis, repair proposals, test gates, and rollback.
- `DEVICE/`: Android and Termux integration contracts.
- `LEDGER/`: append-only, privacy-minimized provenance and decision records.\n- `STREAMS/`: authorized stream discovery, quiet/loud window semantics, audio/scientific stream contracts, frontier observation references, and unknown-origin handling. See [Stream Intelligence](STREAMS/STREAM-INTELLIGENCE.md), [Stream Registry](STREAMS/registry.md), and [Frontier Observations](STREAMS/FRONTIER-OBSERVATIONS.md).
- `EVOLUTION/`: experiments, learning, and promotion rules.

## Lifecycle

`DISCOVER → IDENTIFY → CHECKPOINT → AUTHENTICATE → INSPECT → QUARANTINE OR ACCEPT → RECONCILE → TEST → APPROVE → RELEASE → AUDIT`

A gate remains reachable, but it only admits operations conforming to the active standard. On uncertainty, it holds the operation and preserves the last known-good state.

## Cryptographic baseline

Use maintained, reviewed libraries and platform cryptography. Prefer TLS 1.3 for network transport, authenticated encryption (for example AES-256-GCM or ChaCha20-Poly1305) for stored payloads, Ed25519 signatures where supported, and standardized post-quantum algorithms such as ML-KEM/ML-DSA through vetted implementations when interoperability and platform support are established. Key generation, storage, rotation, revocation, recovery, and compromise response are part of the design—not optional details. Hashes provide integrity fingerprints, not confidentiality or sender authentication.

Do not create bespoke ciphers, multiply algorithms without a threat model, or claim unbreakability. Security claims require explicit assumptions, independent review, and tests.

## Implementation status

This branch establishes documentation and stable integration placeholders. Runtime adapters, Android Keystore wiring, Termux service integration, automated scanners, and recovery executors remain **planned** until implemented and tested in their own modules. See [Bridge Registry](BRIDGES/registry.yaml) and [Integration Plan](INTEGRATION-PLAN.md).
