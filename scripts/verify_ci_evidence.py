import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "io.muzoo.ssc.patchit."
ASSET_TESTS = (
    "grantsOneRevisionAndOneConflictForTwoConcurrentRequests",
    "ticketSearchSortsAndCountsAcrossLargeTenantCollection",
    "keyboardOperatorSeesPersistedColumnAfterBrowserReload",
    "browserRestoresConfirmedColumnWhenStartNetworkFails",
    "browserShowsProvenanceAndIndependentRetestWithoutChangingEvidence",
    "browserShowsMissingAttachmentAndMalformedMarkdownAsInertText",
    "inventoryAndTicketFiltersWorkOnSmallViewportWithKeyboard",
    "ticketSearchAnnouncesStalePageAndKeepsKeyboardExit",
)
REQUIRED = {
    "AssetManagementDatabaseTest": ASSET_TESTS,
    "ImportJournalDatabaseTest": ("migratesFreshDatabaseAndKeepsImportsAtomicAndPrivate",),
    "service.RetestDatabaseTest": ("selectedVerifierResolvesOnceWithTraceableEvidence",),
    "service.SlaDatabaseTest": ("concurrentTicksAndRepeatedTransientFailuresAreBounded",),
    "service.Session21AuthorizationTest": (
        "localHttpControlsAndInternalEvidenceUseTheSameTenantBoundary",
        "loopbackRequestBudgetHasAnObservableBoundary",
    ),
    "service.Session21RestoreDatabaseTest": ("recoveredDatabaseStartsAndRetainsVerifiedRemediation",),
    "service.Session23JudgeItHandoffTest": ("journalsProjectedBytesAndCreatesOneTicketPerReviewedAsset",),
}


def verified_cases(directory):
    for name, required in REQUIRED.items():
        class_name = PACKAGE + name
        suite = ET.parse(directory / f"TEST-{class_name}.xml").getroot()
        if suite.tag != "testsuite" or suite.get("name") != class_name:
            raise ValueError(f"INVALID_SUITE {class_name}")
        for case_name in required:
            names = {case_name}
            if case_name in {"localHttpControlsAndInternalEvidenceUseTheSameTenantBoundary",
                             "journalsProjectedBytesAndCreatesOneTicketPerReviewedAsset"}:
                names.update({case_name + "(CapturedOutput)",
                              case_name + "(org.springframework.boot.test.system.CapturedOutput)"})
            cases = [case for case in suite.findall("testcase")
                     if case.get("name") in names and case.get("classname") == class_name]
            if len(cases) != 1 or any(child.tag not in {"system-out", "system-err"} for child in cases[0]):
                raise ValueError(f"REQUIRED_CASE_NOT_PASSED {class_name}.{case_name}")
            yield f"{class_name}.{case_name}"


def main():
    revision = os.environ.get("GITHUB_SHA", "")
    try:
        checkout = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
        if not re.fullmatch("[0-9a-f]{40}", revision) or revision != checkout:
            raise ValueError("EVENT_REVISION_MISMATCH")
        print("\n".join(verified_cases(Path("backend/target/surefire-reports"))))
        return 0
    except ValueError as error:
        print(f"CI_EVIDENCE_REFUSED {error}", file=sys.stderr)
    except (OSError, ET.ParseError, subprocess.SubprocessError):
        print("CI_EVIDENCE_REFUSED REPORT_OR_CHECKOUT_UNAVAILABLE", file=sys.stderr)
    return 1


if __name__ == "__main__":
    sys.exit(main())
