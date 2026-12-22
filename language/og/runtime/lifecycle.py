"""Deterministic, capability-explicit seed runtime primitives for Ɣơ.

This module is a bootstrap foundation, not a native Ɣơ VM or production scheduler.
It performs no I/O, starts no workers, and reads no wall clock.
"""
from __future__ import annotations

from dataclasses import dataclass
from enum import Enum
from typing import FrozenSet


NANOSECONDS_PER_HOUR = 3_600_000_000_000
HARD_WORK_NS = 12 * NANOSECONDS_PER_HOUR
SOFT_WORK_NS = 12 * NANOSECONDS_PER_HOUR
CYCLE_NS = HARD_WORK_NS + SOFT_WORK_NS


class RuntimePolicyError(ValueError):
    """A runtime policy, budget, or capability check failed."""


class WorkPhase(str, Enum):
    HARD_WORK = "hard-work"
    SOFT_WORK = "soft-work"


def phase_at(elapsed_ns: int) -> WorkPhase:
    """Return the 12h/12h phase at monotonic elapsed time from an epoch."""
    if isinstance(elapsed_ns, bool) or not isinstance(elapsed_ns, int):
        raise TypeError("elapsed_ns must be an integer")
    if elapsed_ns < 0:
        raise RuntimePolicyError("elapsed_ns cannot be negative")
    position = elapsed_ns % CYCLE_NS
    return WorkPhase.HARD_WORK if position < HARD_WORK_NS else WorkPhase.SOFT_WORK


@dataclass(frozen=True)
class ResourceBudget:
    """Finite per-interval resource ceilings; values are abstract accounting units."""
    cpu_units: int
    memory_bytes: int
    io_bytes: int
    worker_slots: int

    def __post_init__(self) -> None:
        for name, value in self.as_dict().items():
            if isinstance(value, bool) or not isinstance(value, int) or value < 0:
                raise RuntimePolicyError(f"{name} must be a non-negative integer")

    def as_dict(self) -> dict[str, int]:
        return {
            "cpu_units": self.cpu_units,
            "memory_bytes": self.memory_bytes,
            "io_bytes": self.io_bytes,
            "worker_slots": self.worker_slots,
        }

    def debit(self, **usage: int) -> "ResourceBudget":
        unknown = set(usage) - set(self.as_dict())
        if unknown:
            raise RuntimePolicyError(f"unknown resource dimensions: {sorted(unknown)}")
        remaining = self.as_dict()
        for name, amount in usage.items():
            if isinstance(amount, bool) or not isinstance(amount, int) or amount < 0:
                raise RuntimePolicyError(f"{name} usage must be a non-negative integer")
            if amount > remaining[name]:
                raise RuntimePolicyError(f"{name} budget exceeded")
            remaining[name] -= amount
        return ResourceBudget(**remaining)


@dataclass(frozen=True)
class Capability:
    """A narrow, explicit authority label with exact resource scopes."""
    name: str
    scopes: FrozenSet[str]

    def __post_init__(self) -> None:
        if not self.name or not self.name.strip():
            raise RuntimePolicyError("capability name cannot be empty")
        if any(not scope or not scope.strip() for scope in self.scopes):
            raise RuntimePolicyError("capability scopes cannot contain empty values")


@dataclass(frozen=True)
class CapabilitySet:
    grants: tuple[Capability, ...] = ()

    def require(self, capability_name: str, scope: str) -> None:
        if not capability_name or not scope:
            raise RuntimePolicyError("capability and scope must be explicit")
        if not any(
            grant.name == capability_name and scope in grant.scopes
            for grant in self.grants
        ):
            raise RuntimePolicyError(
                f"missing capability {capability_name!r} for scope {scope!r}"
            )


class LifecycleState(str, Enum):
    BOOT = "boot"
    SENSE = "sense"
    HARD_WORK = "hard-work"
    SOFT_WORK = "soft-work"
    REPAIR = "repair"
    VERIFY = "verify"
    HIBERNATE = "hibernate"


_ALLOWED_TRANSITIONS = {
    LifecycleState.BOOT: frozenset({LifecycleState.SENSE, LifecycleState.VERIFY, LifecycleState.HIBERNATE}),
    LifecycleState.SENSE: frozenset({LifecycleState.HARD_WORK, LifecycleState.SOFT_WORK, LifecycleState.REPAIR, LifecycleState.HIBERNATE}),
    LifecycleState.HARD_WORK: frozenset({LifecycleState.SOFT_WORK, LifecycleState.REPAIR, LifecycleState.VERIFY, LifecycleState.HIBERNATE}),
    LifecycleState.SOFT_WORK: frozenset({LifecycleState.HARD_WORK, LifecycleState.REPAIR, LifecycleState.VERIFY, LifecycleState.HIBERNATE}),
    LifecycleState.REPAIR: frozenset({LifecycleState.VERIFY, LifecycleState.HIBERNATE}),
    LifecycleState.VERIFY: frozenset({LifecycleState.SENSE, LifecycleState.HARD_WORK, LifecycleState.SOFT_WORK, LifecycleState.HIBERNATE}),
    LifecycleState.HIBERNATE: frozenset({LifecycleState.BOOT}),
}


@dataclass(frozen=True)
class Lifecycle:
    state: LifecycleState = LifecycleState.BOOT

    def transition(self, target: LifecycleState) -> "Lifecycle":
        if not isinstance(target, LifecycleState):
            raise TypeError("target must be a LifecycleState")
        if target not in _ALLOWED_TRANSITIONS[self.state]:
            raise RuntimePolicyError(
                f"transition {self.state.value!r} -> {target.value!r} is not allowed"
            )
        return Lifecycle(target)
