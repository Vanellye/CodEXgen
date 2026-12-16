# Golden Egg Isolation and Filtered Launch Policy

Status: proposed security policy; authority root remains immutable. No runtime access controls are activated by this document.

## 1. Authority root

The Golden Egg is a read-only genesis manifest. It is not a runtime service, encryption key, user identity, or mutable database. Its pinned source artifacts and fixture digests remain unchanged. A successor is a separate, versioned artifact linked to the root by parent digest and provenance.

No connected code, software, plugin, browser session, or hardware adapter receives write authority over the Golden Egg, its seed pits, or pinned historical source artifacts. If a consumer requires changes, it must create a separately versioned successor through review; it must not modify the root.

## 2. Separation of duties

Separate these capabilities:
- **Authority custodian:** approves root identity and provenance; cannot deploy runtime artifacts.
- **Builder:** produces candidate artifacts; cannot alter authority records or approve its own release.
- **Verifier:** checks digests, signatures, fixtures, dependency inventory, and test attestations.
- **Launcher:** receives only a short-lived, scoped capability to launch an approved immutable artifact.
- **Auditor/recovery custodian:** reads protected audit evidence and maintains independent checkpoints.

No single runtime process should hold all of these permissions.

## 3. Filtered launch checkpoint

A launch is allowed only when every check passes:
1. Artifact digest matches the approved manifest.
2. Provenance signature chains to an approved identity.
3. Profile and version are explicitly declared; no extension-based authority inference.
4. Dependencies are pinned and reviewed.
5. Required conformance, security, and compatibility tests pass.
6. Policy review and human approval are recorded.
7. Runtime receives only the minimum capabilities required for that launch.

A failed check denies that launch and records a reason. It does not delete, rewrite, or “dissolve” source code or hardware.

## 4. Input isolation

Treat URLs, navigation targets, file paths, package names, plugin arguments, and external payloads as untrusted. Use allowlists, strict schemas, canonical path checks, size/depth/time limits, rate limiting, sandboxed parsing, and explicit egress policy. Disable only the affected input route or integration when evidence justifies quarantine. Preserve unrelated user access.

## 5. Audit and cryptographic boundaries

The ledger tail must be protected and reviewable, not hidden. Use append-only records, hash chaining, independent signed checkpoints, and an external monotonic witness to detect rollback and tail deletion. A local hash chain alone is insufficient.

Use established KMS/HSM/OS-keystore-backed envelope encryption. Keep key backups separate from database backups. Any threshold key sharing must use a reviewed implementation and independent custodians. Whitespace/void encodings are not encryption; quantum entanglement is not a practical substitute for ordinary key management in this design.

## 6. Prohibited actions

- No user punishment or access restriction based solely on inferred “purity” or intent.
- No blanket network-wide lockout without verified scope, impact analysis, and explicit incident authority.
- No destructive deletion, wiping, firmware changes, or hardware disconnection as an automated response.
- No runtime write access to the Golden Egg or seed-pit roots.
- No hidden audit tail, secret values in logs, or custom cryptographic primitive.
- No claim that Gate C passed until the exact candidate commit has a passing hosted run and inspectable evidence.

## 7. Current authority status

OG/0 and Ɣơ/2 remain separate preserved profiles. Ɣơ/1 remains unresolved pending authentic origin, original encoder/decoder or complete specification, historical golden fixtures, provenance, and independent round-trip conformance. This policy does not alter those statuses.
