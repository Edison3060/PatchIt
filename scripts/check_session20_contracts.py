import json
import os
import unittest
from pathlib import Path

from posture_export_preview import PreviewLedger, VALIDATOR, read_snapshot


FIXTURES = Path(__file__).resolve().parents[1] / "fixtures" / "session20"
TENANT = "10000000-0000-4000-8000-000000000020"


class PostureContractTest(unittest.TestCase):
    def setUp(self):
        self.raw = (FIXTURES / "posture-export-valid.json").read_bytes()

    def test_positive_fixture_preserves_all_fields(self):
        VALIDATOR.check_schema(VALIDATOR.schema)
        snapshot = read_snapshot(self.raw, TENANT)
        self.assertEqual(snapshot, json.loads(self.raw))
        self.assertEqual(snapshot["period"], {
            "startUtc": "2025-02-01T00:00:00Z", "endExclusiveUtc": "2025-03-01T00:00:00Z"})
        self.assertEqual(snapshot["sourceCutoffUtc"], "2025-03-01T00:00:00Z")
        self.assertEqual(snapshot["denominator"], {"eligibleAssets": 2, "eligibleTickets": 3})
        self.assertEqual(snapshot["exclusions"], {
            "unenrolledAssets": 1, "retiredAssets": 0, "unboundTickets": 1, "outOfCohortTickets": 0})
        self.assertEqual(snapshot["summary"]["meanVerifiedRemediationSeconds"], 259200)
        self.assertEqual(snapshot["provenance"]["freshness"], "SOURCE_UNVERIFIED")
        ledger = PreviewLedger(TENANT)
        self.assertEqual(ledger.accept(self.raw), "IMPORTED")
        self.assertEqual(ledger.snapshot_count, 1)

    @unittest.skipUnless(os.getenv("PATCHIT_TEST_POSTURE_EXPORT_PATH"),
                         "Give PATCHIT_TEST_POSTURE_EXPORT_PATH for the PostgreSQL fixture output")
    def test_actual_producer_bytes(self):
        raw = Path(os.environ["PATCHIT_TEST_POSTURE_EXPORT_PATH"]).read_bytes()
        snapshot = read_snapshot(raw, TENANT)
        self.assertEqual(snapshot["denominator"], {"eligibleAssets": 2, "eligibleTickets": 3})
        self.assertEqual(snapshot["exclusions"], dict.fromkeys(
            ("unenrolledAssets", "retiredAssets", "unboundTickets", "outOfCohortTickets"), 0))
        self.assertEqual(snapshot["period"]["endExclusiveUtc"], snapshot["sourceCutoffUtc"])
        self.assertEqual(snapshot["summary"]["verifiedClosedInPeriod"], 2)
        self.assertEqual(snapshot["summary"]["meanVerifiedRemediationSeconds"], 259200)
        self.assertEqual(snapshot["provenance"]["freshness"], "SOURCE_UNVERIFIED")


if __name__ == "__main__":
    unittest.main(verbosity=2)
