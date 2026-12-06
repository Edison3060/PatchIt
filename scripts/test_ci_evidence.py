import os
import subprocess
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

from verify_ci_evidence import PACKAGE, REQUIRED

SCRIPT = Path(__file__).with_name("verify_ci_evidence.py").resolve()


class CiEvidenceTest(unittest.TestCase):
    def setUp(self):
        root = tempfile.TemporaryDirectory()
        self.addCleanup(root.cleanup)
        self.root = Path(root.name)
        self.directory = self.root / "backend/target/surefire-reports"
        self.directory.mkdir(parents=True)
        self.git("init", "-q")
        self.git("-c", "user.name=CI Fixture", "-c", "user.email=ci@example.invalid",
                 "commit", "--allow-empty", "-qm", "synthetic fixture")
        self.revision = self.git("rev-parse", "HEAD")
        for name, cases in REQUIRED.items():
            full_name = PACKAGE + name
            suite = ET.Element("testsuite", name=full_name)
            for case in cases:
                ET.SubElement(suite, "testcase", name=case, classname=full_name)
            ET.ElementTree(suite).write(self.directory / f"TEST-{full_name}.xml")
        self.report = self.directory / f"TEST-{PACKAGE}AssetManagementDatabaseTest.xml"

    def git(self, *arguments):
        return subprocess.check_output(["git", *arguments], cwd=self.root, text=True).strip()

    def check_gate(self, revision=None):
        return subprocess.run([sys.executable, str(SCRIPT)], cwd=self.root, capture_output=True,
                              text=True, env={**os.environ, "GITHUB_SHA": revision or self.revision})

    def assert_refused(self, result, reason):
        self.assertEqual(1, result.returncode)
        self.assertEqual("", result.stdout)
        self.assertTrue(result.stderr.startswith(f"CI_EVIDENCE_REFUSED {reason}"))

    def test_complete_same_revision(self):
        result = self.check_gate()
        self.assertEqual(0, result.returncode, result.stderr)
        expected = {f"{PACKAGE}{name}.{case}" for name, cases in REQUIRED.items() for case in cases}
        self.assertCountEqual(expected, result.stdout.splitlines())
        self.assertEqual("", result.stderr)

    def test_skipped_failed_and_duplicate_case(self):
        original = self.report.read_bytes()
        for defect in ("skipped", "failure", "error", "duplicate"):
            with self.subTest(defect=defect):
                suite = ET.fromstring(original)
                case = suite[0]
                if defect == "duplicate":
                    suite.append(case)
                else:
                    ET.SubElement(case, defect, message="synthetic private detail")
                ET.ElementTree(suite).write(self.report)
                result = self.check_gate()
                self.assert_refused(result, "REQUIRED_CASE_NOT_PASSED")
                self.assertNotIn("synthetic private detail", result.stderr)

    def test_surefire_records_injected_parameters_in_test_name(self):
        names = (
            ("Session21AuthorizationTest", "localHttpControlsAndInternalEvidenceUseTheSameTenantBoundary",
             "(CapturedOutput)"),
            ("Session23RescoreHandoffTest", "journalsProjectedBytesAndCreatesOneTicketPerReviewedAsset",
             "(org.springframework.boot.test.system.CapturedOutput)"),
        )
        for suite_name, method, signature in names:
            path = self.directory / f"TEST-{PACKAGE}service.{suite_name}.xml"
            suite = ET.parse(path)
            case = next(case for case in suite.findall("testcase") if case.get("name") == method)
            case.set("name", method + signature)
            suite.write(path)
        result = self.check_gate()
        self.assertEqual(0, result.returncode, result.stderr)
        for suite_name, method, _ in names:
            self.assertIn(f"{PACKAGE}service.{suite_name}.{method}", result.stdout.splitlines())

    def test_wrong_revision(self):
        self.assert_refused(self.check_gate("0" * 40), "EVENT_REVISION_MISMATCH")

    def test_missing_and_malformed_report(self):
        self.report.write_text("<testsuite>", encoding="utf-8")
        self.assert_refused(self.check_gate(), "REPORT_OR_CHECKOUT_UNAVAILABLE")
        self.report.unlink()
        self.assert_refused(self.check_gate(), "REPORT_OR_CHECKOUT_UNAVAILABLE")


if __name__ == "__main__":
    unittest.main()
