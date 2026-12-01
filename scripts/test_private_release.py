import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
VALIDATOR = ROOT / "scripts/check_private_release.py"
HANDOFF = ROOT / "docs/phase-12/PRIVATE-RELEASE-EVIDENCE.json"


class ReleaseRecordTest(unittest.TestCase):
    def run_record(self, path):
        return subprocess.run([sys.executable, str(VALIDATOR), str(path)], check=False,
                              capture_output=True, text=True)

    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.path = Path(temporary.name) / "record.json"
        self.record = json.loads(HANDOFF.read_text(encoding="utf-8"))

    def ready_control(self):
        self.record.update(candidateRevision="a" * 40, lastAccepted="JR-240", nextUnresolved=None)
        self.record["gates"] = {gate: {"status": "passed", "evidenceSha256": "b" * 64}
                                for gate in self.record["gates"]}

    def check_fixture(self):
        self.path.write_text(json.dumps(self.record), encoding="utf-8")
        original = self.path.read_bytes()
        result = self.run_record(self.path)
        self.assertEqual(original, self.path.read_bytes())
        return result

    def test_handoff_identifies_pending_work(self):
        result = self.run_record(HANDOFF)
        self.assertEqual(2, result.returncode)
        report = json.loads(result.stdout)
        self.assertEqual("RELEASE_BLOCKED", report["outcome"])
        self.assertEqual("JR-240", report["lastAssessed"])
        self.assertIsNone(report["lastAccepted"])
        self.assertEqual("JR-222", report["nextUnresolved"])

    def test_complete_synthetic_record_is_ready_for_review(self):
        self.ready_control()
        result = self.check_fixture()
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual({"outcome": "RELEASE_RECORD_READY_FOR_REVIEW", "lastAssessed": "JR-240",
                          "lastAccepted": "JR-240", "nextUnresolved": None, "blockers": []},
                         json.loads(result.stdout))


if __name__ == "__main__":
    unittest.main()
