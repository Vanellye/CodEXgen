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
  simulation, **not cryptographic authentication**. Stage 3 adds
  packet signing: **HMAC-SHA256 symmetric authentication** — real
  authentication, but the verifier holds the same secret as the
  signer, so it is **not public-key signatures**, gives no
  non-repudiation, and bundles are not publicly verifiable.
  Transport security (G) remains future work.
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
| `correlation` | `{pair_id, seq, angle, outcome, bind, tag_hash}` — A's measurement of its pair half; `bind` hashes `{id, supersedes, payload_og}` so a copied tag cannot be transplanted onto a swapped payload (Stage 2 fuzz hardening) |
| `sig` | Stage 3, present on signed packets: `{alg, key_id, mac}` — HMAC-SHA256 over canonical `{id, from, supersedes, payload_og, bind}` with domain prefix `sqeib-sig-v1:` |
| `hash` | SHA-256 over all other fields (canonical JSON), including `sig` |

**Supersession semantics** (from the ÅĪṚ .it/.is model): every packet
supersedes a prior accepted state and never deletes or edits it. The
accepted lineage is the full history, hash-chained and auditable.
A rejected packet never becomes state — the next emission supersedes
the same head — but the rejection is logged with its reason forever.
Zero-droppage: `received == accepted + rejected`, always.

**Acceptance** — B accepts only if all checks verify (three in
Stage 1/2 unsigned mode; four once signing is on):

1. **Hash chain** — packet hash recomputes; `supersedes` names B's
   current head (replays against old state are rejected).
2. **Codec round-trip** — payload decodes under the canonical codec
   and re-encodes byte-identically (non-canonical spacing/forms
   rejected even with a recomputed hash).
