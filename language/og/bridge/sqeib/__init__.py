"""Supersede Quantumly Entangled Information Bridge (SQEIB).

Exact statevector simulation of Bell-pair correlation, supersession
semantics (every packet supersedes prior state, never deletes it),
canonical Ɣơ/.og payloads, hash-chained provenance, zero-droppage
rejection logging. Simulation on classical hardware — not physical
entanglement, not faster-than-light communication; the classical
channel carries the payload. See bridge.py and quantum.py docstrings
for the full honest labelling.
"""
from .bridge import GENESIS, Bridge, ClassicalChannel, Endpoint, packet_hash
from .export import export_bundle, verify_bundle
from .identity import Identity, IdentityError, Keyring, generate_identity
from .quantum import BELL_PHI_PLUS, EntangledPairSource, chsh, correlator
from .store import DurableBridge, DurableEndpoint, LineageStore, StoreCorrupt

__all__ = [
    "GENESIS",
    "BELL_PHI_PLUS",
    "Bridge",
    "ClassicalChannel",
    "Endpoint",
    "EntangledPairSource",
    "chsh",
    "correlator",
    "packet_hash",
    "Identity",
    "IdentityError",
    "Keyring",
    "generate_identity",
    "export_bundle",
    "verify_bundle",
    "DurableBridge",
    "DurableEndpoint",
    "LineageStore",
    "StoreCorrupt",
]
