# 7'OG Background Security Plane and Cellular Bearer Architecture

Status: approved architecture target; implementation, live monitoring, carrier access, and enforcement are not yet deployed.

## Purpose

Build a persistent, resource-bounded background security plane for the 7'OG network. It observes authorized device and bearer telemetry, authenticates roundstream traffic, detects integrity and policy anomalies, and applies narrowly scoped, reversible enforcement. A companion control/editor application manages policies, identities, diagnostics, firmware/software packages, and reviewable changes.

This specification does not authorize access to carrier infrastructure, other people's devices, private communications, or radio spectrum. It does not create cellular spectrum or bypass a mobile network operator. Cellular service uses an authorized modem/SIM/eSIM and the operating system or carrier-supported interfaces.

## 1. Components

### A. Background Security Service

- Runs as an OS-managed service with explicit user/operator enrollment and visible status.
- Uses least-privilege permissions and platform-supported lifecycle, battery, and network APIs.
- Maintains a bounded local event queue; applies backpressure and drops only non-security telemetry under documented policy.
- Collects only necessary metadata and user-authorized payload evidence.
- Stores security events in an append-only, integrity-protected journal with retention controls.
- Supports offline operation; buffers signed events and synchronizes when an authorized path returns.
- Uses health checks, watchdog recovery, and a safe degraded mode. It must not hide from the OS, evade user controls, or persist through uninstall/revocation.

### B. 7'OG Unified Bearer Interface

Expose a single versioned 7'OG envelope over independently managed bearer adapters:

- cellular data through authorized Android/iOS system APIs and modem-provided status;
- Wi-Fi and Ethernet where explicitly enabled;
- offline/local transport for device-to-device or loopback testing.

Each adapter reports availability, authenticated peer status, measured latency, loss, throughput, cost/roaming state where available, and resource ceilings. The selector chooses only among authorized bearers using measured quality and policy. It must not spoof identities, modify carrier settings, transmit on unauthorized frequencies, or claim a bearer is available without a successful authenticated probe.

The common envelope binds protocol version, sender, recipient, session, sequence, nonce, expiry, payload digest, provenance, purpose, capability request, and authorization reference. Bearer changes do not change message identity or reset replay protection.

### C. Integrity and Intent Monitor

- Verify identity/signature, recipient binding, digest, schema, expiry, sequence, nonce, authorization, and capability before admission.
- Keep durable replay state; fail closed if it is unavailable or corrupted.
- Compare declared purpose with requested operation and observed behavior.
- Flag unexplained destinations, transformations, privilege changes, anomalous volume/timing, repeated failures, and policy conflicts.
- Classify events as verified, permitted-but-unusual, ambiguous, or suspected-malicious with evidence and uncertainty.
- Quarantine ambiguous/suspected-malicious payloads. Preserve original bytes and metadata; never execute or forward quarantined content.
- Permit automatic reversible containment only within a pre-authorized policy envelope (for example, isolate a local session or pause a specific adapter). Destructive cleanup, account/device lockout, key rotation that could strand owners, data deletion, firmware flashing, and network-wide blocking require explicit human approval.
- Provide immediate override, appeal/review, and rollback paths. No covert monitoring or undisclosed collection.

### D. Policy Studio / Editor

A companion app provides:
- typed policy and capability editor with schema validation;
- identity, certificate, key-reference, and trust-root status views (private keys remain in platform keystores/HSMs; never export secrets into logs);
- roundstream event timeline and evidence viewer;
- quarantine inspection with safe, non-executing previews;
- bearer status and health diagnostics;
- signed configuration diff, staged rollout, approval, rollback, and audit history;
- firmware/software package inventory and signature verification;
- offline authoring and later authenticated synchronization.

The editor must not directly rewrite canonical Ɣơ records or trust anchors. Changes are proposed, diffed, signed, reviewed, and applied through versioned contracts.

### E. Software/Firmware Update Manager ("smoothware")

- Accept only signed packages from configured, authorized origins.
- Verify publisher identity, package digest, version, target hardware, dependency constraints, and anti-rollback policy.
- Stage updates in an inactive slot or isolated workspace where supported.
- Require device compatibility checks, battery/power checks, and a recovery image or documented rollback.
- Activate only after explicit approval; verify post-install health and retain prior known-good version.
- Never flash modem/baseband firmware, alter carrier provisioning, or change radio parameters as part of this generic manager. Those operations require manufacturer/operator-supported tooling and separate explicit authorization.

## 2. Background operation and autonomy boundaries

Autonomy is enabled for observation, correlation, alerting, rate limiting, and narrowly scoped reversible containment when all policy predicates are met. It is not unrestricted authority.