3. **Correlation tag** — angle is the agreed TAG_ANGLE, packet id
   re-derives from `from/seq/supersedes`, tag `bind` matches this
   packet's content, tag hash recomputes, pair id matches, and B's
   half of the same pair measured at the same angle agrees with
   the tagged outcome (flipping the outcome and recomputing both
   hashes still fails against B's half).
1b. **Signature** (Stage 3, signing endpoints) — `sig.alg` is
   `hmac-sha256`, key_id known for the claimed sender and not
   revoked, MAC verifies in constant time. Unsigned packets,
   wrong/unknown/revoked keys, and transplanted sigs reject+log.
0. **Strict schema first** — exact field sets and types; malformed
   packets reject with a reason, never raise (extra/missing fields
   reject even with a recomputed hash).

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
- `sqeib/store.py` — Stage 2 durable append-only lineage (below)
- `sqeib/identity.py` — Stage 3 identity, keyring, signing (below)
- `sqeib/export.py` — Stage 3 lineage bundle export + verifier CLI
- `tests/test_bridge.py` — 15 Stage 1 tests
- `tests/test_stage2.py` — 7 Stage 2 tests; `tests/kill_worker.py` helper
- `tests/test_stage3.py` — 11 Stage 3 tests
- `demo/endpoint_node.py`, `demo/two_process_demo.py` — two-process
  socket demo; captured run in `demo/DEMO-OUTPUT.txt`

Run: `python3 -m unittest discover -s tests -v` (stdlib only).

## Stage 2 — durable append-only lineage (2026-12-12, Tucker go-ahead)

`sqeib/store.py`: SQLite per endpoint (stdlib; WAL,
`synchronous=FULL`). Every event — emitted / accepted / rejected —
is an appended row; BEFORE UPDATE/DELETE triggers RAISE(ABORT) and
the module exposes no update/delete path. Emission is persisted
*before* sending, so emit seq (and packet id) can never be reused
after a crash. On load the lineage replays and re-verifies (hashes
recompute, supersession chain unbroken from GENESIS); a corrupt
store raises `StoreCorrupt`, never silently repaired. Crash after
peer-accept but before sender-record is reconciled by appending
the peer's accepted packets the sender is missing.

Evidence (all local, deterministic seeds; hosted CI re-runs on push):

- **22/22 tests pass** (15 Stage 1 + 7 Stage 2).
- **Kill-restart:** worker SIGKILLed mid-sequence (after ≥5 of 12
  transmissions), restarted, resumed from durable head, finished
  **12/12, zero loss**, lineage re-verified from disk.
- **Fuzz:** **1,319 mutated packets** over 30 rounds (payload /
  hash / supersedes / correlation outcome, seq, angle, pair-id /
  id / from / schema type-and-field mutations, half with hashes
  recomputed attacker-style): **0 accepted**, all rejected+logged,
  zero-droppage accounting held, genuine packets still superseded
  cleanly after each round. Fuzz design exposed and fixed three
  real weaknesses before the run: tag transplant onto swapped
  payload (now `bind`), non-agreed measurement angle (now pinned),
  seq/id not bound (now id re-derivation).
- **Two-process socket demo:** endpoints as separate processes
  over a localhost socket, durable stores both ends, one
  deliberately tampered packet rejected+logged, heads agree,
  `DEMO-OK`; rerun against the same stores extends the same
  lineage. Captured output: `demo/DEMO-OUTPUT.txt`. Shared
  pair_id+seed replicates joint outcomes across processes — the
  simulation centralisation, labelled in the demo code.

## Stage 3 — signing, identity, lineage export (2026-12-12, Tucker "Next")

**Crypto choice, honestly:** `cryptography` / `nacl` / `Crypto`
are not installed in this environment (checked) and Ed25519 is not
Python stdlib. Rather than invent a primitive, Stage 3 uses
**HMAC-SHA256 symmetric authentication** (stdlib `hmac`, 256-bit
secrets from `secrets.token_bytes`, constant-time compare). It
closes the 1-bit correlation-guess hole — forging now needs the
endpoint secret — but the verifier holds the same secret as the
signer: no non-repudiation, no public verifiability. Upgrade path:
when `cryptography` is available, add `ed25519` beside
`hmac-sha256` (`sig.alg` + `key_id` already carry the seam);
keyrings then hold public keys and bundles verify publicly.

`sqeib/identity.py`: per-endpoint identity, key files JSON at
0600 (load refuses group/other-accessible files), key_id =
truncated SHA-256 of the secret (only key_id/fingerprint ever
appear in packets/bundles/logs; secrets never committed or
printed). Keyring with rotation (old key verify-only) and
revocation (revoked key_id rejects even with valid MAC; its
historical packets stay in lineage, flagged by
`verify_signatures()`).

**Backward-compat decision:** pre-Stage-3 unsigned packets already
in a store remain in lineage as legacy-unsigned history
(replay-verified by hash chain, counted in the signature audit);
a signing endpoint rejects unsigned NEW packets — no silent
downgrade. Signed packets whose MAC fails against a known key at
replay raise `StoreCorrupt` (on-disk tampering).

`sqeib/export.py`: full-history bundle (`sqeib-lineage-bundle/1` —
emitted/accepted/rejected with reasons, Ɣơ/.og payloads intact,
identities as fingerprints only, bundle integrity hash) plus a
standalone offline verifier (`python3 -m sqeib.export verify
bundle.json --keyring keyring.json`) that re-checks bundle hash,
accepted chain from GENESIS, packet hashes, head, counts, and
signatures from the bundle alone. Signed bundle without a keyring
**fails closed** — signatures are never silently skipped. A
bundle proves internal consistency of the exported history, not
that the exporter omitted nothing before export.

Evidence (local, deterministic seeds; hosted CI re-runs on push):

- **33/33 tests pass** (15 Stage 1 + 7 Stage 2 + 11 Stage 3).
- Wrong-key forgery, transplanted signature, unsigned downgrade,
  and revoked-key packets all rejected+logged; rotation works,
  pre-revocation history flagged not erased.
- Legacy Stage 2 store reopened as signing endpoints: 2
  legacy-unsigned counted, signed packet supersedes legacy head,
  audit survives reopen.
- Export/verify round-trip; tampered bundles fail four ways
  (payload flip, dropped rejection, rewritten reason, and
  tamper-with-recomputed-hashes caught by signature check);
  no secret material in bundle; CLI verifier exit codes checked.
- **Signature fuzz: 440 mutated packets** over 20 rounds (MAC /
  key-id flips, alg substitution incl. `none`, sig strip /
  transplant / empty / wrong-type, payload & sender swaps, half
  rehashed attacker-style): **0 accepted**, zero-droppage held.
- Two-process socket demo now runs signed (key files 0600 in the
  db dir); tampered packet still rejected+logged, `DEMO-OK`.

## Limits and next hardening (not yet done)

- Durability is local-disk SQLite, not replication or consensus.
- Signing is symmetric HMAC, not public-key (see Stage 3 above);
  no transport security yet (roadmap G — Stage 4 gateway).
- Two endpoints, one direction per bridge instance; multi-party and
  bidirectional are design work, not present code.
- Hardware pair source is future work behind the same interface;
  the simulation interface (`measure(side, seq, angle)`) is the seam.


---

## Quarantine addendum — 2026-12-16

**Status: QUARANTINED / FROZEN.** This addendum supersedes the prior stage status for operational purposes. SQEIB is no longer authorized to transmit packets, sync peers, create endpoint sockets, or perform client/server handshakes. The TCP demo entrypoints now fail closed through sqeib/quarantine.py before creating a database directory, binding a socket, or connecting to a peer. Historical implementation, keys, stores, fixtures, and commits are preserved and are not purged. The in-memory packet and lineage code remains available only as historical source/test material; its presence is not operational authorization. No runtime override exists. Reopening requires a new owner decision and separately reviewed authority record.
