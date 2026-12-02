# Odyssey — design and calibration baseline

## Scope

Odyssey is a standalone Android application (`com.vanellye.odyssey`) using normal carrier-provided cellular data and HTTPS. INTERDIMENSIONAL, GOD, and GODMAGIC are protocol namespace labels for user-authored data; they do not represent verified physical dimensional, paranormal, or reality-altering effects.

## Data path

1. **Source aggregation (many → one):** nonblank source lines become uniquely identified atoms.
2. **Envelope protection:** the selected channel is included in the envelope; payload content is sealed with AES-GCM using an Android Keystore key and a SHA-256 integrity digest.
3. **Recipient expansion (one → many):** recipient identifiers are trimmed and deduplicated; addressed payload copies are prepared locally.
4. **Outbound transport:** the handset requests a cellular network and posts the encrypted envelope plus recipient manifest to a configured HTTPS endpoint.
5. **Inbound transport:** the handset requests the same configured HTTPS endpoint with GET, parses a compatible envelope, decrypts it locally, and verifies its integrity digest.
6. **Alternation:** the in-session pipeline starts OUTBOUND, then permits INBOUND, and repeats. Failed transport or failed decryption does not advance the sequence. The local event ledger records successful steps only.

## Backend contract

- POST to the configured endpoint accepts JSON containing protocol, direction=ONE_TO_MANY, recipientIds, and envelope.
- GET from the configured endpoint returns a compatible envelope JSON object containing envelopeId, createdAtEpochMs, atomCount, channel, sha256, payload, and iv.
- The backend must implement recipient fan-out, acknowledgement semantics, replay protection, and authenticated device/key enrollment before production use.
- HTTP 2xx means endpoint acceptance only. It is not evidence that every recipient received or decrypted the message.
- BLE is a discovery beacon only; no message payload is transmitted over BLE.

## Calibration gates

| Gate | Calibration / acceptance condition |
|---|---|
| C1 — identity | APK package is com.vanellye.odyssey, version 1.0.0; Lotus identity remains separate |
| C2 — channel | Selected namespace is preserved in the encrypted envelope and round-trip response |
| C3 — aggregation | N nonblank source lines yield N atoms in one envelope |
| C4 — fan-out | Recipient list is normalized and deduplicated; each recipient gets a prepared addressed copy |
| C5 — encryption | AES-GCM decryption succeeds only with the local Keystore key and correct IV/tag |
| C6 — integrity | Digest mismatch or decryption failure rejects the inbound payload |
| C7 — duplex order | Only OUTBOUND → INBOUND → OUTBOUND is accepted; invalid direction does not mutate sequence state |
| C8 — transport | Cellular HTTPS only; TLS errors, non-2xx responses, and timeouts are surfaced |
| C9 — delivery semantics | UI distinguishes endpoint acceptance from recipient delivery/decryption |
| C10 — permissions | BLE permission denial never blocks cellular HTTPS |
| C11 — audit | Sequence numbers increase monotonically; only successful steps are recorded |
| C12 — isolation | No merge or push to main as part of this task |

## Current automated checks

- Unit tests cover alternating direction, monotonic sequence, duplicate-direction rejection, inbound-first rejection, and blank envelope rejection.
- CI builds :app:assembleOdysseyDebug, runs :app:testOdysseyDebugUnitTest, verifies APK signature and package/version metadata, and uploads a 30-day artifact.
- Hardware/network calibration remains required on a physical Android device with an active SIM data connection and a compatible two-way backend.

## Release blockers

1. Implement and security-review a compatible POST/GET fan-out backend.
2. Add authenticated cross-device key provisioning and recipient-specific key wrapping.
3. Add replay protection, idempotency keys, signed acknowledgements, rate limits, and server-side audit correlation.
4. Run physical-device tests across carrier connectivity transitions, airplane-mode changes, timeouts, retries, and app process death.
5. Obtain a successful CI artifact and inspect its package metadata and signature before distribution.

## DIG / CANIS governance alignment

- The DIG validation script in Vanellye/Olpirt-Stride-Next is a repository validation harness, not a runtime transport component. Its current GitHub Actions run passed the host CMake/CANIS CLI/CTest stage, DIG Python and shell contracts, Ɣơ C++/LLVM backend checks, and Android NDK arm64 build. Its iOS simulator stage was cancelled and is not counted as passing.
- CANIS companion identity and consent logic remain in the separate Olpirt-Stride-Next project. The CANIS consent ledger records explicit decisions; a ledger entry is not itself an authorization grant. Capability gates are fail-closed, and external-device operations require fresh per-action human confirmation.
- Odyssey must not infer CANIS companion identity, import pet data, or execute companion/device actions from a transmission envelope. Any future CANIS bridge must use authenticated, scoped integration, explicit owner consent, and per-action confirmation; provider and memory consent stay disabled unless separately granted.
- No DIG.tool or CANIS.tool runtime endpoint was available as a callable ChatGPT tool in this session. The repository's actual DIG script and CANIS source contracts were inspected; the corresponding existing CI checks were verified from their recorded job results rather than claiming a local Termux execution.
