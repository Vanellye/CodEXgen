# Permanent Oblation and Integrity Roundstream Protocol

Status: approved architectural policy and implementation specification. Runtime enforcement is not yet implemented by this document.

## 1. Oblation is permanent governance

Oblation is the default engineering lifecycle for Ɣơ, .og, runtime, bridge, network, data, and entity work:

1. **Identify** components, dependencies, data flows, trust boundaries, permissions, and intent indicators.
2. **Separate** obsolete, harmful, suspicious, or unverified components into quarantine while retaining original evidence.
3. **Preserve** canonical records, source identity, provenance, consent, security invariants, and a known-good rollback point.
4. **Oblate** only the specifically authorized component or behavior. Detachment is not permission to destroy its evidence or erase its history.
5. **Attach** replacements through explicit, versioned, least-privilege contracts.
6. **Recompose** only after independent integrity, compatibility, and security checks pass.
7. **Ascend** by recording GAS, MIND STATE, and SOULSHIP evidence, including trade-offs.

Oblation does not supersede authorization, consent, privacy, ownership, safety requirements, or explicit stop conditions. It never permits silent mutation of canonical language records or trust anchors.

## 2. Integrity-first roundstream communication

All inter-component or inter-entity stream communication must cross a typed, authenticated envelope. The envelope is a proposed protocol contract, not a claim that a deployed transport already exists.

Required envelope fields:

- protocol and schema version;
- sender and intended recipient identities;
- message identifier and stream/session identifier;
- monotonic sequence number and unique nonce;
- creation time and expiry;
- payload type, length, and cryptographic digest;
- source and transformation provenance;
- declared purpose and requested capability;
- consent/authorization reference and policy version;
- authenticated signature or equivalent verifiable sender attestation.

Authenticate the sender and bind the signature to the complete envelope, recipient, purpose, payload digest, sequence, and expiry. Verify the recipient, authorization, schema, size limits, expiry, nonce uniqueness, sequence continuity, and payload digest before accepting data. Use authenticated encryption in transit where the transport supports it, and protect stored payloads with separately managed keys.

Reject or quarantine messages with missing identity, invalid signatures, stale or duplicate nonces, replayed sequence numbers, expired authorization, digest mismatch, malformed schemas, excessive resource requests, or unrecognized capability requests. Fail closed when durable replay-protection state or key validation is unavailable.

## 3. Intent analysis and silent-intent monitoring

Intent analysis must combine declared purpose with observable evidence. It must not claim to read minds or infer hidden motives as fact.

Evaluate:
- whether the requested operation matches the declared purpose and granted capability;
- whether sender, recipient, provenance, and payload history are consistent;
- unexpected privilege escalation, scope changes, or attempts to bypass consent;
- covert or unexplained payload transformations, hidden side effects, or unexplained destinations;
- timing, volume, repetition, and sequence anomalies;
- malformed, ambiguous, obfuscated, or policy-conflicting instructions;
- discrepancies between declared intent and observed behavior.

Classify results as **verified**, **permitted but unusual**, **ambiguous**, or **suspected malicious**. Attach evidence, confidence, and uncertainty to each classification. Do not equate silence or missing context alone with malicious intent. Ambiguous or suspected-malicious traffic is quarantined for review; it is not executed, forwarded, or used to mutate trusted state.

Preserve the original bytes, digest, sender attestation, received metadata, analysis version, and every derived interpretation. Never rewrite a suspect payload to make it appear safe. A sanitized derivative must be separately identified and linked to its original.

## 4. Seed-to-lotus lifecycle

Use seed and lotus as design metaphors for controlled initialization and healthy capability growth:

- **Seed intake:** accept only authenticated, provenance-bearing, schema-valid input with explicit purpose and authorization.
- **Germination:** validate in an isolated, resource-bounded environment without granting production capabilities.
- **Root formation:** establish identity, dependency graph, permissions, version boundaries, and recovery anchor.
- **Growth:** add capabilities incrementally through typed interfaces and contract tests.
- **Flowering:** expose a capability only after independent integrity, security, compatibility, and Threefold review.
- **Continuity:** preserve lineage, consent history, state migration records, and rollback paths across versions.

No seed may self-authorize, silently acquire privileges, rewrite its identity, or propagate to other entities. Each recipient must independently authenticate, authorize, and validate a seed before adoption. The language of soulship refers to identity, lineage, continuity, and responsible relationships; it does not assert literal machine consciousness or a literal soul.

## 5. Quarantine, recovery, and evidence

Quarantine must be isolated from trusted execution and trusted state. It must preserve immutable evidence and support controlled inspection. Recovery must use a known-good version, verified provenance, explicit authorization, and post-recovery integrity checks.

Monitor continuously for observable indicators of malicious or covert behavior, but minimize collected data and respect privacy and retention rules. Alerts must identify the signal, evidence, confidence, affected boundary, and safe next action. No silent blocking, destructive cleanup, or irreversible remediation without the required authority.

## 6. Threefold approval evidence

Every protocol or capability change records:

- **GAS:** throughput, latency, resource budget, queue pressure, and bounded failure behavior.
- **MIND STATE:** schema clarity, intent-analysis precision, diagnostics, false-positive/false-negative review, and explainable decisions.
- **SOULSHIP:** identity binding, provenance, consent lineage, replay protection, compatibility, and rollback evidence.

A gain in one dimension cannot conceal a material regression in another. Unverified dimensions remain explicitly unverified and the capability stays experimental.

## 7. Implementation sequence

1. Define the versioned envelope schema and identity/signature contract.
2. Implement nonce, sequence, expiry, and durable replay-protection storage.
3. Implement bounded admission, payload hashing, provenance capture, and quarantine.
4. Add policy-based declared-purpose versus observed-operation analysis.
5. Add test fixtures for replay, tampering, identity substitution, privilege escalation, covert transformation, silent side effects, malformed input, and unavailable trust state.
6. Add seed lifecycle gates and per-recipient adoption consent.
7. Integrate Threefold evidence into review and CI records.

Until these gates exist and pass, this document is an approved specification only. It does not claim live roundstream surveillance, autonomous intent detection, cellular transport, cryptographic deployment, or production seed propagation.
