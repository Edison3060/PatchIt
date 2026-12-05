import json
from pathlib import Path
import re
import subprocess
import sys


def main():
    try:
        report = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
        tracked = set(subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0"))
        findings = []
        for result in report.get("Results", []):
            target = result["Target"].removeprefix("/src/")
            safe_target = (target if target in tracked and re.fullmatch(r"[A-Za-z0-9_./ -]+", target)
                           else "[path withheld]")
            for entry in result.get("Secrets", []):
                rule = entry.get("RuleID", "")
                line = entry.get("StartLine")
                safe_rule = rule if re.fullmatch(r"[A-Za-z0-9_-]{1,80}", rule) else "unknown-rule"
                findings.append((safe_rule, safe_target, line if type(line) is int and line > 0 else "?"))
        if findings:
            for rule, target, line in findings:
                print(f"Trivy secret rule {rule} at {target}:{line}")
            return
    except (OSError, ValueError, KeyError, IndexError, TypeError, AttributeError, subprocess.SubprocessError):
        pass
    print("Trivy secret scan failed without readable findings. Check the scanner in a restricted environment.")


if __name__ == "__main__":
    main()
