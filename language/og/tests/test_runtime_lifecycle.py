import unittest

from language.og.runtime.lifecycle import (
    Capability,
    CapabilitySet,
    Lifecycle,
    LifecycleState,
    NANOSECONDS_PER_HOUR,
    ResourceBudget,
    RuntimePolicyError,
    WorkPhase,
    phase_at,
)


class RuntimeLifecycleTests(unittest.TestCase):
    def test_twelve_hour_phase_boundaries_are_exact(self):
        self.assertEqual(phase_at(0), WorkPhase.HARD_WORK)
        self.assertEqual(phase_at(12 * NANOSECONDS_PER_HOUR - 1), WorkPhase.HARD_WORK)
        self.assertEqual(phase_at(12 * NANOSECONDS_PER_HOUR), WorkPhase.SOFT_WORK)
        self.assertEqual(phase_at(24 * NANOSECONDS_PER_HOUR - 1), WorkPhase.SOFT_WORK)
        self.assertEqual(phase_at(24 * NANOSECONDS_PER_HOUR), WorkPhase.HARD_WORK)

    def test_phase_is_deterministic_and_dst_independent(self):
        instant = 19 * NANOSECONDS_PER_HOUR + 17
        self.assertEqual(phase_at(instant), phase_at(instant))
        self.assertEqual(phase_at(instant), WorkPhase.SOFT_WORK)

    def test_negative_and_non_integer_elapsed_time_rejected(self):
        with self.assertRaises(RuntimePolicyError):
            phase_at(-1)
        with self.assertRaises(TypeError):
            phase_at(1.5)

    def test_budget_debit_returns_new_bounded_budget(self):
        initial = ResourceBudget(100, 4096, 2048, 4)
        remaining = initial.debit(cpu_units=25, memory_bytes=1024)
        self.assertEqual(remaining, ResourceBudget(75, 3072, 2048, 4))
        self.assertEqual(initial.cpu_units, 100)

    def test_budget_cannot_be_exceeded_or_negative(self):
        with self.assertRaises(RuntimePolicyError):
            ResourceBudget(1, -1, 0, 0)
        with self.assertRaises(RuntimePolicyError):
            ResourceBudget(2, 2, 2, 1).debit(io_bytes=3)

    def test_unknown_budget_dimension_rejected(self):
        with self.assertRaises(RuntimePolicyError):
            ResourceBudget(1, 1, 1, 1).debit(network_bytes=1)

    def test_capabilities_are_explicit_and_exactly_scoped(self):
        grants = CapabilitySet((Capability("file.read", frozenset({"workspace/docs"})),))
        grants.require("file.read", "workspace/docs")
        with self.assertRaises(RuntimePolicyError):
            grants.require("file.read", "secrets")
        with self.assertRaises(RuntimePolicyError):
            CapabilitySet().require("network.connect", "internet")

    def test_lifecycle_rejects_undeclared_transition(self):
        lifecycle = Lifecycle()
        with self.assertRaises(RuntimePolicyError):
            lifecycle.transition(LifecycleState.HARD_WORK)
        self.assertEqual(
            lifecycle.transition(LifecycleState.SENSE).state,
            LifecycleState.SENSE,
        )

    def test_repair_must_pass_through_verification_before_work(self):
        lifecycle = Lifecycle(LifecycleState.SENSE).transition(LifecycleState.REPAIR)
        lifecycle = lifecycle.transition(LifecycleState.VERIFY)
        self.assertEqual(
            lifecycle.transition(LifecycleState.HARD_WORK).state,
            LifecycleState.HARD_WORK,
        )
        with self.assertRaises(RuntimePolicyError):
            Lifecycle(LifecycleState.REPAIR).transition(LifecycleState.HARD_WORK)


if __name__ == "__main__":
    unittest.main()
