# NOS Foundation Standard v0.1

Status: normative design baseline; implementation pending.

## Gate semantics

A gate is **always available to evaluate a request**, but it is never an unconditional bypass. Every request is evaluated against a signed, versioned policy. The gate may return:

- `ALLOW`: all required identity, authorization, integrity, scope, and policy checks pass.
- `HOLD`: required evidence is missing or a check is temporarily unavailable.
- `QUARANTINE`: a defined policy violation or integrity/security finding is present.
- `DENY`: the request is unauthorized or prohibited.

No unknown result is converted to ALLOW. Emergency recovery uses a separately authenticated, logged, narrowly scoped procedure.

## Protected trust anchors

- Pin the accepted standard version and policy digest in a separately controlled trust store.
- Require signed policy changes and at least two-person review for trust-root, release, and recovery-policy changes.
- Keep signing keys outside source control and separate from the bridge runtime.
- Support key rotation, revocation, expiry, and compromise recovery.
- Never let an adapter modify the trust roots or its own authorization scope.

## Identity and provenance

Each device, bridge, service, artifact, and release has a stable identifier. Record signer identity, artifact digest, source revision, build provenance, policy version, timestamp, and approval reference. Do not put secrets or unnecessary personal data in the ledger.

## Integrity granularity

Use file and artifact hashes, signed manifests, and Merkle trees where independently verifiable subtrees are useful. A digest detects changes relative to a trusted reference; it does not prove that the reference is benign. Review semantics, dependencies, build provenance, and tests as well.

## Transfer protocol

1. Authenticate both endpoints.
2. Authorize the specific operation and data scope.
3. Negotiate an approved protocol and fresh session keys.
4. Protect confidentiality and integrity in transit.
5. Bind payloads to sender, receiver, purpose, sequence/nonce, and expiry to prevent replay and cross-context substitution.
6. Verify the received artifact independently before use.
7. Record a minimal signed transfer receipt.

## Reset and restoration

A reset must not erase the only known-good copy or overwrite data based solely on timestamps or version labels. Create a verified checkpoint; inventory the target; compare manifests; stage the candidate separately; test; obtain required approval; then switch atomically where possible. Preserve rollback capability until post-release health checks pass.

## Observability and privacy

Collect only security events needed to demonstrate policy decisions. Do not record plaintext secrets, private keys, tokens, or unrelated user content. Encryption does not prevent observation at compromised endpoints; protect endpoints and restrict privileged access.

## Non-goals

NOS does not promise mathematical unbreakability, identify subjective intent, decrypt third-party traffic without authorization, or automatically rehabilitate suspicious code into production.
