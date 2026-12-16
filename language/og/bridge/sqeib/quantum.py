#!/usr/bin/env python3
"""Exact statevector simulation of a Bell pair, for SQEIB correlation tags.

HONEST LABEL: this is exact quantum-state *simulation* on classical
hardware. It is entanglement-inspired correlation for information
bridging. It is NOT physical entanglement, and it is NOT
faster-than-light communication: no payload travels through the pair.
The classical channel carries the actual payload; the pair only
supplies a correlation check both endpoints can verify.

The joint state |Phi+> = (|00> + |11>) / sqrt(2) is held as a
4-component complex statevector. Measurement probabilities and
correlators are computed from that statevector exactly (no sampling
approximation in the expectation values). Sampled joint outcomes are
drawn from the exact probabilities with a seeded RNG so runs are
reproducible; in a hardware deployment the two halves would be
physically distributed, while here the simulator necessarily holds
the joint state in one process. That centralisation is a simulation
limit, stated plainly.
"""
from __future__ import annotations

import cmath
import hashlib
import math
import random

# Basis order: |00>, |01>, |10>, |11>  (qubit A, qubit B)
BELL_PHI_PLUS = (complex(1 / math.sqrt(2)), 0j, 0j, complex(1 / math.sqrt(2)))


def _observable(theta: float) -> tuple[tuple[complex, complex], tuple[complex, complex]]:
    """cos(theta) Z + sin(theta) X, the measurement observable at angle theta."""
    c, s = math.cos(theta), math.sin(theta)
    return ((complex(c), complex(s)), (complex(s), complex(-c)))


def _kron2(a, b):
    """Kronecker product of two 2x2 matrices -> 4x4."""
    return tuple(
        tuple(a[i // 2][j // 2] * b[i % 2][j % 2] for j in range(4))
        for i in range(4)
    )


def expectation(state, matrix) -> float:
    """<state| M |state> for a 4x4 matrix; result is real for observables."""
    total = 0j
    for i in range(4):
        for j in range(4):
            total += state[i].conjugate() * matrix[i][j] * state[j]
    return total.real


def correlator(theta_a: float, theta_b: float, state=BELL_PHI_PLUS) -> float:
    """E(a, b) = <A(theta_a) x B(theta_b)> computed from the statevector."""
    return expectation(state, _kron2(_observable(theta_a), _observable(theta_b)))


def chsh(state=BELL_PHI_PLUS) -> float:
    """CHSH S value at the standard optimal angles for |Phi+>.

    Classical (local hidden variable) bound: |S| <= 2.
    Quantum bound (Tsirelson): |S| <= 2*sqrt(2) ~= 2.828.
    """
    a, a2 = 0.0, math.pi / 2
    b, b2 = math.pi / 4, -math.pi / 4
    # E(theta_a, theta_b) = cos(theta_a - theta_b) for |Phi+>, so the
    # maximising arrangement puts the minus sign on the last term.
    return abs(
        correlator(a, b, state)
        + correlator(a, b2, state)
        + correlator(a2, b, state)
        - correlator(a2, b2, state)
    )


def joint_probabilities(theta_a: float, theta_b: float, state=BELL_PHI_PLUS):
    """Exact P(outcome_a, outcome_b), outcomes in {+1, -1}, from the state.

    Uses projectors (I + s*A)/2 x (I + t*B)/2 against the statevector.
    Returns dict {(s, t): probability}.
    """
    ident = ((1 + 0j, 0j), (0j, 1 + 0j))

    def projector(theta, sign):
        obs = _observable(theta)
        return tuple(
            tuple((ident[i][j] + sign * obs[i][j]) / 2 for j in range(2))
            for i in range(2)
        )

    probs = {}
    for s in (+1, -1):
        for t in (+1, -1):
            m = _kron2(projector(theta_a, s), projector(theta_b, t))
            probs[(s, t)] = expectation(state, m)
    return probs


class EntangledPairSource:
    """Simulated source of Bell pairs, one fresh pair per sequence number.

    Each sequence number consumes one pair (measurement collapses it).
    Joint outcomes are sampled once from the exact statevector
    probabilities and cached, so endpoint A and endpoint B reading
    "their half" of pair `seq` see consistent correlated outcomes.
    Seeded for reproducibility. Simulation only — see module docstring.
    """

    def __init__(self, pair_id: str, seed: int):
        self.pair_id = pair_id
        self._seed = seed
        self._cache: dict[tuple[int, float, float], tuple[int, int]] = {}

    def _rng_for(self, seq: int) -> random.Random:
        digest = hashlib.sha256(f"{self.pair_id}:{self._seed}:{seq}".encode()).digest()
        return random.Random(int.from_bytes(digest[:8], "big"))

    def joint_outcomes(self, seq: int, theta_a: float, theta_b: float) -> tuple[int, int]:
        key = (seq, theta_a, theta_b)
        if key not in self._cache:
            probs = joint_probabilities(theta_a, theta_b)
            outcomes = [(+1, +1), (+1, -1), (-1, +1), (-1, -1)]
            weights = [max(probs[o], 0.0) for o in outcomes]
            self._cache[key] = self._rng_for(seq).choices(outcomes, weights=weights, k=1)[0]
        return self._cache[key]

    def measure(self, side: str, seq: int, theta: float) -> int:
        """Outcome (+1/-1) for one endpoint measuring pair `seq` at `theta`.

        Both endpoints measure at the same agreed angle for a packet,
        where |Phi+> outcomes are perfectly correlated.
        """
        outcome_a, outcome_b = self.joint_outcomes(seq, theta, theta)
        if side == "A":
            return outcome_a
        if side == "B":
            return outcome_b
        raise ValueError("side must be 'A' or 'B'")
