import unittest

from language.og.runtime.qbr import (
    AttestationPolicy, AttestationStatement, EntropySample, QBRError,
    obtain_entropy, obtain_verified_attestation,
)


class FakeHardwareProvider:
    provider_id = "test-hsm-01"

    def __init__(self, *, hardware_backed=True, valid=True):
        self.hardware_backed = hardware_backed
        self.valid = valid

    def create_challenge(self):
        return b"C" * 32

    def attest(self, challenge):
        return AttestationStatement(
            self.provider_id, self.hardware_backed, challenge,
            b"opaque-test-attestation", "test-format/1",
        )

    def verify(self, evidence, policy):
        return self.valid


class FakeEntropyProvider:
    source_id = "test-entropy-01"

    def __init__(self, *, physical=False, health="healthy", length=None):
        self.physical = physical
        self.health = health
        self.length = length

    def get_entropy(self, length):
        actual = length if self.length is None else self.length
        return EntropySample(
            b"\xA5" * actual, self.source_id, self.physical, self.health,
        )


class QBRProviderContractTests(unittest.TestCase):
    def setUp(self):
        self.policy = AttestationPolicy(
            frozenset({"test-hsm-01"}),
            require_hardware_backed=True,
            accepted_formats=frozenset({"test-format/1"}),
        )

    def test_hardware_attestation_contract_accepts_verified_evidence(self):
        evidence = obtain_verified_attestation(FakeHardwareProvider(), self.policy)
        self.assertTrue(evidence.hardware_backed)
        self.assertEqual(evidence.challenge, b"C" * 32)

    def test_software_only_identity_cannot_claim_hardware_binding(self):
        with self.assertRaises(QBRError):
            obtain_verified_attestation(
                FakeHardwareProvider(hardware_backed=False), self.policy,
            )

    def test_untrusted_provider_rejected(self):
        policy = AttestationPolicy(frozenset({"other-provider"}))
        with self.assertRaises(QBRError):
            obtain_verified_attestation(FakeHardwareProvider(), policy)

    def test_failed_attestation_verification_rejected(self):
        with self.assertRaises(QBRError):
            obtain_verified_attestation(
                FakeHardwareProvider(valid=False), self.policy,
            )

    def test_entropy_contract_rejects_nonphysical_test_provider(self):
        with self.assertRaises(QBRError):
            obtain_entropy(FakeEntropyProvider(), 32)

    def test_entropy_contract_accepts_healthy_physical_provider_claim(self):
        sample = obtain_entropy(FakeEntropyProvider(physical=True), 32)
        self.assertEqual(len(sample.data), 32)
        self.assertTrue(sample.physical_source)

    def test_entropy_health_failure_rejected(self):
        with self.assertRaises(QBRError):
            obtain_entropy(FakeEntropyProvider(physical=True, health="failed"), 32)

    def test_entropy_wrong_length_rejected(self):
        with self.assertRaises(QBRError):
            obtain_entropy(FakeEntropyProvider(physical=True, length=7), 32)

    def test_entropy_size_is_bounded(self):
        with self.assertRaises(QBRError):
            obtain_entropy(FakeEntropyProvider(physical=True), 4097)


    def test_attestation_rejects_non_string_provider_id(self):
        with self.assertRaises(QBRError):
            AttestationStatement(7, True, b"C" * 32, b"evidence", "test-format/1")

    def test_attestation_rejects_non_boolean_hardware_flag(self):
        with self.assertRaises(QBRError):
            AttestationStatement("provider", "yes", b"C" * 32, b"evidence", "test-format/1")

    def test_policy_rejects_mutable_or_malformed_provider_allowlist(self):
        with self.assertRaises(QBRError):
            AttestationPolicy({"provider"})
        with self.assertRaises(QBRError):
            AttestationPolicy(frozenset({7}))

    def test_policy_rejects_non_boolean_hardware_requirement(self):
        with self.assertRaises(QBRError):
            AttestationPolicy(frozenset({"provider"}), require_hardware_backed=1)

    def test_entropy_rejects_non_string_source_id(self):
        with self.assertRaises(QBRError):
            EntropySample(b"x", 9, True, "healthy")

    def test_entropy_rejects_non_string_health_status(self):
        with self.assertRaises(QBRError):
            EntropySample(b"x", "source", True, ["healthy"])

    def test_entropy_rejects_non_boolean_physical_claim(self):
        with self.assertRaises(QBRError):
            EntropySample(b"x", "source", "yes", "healthy")


if __name__ == "__main__":
    unittest.main()
