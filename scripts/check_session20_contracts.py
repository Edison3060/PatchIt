import json
import os
import unittest
from pathlib import Path

from posture_export_preview import PreviewLedger, VALIDATOR, content_id, read_snapshot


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

    def test_exact_and_reformatted_replays_do_not_add_a_period(self):
        ledger = PreviewLedger(TENANT)
        self.assertEqual(ledger.accept(self.raw), "IMPORTED")
        self.assertEqual(ledger.accept(self.raw), "DUPLICATE")
        reformatted = json.dumps(json.loads(self.raw), sort_keys=True, separators=(",", ":")).encode()
        self.assertNotEqual(reformatted, self.raw)
        self.assertEqual(ledger.accept(reformatted), "DUPLICATE")
        self.assertEqual(ledger.snapshot_count, 1)

    def test_changed_snapshot_cannot_replace_overlapping_period(self):
        ledger = PreviewLedger(TENANT)
        self.assertEqual(ledger.accept(self.raw), "IMPORTED")
        changed = json.loads(self.raw)
        changed["exclusions"]["unboundTickets"] += 1
        replacement = self.with_content_id(changed)
        self.assertNotEqual(json.loads(replacement)["snapshotId"], json.loads(self.raw)["snapshotId"])
        with self.assertRaisesRegex(ValueError, "^OVERLAPPING_WINDOW$"):
            ledger.accept(replacement)
        self.assertEqual(ledger.accept(self.raw), "DUPLICATE")
        self.assertEqual(ledger.snapshot_count, 1)

    def test_adjacent_complete_month_is_accepted(self):
        ledger = PreviewLedger(TENANT)
        self.assertEqual(ledger.accept(self.raw), "IMPORTED")
        adjacent = json.loads(self.raw)
        adjacent["period"] = {"startUtc": "2025-03-01T00:00:00Z", "endExclusiveUtc": "2025-04-01T00:00:00Z"}
        adjacent["sourceCutoffUtc"] = "2025-04-01T00:00:00Z"
        self.assertEqual(ledger.accept(self.with_content_id(adjacent)), "IMPORTED")
        self.assertEqual(ledger.snapshot_count, 2)

    def test_wrong_tenant_and_invalid_inputs_do_not_add_a_period(self):
        ledger = PreviewLedger(TENANT)
        foreign = json.loads(self.raw)
        foreign["tenantId"] = "20000000-0000-4000-8000-000000000020"
        unsigned_change = json.loads(self.raw)
        unsigned_change["summary"]["reopenedInPeriod"] = 2
        empty_period = json.loads(self.raw)
        empty_period["period"]["startUtc"] = empty_period["period"]["endExclusiveUtc"]
        wrong_cutoff = json.loads(self.raw)
        wrong_cutoff["sourceCutoffUtc"] = "2025-02-01T00:00:00Z"
        scenarios = (
            ("TENANT_MISMATCH", self.with_content_id(foreign)),
            ("INVALID_CONTENT_ID", json.dumps(unsigned_change).encode()),
            ("INVALID_WINDOW", self.with_content_id(empty_period)),
            ("INVALID_CUTOFF", self.with_content_id(wrong_cutoff)),
            ("INVALID_SCHEMA", (FIXTURES / "posture-export-invalid.json").read_bytes()),
            ("INVALID_COUNTS", (FIXTURES / "posture-export-inconsistent-counts.json").read_bytes()),
            ("INVALID_JSON", self.raw.replace(b'"eligibleAssets": 2', b'"eligibleAssets": 2, "eligibleAssets": 2')),
            ("INVALID_JSON", self.raw.replace(b'"eligibleAssets": 2', b'"eligibleAssets": 2.0')),
            ("INVALID_SIZE", b" " * 8193),
        )
        for code, payload in scenarios:
            with self.subTest(code=code):
                with self.assertRaisesRegex(ValueError, "^" + code + "$"):
                    ledger.accept(payload)
                self.assertEqual(ledger.snapshot_count, 0)

    @staticmethod
    def with_content_id(snapshot):
        snapshot["snapshotId"] = content_id(snapshot)
        return json.dumps(snapshot).encode()

    @unittest.skipUnless(os.getenv("RESOLVE_TEST_POSTURE_EXPORT_PATH"),
                         "Give RESOLVE_TEST_POSTURE_EXPORT_PATH for the PostgreSQL fixture output")
    def test_actual_producer_bytes(self):
        raw = Path(os.environ["RESOLVE_TEST_POSTURE_EXPORT_PATH"]).read_bytes()
        snapshot = read_snapshot(raw, TENANT)
        self.assertEqual(snapshot["denominator"], {"eligibleAssets": 2, "eligibleTickets": 3})
        self.assertEqual(snapshot["exclusions"], dict.fromkeys(
            ("unenrolledAssets", "retiredAssets", "unboundTickets", "outOfCohortTickets"), 0))
        self.assertEqual(snapshot["period"], {
            "startUtc": "2025-02-01T00:00:00Z", "endExclusiveUtc": "2025-03-01T00:00:00Z"})
        self.assertEqual(snapshot["period"]["endExclusiveUtc"], snapshot["sourceCutoffUtc"])
        self.assertEqual(snapshot["summary"]["exposedAssetsAtCutoff"], 1)
        self.assertEqual(snapshot["summary"]["openTicketsAtCutoff"], 2)
        self.assertEqual(snapshot["summary"]["verifiedClosedInPeriod"], 2)
        self.assertEqual(snapshot["summary"]["meanVerifiedRemediationSeconds"], 259200)
        self.assertEqual(snapshot["snapshotId"], content_id(snapshot))
        self.assertEqual(snapshot["provenance"], {
            "sourceApp": "Resolve", "assurance": "UNSIGNED_PREVIEW", "freshness": "SOURCE_UNVERIFIED"})


    @unittest.skipUnless(os.getenv("RESOLVE_TEST_POSTURE_EXPORT_PATH"),
                         "Give RESOLVE_TEST_POSTURE_EXPORT_PATH for the PostgreSQL fixture output")
    def test_application_bytes_replay_and_period_refusals(self):
        raw = Path(os.environ["RESOLVE_TEST_POSTURE_EXPORT_PATH"]).read_bytes()
        ledger = PreviewLedger(TENANT)
        self.assertEqual(ledger.accept(raw), "IMPORTED")
        self.assertEqual(ledger.accept(raw), "DUPLICATE")

        changed = json.loads(raw)
        changed["exclusions"]["unboundTickets"] += 1
        with self.assertRaisesRegex(ValueError, "^OVERLAPPING_WINDOW$"):
            ledger.accept(self.with_content_id(changed))

        stale = json.loads(raw)
        stale["sourceCutoffUtc"] = stale["period"]["startUtc"]
        with self.assertRaisesRegex(ValueError, "^INVALID_CUTOFF$"):
            ledger.accept(self.with_content_id(stale))

        self.assertEqual(ledger.snapshot_count, 1)
        self.assertEqual(ledger.accept(raw), "DUPLICATE")


if __name__ == "__main__":
    unittest.main(verbosity=2)