| Action | Default authority |
|---|---|
| Collect minimum authorized health/security telemetry | Automatic, enrolled device only |
| Verify envelopes and detect replay/tampering | Automatic |
| Alert and preserve evidence | Automatic |
| Quarantine an untrusted message before execution/forwarding | Automatic |
| Pause a single suspicious local session or bearer | Automatic only under a signed, pre-approved policy with expiry and rollback |
| Change trust roots, identities, privileges, or consent | Human approval |
| Delete evidence, erase data, lock accounts/devices, or block network-wide traffic | Human approval |
| Install application or firmware updates | Human approval after verification |
| Modify carrier settings, radio firmware, spectrum use, or operator network | Out of scope absent operator/manufacturer authorization |

The owner can inspect, pause, revoke, and uninstall the service through normal OS controls. The service must not conceal itself or override platform security controls.

## 3. Event pipeline

1. **Observe:** obtain only enrolled-device telemetry from supported APIs.
2. **Normalize:** convert events into versioned typed records; preserve source metadata.
3. **Authenticate:** verify device identity and event attestation where supported.
4. **Correlate:** connect session, bearer, identity, policy, and sequence context.
5. **Evaluate:** run deterministic integrity checks and explainable policy rules.
6. **Contain:** quarantine or apply only authorized reversible controls.
7. **Record:** append event, evidence, rule version, decision, confidence, and action result to the journal.
8. **Review:** surface a human-readable explanation and remediation proposal.
9. **Recover:** restore the last known-good policy/configuration after verified rollback checks.

## 4. Data and privacy boundaries

- Default to metadata-first monitoring; inspect content only when explicitly authorized and necessary for a defined security purpose.
- Encrypt stored event data and authenticated transport; separate keys by purpose and device.
- Minimize retention, support export/deletion according to owner policy and legal requirements, and record access to sensitive evidence.
- Never collect credentials, private keys, or unrelated personal content into ordinary telemetry.
- No monitoring of third-party devices or networks without their authorization.

## 5. Failure behavior

- Missing identity, signature, authorization, durable nonce storage, or integrity verification: reject or quarantine.
- Loss of all bearers: enter offline mode; retain bounded local evidence and do not pretend remote monitoring is active.
- Queue exhaustion: preserve security-critical records; apply documented backpressure and alert.
- Monitor crash: OS watchdog may restart the enrolled service; repeated crash enters safe degraded mode and notifies the owner.
- Policy conflict or uncertain intent: no privileged action; quarantine or alert according to signed policy.
- Failed update or health check: rollback to known-good package/configuration.

## 6. Verification gates

Before enabling a background service:
- unit and property tests for envelope parsing, signature binding, digest checks, nonce uniqueness, replay, expiry, and sequence handling;
- adversarial tests for identity substitution, malformed payloads, oversized messages, privilege escalation, hidden destinations, and policy bypass;
- adapter tests using mocks and loopback first, then an explicitly authorized test SIM/device;
- tests for offline buffering, bearer handoff, loss, duplication, reordering, and recovery;
- policy tests proving every automatic action is reversible, scoped, expiring, and auditable;
- editor tests for signed diffs, invalid policy rejection, rollback, and access control;
- package-manager tests for signature failure, downgrade, wrong hardware, interrupted update, and rollback;
- independent build verification, dependency/SBOM review, platform permission review, and Threefold Ascension evidence.

No production activation until tests pass, a target device/OS and authorized bearer are identified, privacy/retention policy is approved, and a human operator authorizes rollout.

## 7. Delivery sequence

1. Inventory the existing 7'OG protocol, identity, consent, CANIS bridge, Android service, and policy code. Do not duplicate or overwrite existing components.
2. Implement the typed envelope, signature contract, and durable replay store.
3. Implement local event journal, verifier, and quarantine engine.
4. Add a mock bearer interface and loopback integration tests.
5. Implement policy studio read-only views and signed policy proposals.
6. Add bounded background service integration for a specifically enrolled Android test device.
7. Add authorized cellular adapter using platform APIs; verify with a test SIM and carrier-supported service only.
8. Add signed update staging and rollback.
9. Run independent build verification and staged human-approved deployment.

## 8. Threefold Ascension

- **GAS:** battery, CPU, memory, queue, latency, throughput, and data-cost budgets.
- **MIND STATE:** explainable classifications, diagnostics, operator comprehension, and false-positive/negative measurement.
- **SOULSHIP:** device identity, provenance, consent, key custody, event lineage, compatibility, and recovery.

A capability remains experimental if any dimension lacks evidence. This architecture is a target specification; it does not claim a running daemon, active cellular monitoring, radio capability, live enforcement, or deployed editor.
