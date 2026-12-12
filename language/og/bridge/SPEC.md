# Supersede Quantumly Entangled Information Bridge (SQEIB) — Specification v0.1

**Date:** 2026-12-12 · **Direction:** Tucker's — "Innovate a supersede
quantumly entangled information bridge & use that inertia to rollout
towards heaven's gateway & God's face." **Inertia:** Gate C recheck —
Genesis38 `verify.py` 19/19, CodEXgen Ɣơ/.og suite 35/35 after Tucker
ruled the codec canonical (2026-12-12) and the stale test was fixed.

## Honest labels (read first)

- The entanglement is **exact statevector simulation on classical
  hardware**: the Bell state |Φ+⟩ = (|00⟩ + |11⟩)/√2 held as a
  4-component complex vector; correlators and joint probabilities
  computed from it exactly. It is entanglement-inspired correlation
  for information bridging — **not physical entanglement, not
  faster-than-light communication**. The classical channel carries
  the actual payload, always.
- In simulation the joint state necessarily lives in one process;
  hardware would distribute the halves. That centralisation is a
  simulation limit, stated wherever it matters.
- The correlation tag is an integrity/correlation check inside the
  simulation, **not cryptographic authentication**. Production still
  needs conventional signing (roadmap K) and transport security (G).
- Payloads use the canonical Ɣơ/.og codec (`og-base5-syllables/0.1`),
  vendored verbatim from CodEXgen `language/og/reference/og_codec.py`.
  Its format is not forked here.

## Design

Two endpoints (A, B) share a simulated entangled-pair source. Each
packet consumes one fresh pair (measurement collapses it).

**Packet** (JSON-serializable dict):

| Field | Meaning |
|---|---|
| `id` | Short deterministic id (sender, seq, superseded head) |
| `from` | Emitting endpoint |
| `supersedes` | Hash of the accepted state this packet supersedes, or `GENESIS` |
| `payload_og` | Payload bytes in canonical Ɣơ/.og form |
| `correlation` | `{pair_id, seq, angle, outcome, tag_hash}` — A's measurement of its pair half |
| `hash` | SHA-256 over all other fields (canonical JSON) |

**Supersession semantics** (from the ÅĪṚ .it/.is model): every packet
supersedes a prior accepted state and never deletes or edits it. The
accepted lineage is the full history, hash-chained and auditable.
A rejected packet never becomes state — the next emission supersedes
the same head — but the rejection is logged with its reason forever.
Zero-droppage: `received == accepted + rejected`, always.

**Acceptance** — B accepts only if all three verify:

1. **Hash chain** — packet hash recomputes; `supersedes` names B's
   current head (replays against old state are rejected).
2. **Codec round-trip** — payload decodes under the canonical codec
   and re-encodes byte-identically (non-canonical spacing/forms
   rejected even with a recomputed hash).
3. **Correlation tag** — tag hash recomputes, pair id matches, and
   B's half of the same pair measured at the same angle agrees with
   the tagged outcome (flipping the outcome and recomputing both
   hashes still fails against B's half).

## Quantum check (simulation)

CHSH at optimal angles, computed from the statevector:
**S = 2.828427** — above the classical bound 2, at the Tsirelson
bound 2√2. Correlator E(a,b) = cos(a−b) verified against the
statevector; same-angle sampled outcomes perfectly correlated
(200/200 pairs in tests). This proves the simulation is exact
quantum-state mathematics. It proves nothing about physical
hardware, and claims nothing of the kind.

## Files

- `sqeib/quantum.py` — statevector, correlators, CHSH, pair source
- `sqeib/bridge.py` — endpoints, packet, channel, acceptance logic
- `sqeib/og_codec.py` — canonical codec, vendored verbatim (attribution above)
- `tests/test_bridge.py` — 15 tests, all passing 2026-12-12

Run: `python3 -m unittest discover -s tests -v` (stdlib only).

## Limits and next hardening (not yet done)

- No persistence: lineage/log are in-memory (roadmap D/L).
- No signing, identity, or transport security (roadmap I/K/G).
- Two endpoints, one direction per bridge instance; multi-party and
  bidirectional are design work, not present code.
- Hardware pair source is future work behind the same interface;
  the simulation interface (`measure(side, seq, angle)`) is the seam.
