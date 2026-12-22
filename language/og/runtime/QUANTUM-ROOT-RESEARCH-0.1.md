# Ɣơ Quantum Root Research Profile QBR/0.1

Status: research contract with testable provider interfaces; no real hardware or quantum source is integrated.
Profile identifier: `yoro-quantum-root/0.1`
Compatibility: additive to Ɣơ runtime and polyform profiles. This profile MUST NOT redefine OG/0, Ɣơ/1, Ɣơ/2, og-nibble-pairs/0.2, Yoro/Yoro-star-exchange, LMC1, or ERIA.

## 1. Purpose

Define a verifiable trust root for Ɣơ artifacts and runtime operations using conventional cryptographic verification and optional hardware-backed identity. Explore quantum-derived entropy and quantum physical unclonable functions only behind explicit provider interfaces and only when real hardware and independent evidence exist.

This profile does not claim that a software binary is impossible to copy. Software bytes remain copyable. The security goal is to make unauthorized copies unable to impersonate an authorized signer or satisfy a device-bound policy without the required protected credential.

## 2. Security properties

- Artifact integrity: a verifier detects changes to the signed manifest or artifact.
- Origin authentication: a verifier can validate a signature against a separately trusted public-key record.
- Device-bound authorization: sensitive operations may require attestation from a supported hardware trust provider.
- Reproducibility: builds identify source revision, toolchain, build inputs, and artifact digest.
- Confidentiality: when required, use a vetted authenticated-encryption implementation with externally managed keys; signatures and hashes are not encryption.
- Recoverability: retain verified source and signed releases so a lost device does not destroy the project.

## 3. Threat model and non-goals

Threats include artifact substitution, unauthorized modification, replay of stale manifests, key disclosure, compromised build inputs, and false claims about hardware capabilities.

Non-goals include anti-forensics, stealth, evasion of legitimate security monitoring, remote device control, or claims of perfect unclonability. No mechanism can guarantee that an attacker never discovers a public artifact. Access control and confidentiality must be explicit and auditable.

## 4. Trust layers

1. **Canonical source:** versioned source tree and immutable historical fixtures.
2. **Reproducible build:** pinned toolchain and dependencies; independent builds compared byte-for-byte.
3. **Artifact manifest:** profile ID, source commit, build recipe digest, artifact digest, toolchain identity, timestamp policy, and signature algorithm identifier.
4. **Signature verification:** use a vetted post-quantum signature implementation (candidate: ML-DSA) through a narrow provider interface. Do not implement cryptographic primitives in Ɣơ.
5. **Hardware attestation:** optional provider interface that returns a verifiable attestation statement and freshness challenge. A software-only fallback MUST report that hardware binding is absent.
6. **Quantum entropy:** optional provider interface for entropy acquisition, with health tests and documented source provenance. A deterministic test provider is allowed only in tests and MUST be marked as non-physical.
7. **Policy decision:** fail closed when a policy requires evidence that is absent, stale, invalid, or unsupported.

## 5. Implemented provider contracts

`language/og/runtime/qbr.py` defines typed, side-effect-free adapter boundaries:

- `HardwareIdentityProvider`: fresh challenge, challenge-bound attestation statement, and verification against a configured policy/trust anchor.
- `QuantumEntropyProvider`: bounded entropy request with source identity, physical-source declaration, and health status.
- `obtain_verified_attestation`: rejects mismatched challenges, untrusted providers, unsupported formats, software-only evidence when hardware is required, and failed verification.
- `obtain_entropy`: rejects wrong source identity, wrong output length, unhealthy output, oversized requests, and non-physical test sources when physical entropy is required.

The test suite uses clearly labelled fake providers to exercise acceptance and rejection paths. These tests verify interface behavior only; they do not establish that any physical device or quantum source exists or is secure.

## 6. Manifest contract

A future canonical manifest should contain:
- schema and profile identifiers;
- artifact digest and digest algorithm;
- source repository and immutable commit identifier;
- reproducible build recipe identifier and toolchain versions;
- signature algorithm, key identifier, and signature bytes;
- optional hardware-attestation reference and verifier policy;
- optional entropy-source provenance record;
- creation time and explicit expiry/revocation policy.

The manifest must use a canonical serialization with strict parsing, bounded lengths, duplicate-field rejection, and domain separation. Unknown mandatory fields fail closed. Never embed private signing keys or symmetric encryption keys in source, binaries, manifests, or test fixtures.

## 7. Quantum research boundary

Quantum entropy can provide physical randomness when sourced from a validated device and subjected to appropriate health checks. It does not itself make the resulting binary unclonable.

Quantum physical unclonable functions are an experimental research direction. Any future QPUF adapter must document the physical challenge-response mechanism, repeatability, environmental sensitivity, enrollment, false-accept/false-reject rates, adversarial evaluation, and independent test results. Until those exist, QPUF status is `research-only` and cannot satisfy production authorization.

## 8. Required verification gates

- deterministic canonical-manifest serialization and parse/serialize round trips;
- tamper tests for every signed field and artifact byte;
- signature known-answer tests from the selected vetted library;
- wrong-key, revoked-key, stale-challenge, and replay rejection;
- explicit tests proving software-only mode does not claim hardware binding;
- entropy-provider health-failure and unavailable-provider tests;
- two independent reproducible builds with byte-identical output;
- dependency and supply-chain review;
- independent security review before production enforcement.

## 9. Promotion rules

QBR/0.1 remains a research profile until real provider implementations, hardware evidence, test fixtures, reproducible builds, and review gates are complete. Production deployment requires a separately reviewed release and a verified rollback path. No change to canonical Ɣơ fixtures or existing profile semantics is permitted as part of this work.

## 10. Current implementation status

| Capability | Status |
|---|---|
| QBR/0.1 research profile | Documented |
| Typed hardware identity provider interface | Implemented; test doubles only |
| Challenge binding and policy validation | Implemented; test doubles only |
| Typed entropy provider interface | Implemented; test doubles only |
| Entropy size, provenance and health checks | Implemented; test doubles only |
| Quantum entropy hardware | Not implemented |
| Hardware attestation adapter/trust anchors | Not implemented |
| QPUF | Research-only; not implemented |
| Post-quantum signature adapter | Not implemented |
| Canonical signed manifest | Not implemented |
| Reproducible-build gate for QBR | Not implemented |
| Confidentiality/key management | Not implemented |
| Production deployment | Not authorized by this document |

The profile must never describe a test double or proposed provider as an implemented physical security control.
