import argparse
import json
import shutil
import subprocess
import sys
import tempfile
from datetime import timedelta
from pathlib import Path

from rehearse_recovery import EMPTY_SQL, psql, timestamp


def main():
    parser = argparse.ArgumentParser(description="Verify rejected bundles leave a disposable restore target empty")
    parser.add_argument("--database", required=True)
    parser.add_argument("--port", required=True, type=int)
    parser.add_argument("--bundle", required=True, type=Path)
    parser.add_argument("--expected-migrations", required=True, type=Path)
    parser.add_argument("--not-before", required=True)
    args = parser.parse_args()
    command = [sys.executable, str(Path(__file__).with_name("rehearse_recovery.py")), "restore",
               "--database", args.database, "--port", str(args.port),
               "--expected-migrations", str(args.expected_migrations)]

    def reject(bundle, not_before, reason):
        result = subprocess.run([*command, "--bundle", str(bundle), "--not-before", not_before],
                                text=True, capture_output=True, check=False, timeout=20)
        expected = f"RECOVERY_REFUSED {reason}\n"
        if result.returncode != 2 or result.stderr != expected or result.stdout:
            raise AssertionError(f"Expected {reason} and exit 2, got exit {result.returncode}")
        if psql(args, EMPTY_SQL) != b"t":
            raise AssertionError("Rejected restore changed the empty target")
        print(f"{reason}: exit 2, target remains empty")

    manifest = json.loads((args.bundle / "manifest.json").read_text(encoding="utf-8"))
    with tempfile.TemporaryDirectory(prefix=".patchit-rejections-", dir=args.bundle.parent) as temporary:
        root = Path(temporary)
        missing = shutil.copytree(args.bundle, root / "missing")
        (missing / "media" / next(iter(manifest["media"]))).unlink()
        reject(missing, args.not_before, "MEDIA_SET_MISMATCH")

        mismatch = shutil.copytree(args.bundle, root / "mismatch")
        wrong = dict(manifest, migrations=manifest["migrations"][:-1])
        (mismatch / "manifest.json").write_text(json.dumps(wrong), encoding="utf-8")
        reject(mismatch, args.not_before, "MIGRATION_LEDGER_MISMATCH")

        stale = timestamp(manifest["capturedAt"]) + timedelta(seconds=1)
        reject(args.bundle, stale.isoformat().replace("+00:00", "Z"), "CAPTURE_OUTSIDE_WINDOW")

        corrupt = shutil.copytree(args.bundle, root / "corrupt")
        with (corrupt / "database.dump").open("ab") as archive:
            archive.write(b"synthetic damaged backup")
        reject(corrupt, args.not_before, "ARCHIVE_DIGEST_MISMATCH")


if __name__ == "__main__":
    main()
