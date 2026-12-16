# NOS Bridge Adapter Contract v0.1

Every current or future bridge must implement this contract directly or through a compatibility wrapper.

## Required adapter capabilities

- `identify()`: stable bridge ID, version, owner, endpoint identity, supported protocol versions.
- `capabilities()`: explicit allow-listed operations and data classes.
- `health()`: liveness and dependency health without exposing secrets.
- `authorize(request)`: evaluate identity, scope, purpose, expiry, and policy.
- `checkpoint()`: create or reference a verifiable pre-change checkpoint.
- `inspect(payload)`: validate schema, size, signature, digest, provenance, dependencies, and policy.
- `transfer(payload)`: authenticated, encrypted, replay-resistant transfer.
- `quarantine(item, reason)`: isolate without execution; preserve evidence and provenance.
- `restore(checkpoint)`: restore only a verified checkpoint after authorization.
- `audit(event)`: append a privacy-minimized, integrity-protected event.

## Required request envelope

```json
{
  "protocol": "nos-bridge/0.1",
  "bridge_id": "stable-bridge-id",
  "request_id": "unique-random-id",
  "source": "authenticated-source-id",
  "destination": "authenticated-destination-id",
  "purpose": "declared-operation",
  "scope": ["explicit", "resource", "names"],
  "issued_at": "RFC3339 timestamp",
  "expires_at": "RFC3339 timestamp",
  "nonce": "fresh-random-value",
  "artifact_digest": "algorithm:digest",
  "signature": "detached-signature-reference"
}
```

The envelope is a schema example, not a credential. Implementations must validate timestamps, nonce uniqueness, signature, digest, audience, scope, and protocol compatibility.

## Compatibility modes

- **Native:** bridge implements NOS checks internally.
- **Wrapped:** a trusted gateway enforces NOS policy around an older bridge; legacy credentials and direct bypass routes are disabled.
- **Read-only:** legacy bridge can be inventoried and observed using minimal metadata but cannot mutate or execute.
- **Retired:** bridge is disabled after owner approval and dependency review.

A wrapper cannot make an unsafe legacy protocol safe if it cannot control the underlying endpoint, credentials, or bypass paths. Such bridges remain isolated until redesigned.

## Failure behavior

Missing identity, policy, signature, replay state, or integrity evidence returns HOLD or QUARANTINE. No fallback to unauthenticated plaintext. Retries must be idempotent or carry unique request IDs and deduplication protection.
