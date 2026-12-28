# Oblation: Dynamic Execution and Root-Broker Roadmap

**Status:** Architecture proposal; no privileged provider is implemented or enabled.

## Current verified boundary

- `PantheonRuntimeGate` validates an envelope and prepares a human-review record. It is not an executor.
- `CapabilityRegistry` dispatches only to handlers registered by trusted application code, after exact capability/scope matching and grant verification.
- The registry does not evaluate user-supplied code, invoke a shell, load arbitrary classes, open network endpoints, or acquire Android root.
- A successful registry dispatch means only that the registered handler ran. It is not proof of root access or production authorization.

## Why root is a separate integration

An ordinary Android application cannot grant itself operating-system root privileges. A privileged path depends on the device's actual security state and a separately installed/authorized OS-level broker or root manager. The application must not assume that a device is rooted, silently install a broker, exploit a vulnerability, or bypass the user's approval.

The integration must discover capability availability at runtime and remain useful when no broker is present.

## Target architecture

```text
User intent
   |
Typed capability request
   |
CapabilityRegistry (allow-list + exact scope + expiry + revocation)
   |
Trusted grant verifier + append-only audit
   |
RootBroker interface (optional, unavailable by default)
   |
User-approved OS broker / root manager
   |
Narrow operation adapter
   |
Result + provenance + audit record
```

The broker is an adapter boundary, not a generic command tunnel.

## Root capability contract

Each future privileged operation must define:

- Stable capability identifier and version.
- Exact operation and target scope; no wildcard scopes.
- Read-only vs state-changing classification.
- User-visible explanation and confirmation immediately before consequential actions.
- Grant issuer, signature verification, expiry, revocation check, and replay protection.
- Device/broker identity and version attestation where the platform supports it.
- Input schema and strict output schema; no free-form command strings.
- Resource/time limits and cancellation behavior.
- Append-only audit record with no secrets or secret-derived fingerprints.
- Dry-run/preview for mutations where feasible.
- Rollback or recovery strategy for every reversible mutation.

## Execution tiers

1. **Tier 0 — local deterministic handlers:** allowed registry dispatch; no elevated privileges.
2. **Tier 1 — Android app-scoped APIs:** normal Android permissions and runtime consent.
3. **Tier 2 — external user-approved broker:** only narrow operations exposed by a separately installed and authenticated broker.
4. **Tier 3 — root manager integration:** optional, device-dependent, per-operation grant; no generic shell. Must be separately reviewed and tested on a rooted test device.
5. **Tier 4 — arbitrary code / unrestricted shell:** out of scope. Do not implement as a capability.

## Gate sequence

- **G0 — contract:** capability IDs, request/response schemas, threat model, and audit format reviewed.
- **G1 — no-broker behavior:** app detects absence and returns a clear unavailable result without blocking Tier 0/1.
- **G2 — broker identity:** authenticate the broker and reject spoofed, stale, or untrusted providers.
- **G3 — scoped grant:** test exact-scope, expiry, revocation, replay, and denial behavior.
- **G4 — read-only pilot:** implement one harmless device-status capability; validate on a dedicated test device.
- **G5 — reversible mutation pilot:** only after G4 passes, add one narrow operation with preview and rollback.
- **G6 — expansion:** add capabilities one at a time, each with separate threat review and tests.

## Blocker policy

- **Hard:** no device authorization, no trusted broker identity, invalid/revoked grant, unsafe target, missing rollback for a destructive operation, or a platform policy violation. Do not execute the affected operation.
- **Soft:** missing optional broker, unsupported device, incomplete convenience tooling, or an implementation-specific dependency. Continue Tier 0/1 work and provide an adapter seam.
- **Unknown:** investigate with read-only probes and synthetic fixtures. Never assume root availability.

## Acceptance criteria

- The app remains fully functional at Tier 0 when root is absent.
- No handler can execute unless it was registered by trusted code.
- No request can inject executable source, shell text, or arbitrary provider destinations.
- Every privileged operation is separately scoped, approved, verified, revocable, time-bounded, and audited.
- CI covers deny cases and synthetic broker tests; device tests are clearly distinguished from CI tests.
- No root or dynamic-execution capability is claimed until an actual device/broker test proves it.
