"""Specification-level tests for zero-droppage-positive-ascension/1.

This suite validates the declarative .og profile and its canonical fixture corpus.
It does not pretend that the repository has a native .og execution engine.
"""
import json
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
PROFILE = ROOT / "profiles" / "zero-droppage-positive-ascension-v1.og"
FIXTURES = (
    ROOT / "profiles" / "test-vectors"
    / "zero-droppage-positive-ascension-v1.json"
)


class PositiveAscensionContractTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.profile_text = PROFILE.read_text(encoding="utf-8")
        cls.corpus = json.loads(FIXTURES.read_text(encoding="utf-8"))
        cls.vectors = {item["id"]: item for item in cls.corpus["vectors"]}

    def test_profile_identity_and_experimental_status(self):
        self.assertIn("id:zero-droppage-positive-ascension/1", self.profile_text)
        self.assertIn("status:EXPERIMENTAL", self.profile_text)
        self.assertEqual(
            self.corpus["profile"], "zero-droppage-positive-ascension/1"
        )

    def test_positive_domain_is_one_through_nine(self):
        self.assertIn("integer_values:1..9", self.profile_text)
        vector = self.vectors["positive-1-through-9"]
        self.assertEqual(vector["input"], [str(n) for n in range(1, 10)])
        self.assertTrue(vector["accepted"])

    def test_sub_binary_values_trigger_deeper_exact_evaluation(self):
        for marker in (
            "comparison:EXACT_RATIONAL",
            "marker:DIG_DEEPER",
            "rounding:FORBIDDEN",
            "zero_collapse:FORBIDDEN",
        ):
            self.assertIn(marker, self.profile_text)
        vector = self.vectors["sub-binary-positive"]
        self.assertEqual(vector["expected"], "DIG_DEEPER_THEN_POSITIVE_CANDIDATE")
        self.assertTrue(vector["sourceLexemePreserved"])

    def test_ten_is_a_polarity_split_not_numeric_coercion(self):
        self.assertIn("token:10", self.profile_text)
        self.assertIn("meaning:POLARITY_SPLIT", self.profile_text)
        self.assertIn("negative_lane_semantics:POLARITY_SENTINEL_ONLY", self.profile_text)
        self.assertIn("source_zero_may_be_rewritten:false", self.profile_text)
        vector = self.vectors["ten-polarity-split"]
        self.assertEqual(vector["expected"]["positiveLane"], 1)
        self.assertEqual(vector["expected"]["negativeLane"], 0)
        self.assertTrue(vector["expected"]["negativeLaneIsSentinel"])

    def test_eleven_requires_divergence_evidence(self):
        self.assertIn("token:11", self.profile_text)
        self.assertIn("without_evidence:REJECT", self.profile_text)
        accepted = self.vectors["eleven-with-divergence"]
        rejected = self.vectors["eleven-without-divergence"]
        self.assertTrue(accepted["accepted"])
        self.assertEqual(len(accepted["divergence"]["sourceDigest"]), 71)
        self.assertFalse(rejected["accepted"])

    def test_other_integer_tokens_are_not_silently_admitted(self):
        self.assertIn("all_other_integer_tokens:REJECT_UNLESS_FUTURE_PROFILE", self.profile_text)
        self.assertFalse(self.vectors["twelve-reserved"]["accepted"])

    def test_source_zero_null_and_empty_remain_distinct(self):
        self.assertFalse(self.corpus["invariants"]["zero_collapse"])
        self.assertEqual(
            self.vectors["source-zero-retained"]["expected"],
            "EXPLICIT_SOURCE_ZERO_UNCHANGED",
        )
        self.assertEqual(self.vectors["null-distinct"]["expected"], "EXPLICIT_NULL_UNCHANGED")
        self.assertEqual(self.vectors["empty-distinct"]["expected"], "EXPLICIT_EMPTY_UNCHANGED")

    def test_positive_projection_ascends_without_mutating_source_order(self):
        self.assertIn("source_order_mutation:false", self.profile_text)
        self.assertIn("projection_sort:EXACT_RATIONAL_ASCENDING", self.profile_text)
        self.assertIn("projection_ties:STABLE_SOURCE_ORDER", self.profile_text)
        vector = self.vectors["event-order"]
        self.assertEqual(vector["expected"], "ASCENDING_PROJECTION_WITH_SOURCE_ORDER_RETAINED")
        self.assertEqual(vector["expectedAscendingProjection"], ["1", "9"])
        self.assertEqual(vector["sourceEventOrderRetained"], [1, 2])
        self.assertFalse(self.vectors["duplicate-event-index"]["accepted"])

    def test_every_vector_has_a_unique_id_and_expected_result(self):
        ids = [item["id"] for item in self.corpus["vectors"]]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertTrue(all("expected" in item and "accepted" in item for item in self.corpus["vectors"]))


if __name__ == "__main__":
    unittest.main()
