import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from datetime import datetime, timezone
from pathlib import Path

VERSION = "resolve-recovery-rehearsal/1"
DB_NAME = re.compile(r"resolve_test_session21_[a-z0-9]{1,32}")
REF = re.compile(r"ev_[A-Za-z0-9_-]{1,64}")
SHA256 = re.compile(r"[0-9a-f]{64}")
LEDGER_SQL = """
SELECT CASE WHEN bool_and(success) THEN json_agg(json_build_array(version, checksum) ORDER BY installed_rank) END
FROM resolve.flyway_schema_history WHERE version IS NOT NULL
"""
CONTENTS_SQL = """
SELECT json_build_array(
    (SELECT jsonb_agg(a ORDER BY tenant_id, asset_id) FROM resolve.assets a),
    (SELECT jsonb_agg(t ORDER BY tenant_id, ticket_id) FROM resolve.tickets t),
    (SELECT jsonb_agg(p ORDER BY tenant_id, import_batch_id) FROM resolve.source_import_payloads p),
    (SELECT jsonb_agg(r ORDER BY tenant_id, import_batch_id, source_finding_id, asset_ref)
        FROM resolve.source_import_records r),
    (SELECT jsonb_agg(s ORDER BY tenant_id, event_sequence) FROM resolve.sla_history s),
    (SELECT jsonb_agg(r ORDER BY tenant_id, ticket_id, request_id) FROM resolve.retest_requests r),
    (SELECT jsonb_agg(v ORDER BY tenant_id, ticket_id, verification_id) FROM resolve.verifications v),
    (SELECT jsonb_agg(a ORDER BY tenant_id, event_id) FROM resolve.audit_events a))
"""
REFERENCES_SQL = """
SELECT json_agg(evidence_ref ORDER BY evidence_ref) FROM (
    SELECT evidence_ref FROM resolve.retest_requests
    UNION
    SELECT evidence_ref FROM resolve.verifications
) references_to_media
"""
EMPTY_SQL = """
SELECT NOT EXISTS (
    SELECT 1 FROM pg_namespace
    WHERE nspname <> 'public' AND nspname <> 'information_schema' AND nspname !~ '^pg_'
) AND NOT EXISTS (
    SELECT 1 FROM pg_class WHERE relnamespace = 'public'::regnamespace
) AND NOT EXISTS (
    SELECT 1 FROM pg_proc WHERE pronamespace = 'public'::regnamespace
) AND NOT EXISTS (
    SELECT 1 FROM pg_type WHERE typnamespace = 'public'::regnamespace
)
"""


class Refused(Exception):
    pass


def timestamp(value):
    if not isinstance(value, str) or not value.endswith("Z"):
        raise Refused("INVALID_TIMESTAMP")
    return datetime.fromisoformat(value[:-1] + "+00:00")


def digest(path):
    if path.is_symlink() or not path.is_file():
        raise Refused("MISSING_OR_UNSAFE_FILE")
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def psql(args, query):
    return postgres(args, "psql", "-XAt", "-v", "ON_ERROR_STOP=1", "-c", query).strip()


def postgres(args, command, *options):
    if not DB_NAME.fullmatch(args.database) or not 1024 <= args.port <= 65535:
        raise Refused("UNSAFE_DATABASE")
    env = {key: value for key, value in os.environ.items() if not key.startswith("PG") or key == "PGPASSFILE"}
    env["PGTZ"] = "UTC"
    result = subprocess.run(
        [command, "--host=127.0.0.1", f"--port={args.port}", "--username=resolve_test",
         f"--dbname={args.database}", "--no-password", *options],
        env=env, capture_output=True, check=False, timeout=120)
    if result.returncode:
        raise Refused({"psql": "DATABASE_QUERY_FAILED", "pg_dump": "DUMP_FAILED",
                       "pg_restore": "RESTORE_FAILED"}[command])
    return result.stdout


def snapshot(args):
    ledger = json.loads(psql(args, LEDGER_SQL))
    refs = json.loads(psql(args, REFERENCES_SQL))
    contents = json.loads(psql(args, CONTENTS_SQL))
    if (not ledger or not refs or any(not rows for rows in contents)
            or not all(REF.fullmatch(ref) for ref in refs)):
        raise Refused("INCOMPLETE_SYNTHETIC_FIXTURE")
    encoded = json.dumps(contents, sort_keys=True, separators=(",", ":")).encode()
    return ledger, set(refs), hashlib.sha256(encoded).hexdigest()


def validate_media(directory, expected):
    if directory.is_symlink() or not directory.is_dir():
        raise Refused("MEDIA_DIRECTORY_UNAVAILABLE")
    if {path.name for path in directory.iterdir()} != set(expected):
        raise Refused("MEDIA_SET_MISMATCH")
    for ref, sha in expected.items():
        if not REF.fullmatch(ref) or not isinstance(sha, str) or not SHA256.fullmatch(sha):
            raise Refused("INVALID_MEDIA_ENTRY")
        if digest(directory / ref) != sha:
            raise Refused("MEDIA_DIGEST_MISMATCH")


def capture(args):
    bundle = args.bundle
    if bundle.exists() or bundle.is_symlink():
        raise Refused("BUNDLE_EXISTS")
    if args.media.is_symlink() or not args.media.is_dir():
        raise Refused("MEDIA_DIRECTORY_UNAVAILABLE")
    captured = datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")
    before = snapshot(args)
    ledger, refs, content_sha = before
    with tempfile.TemporaryDirectory(prefix=".resolve-recovery-", dir=bundle.parent) as temporary:
        staged = Path(temporary) / "bundle"
        staged.mkdir(mode=0o700)
        (staged / "media").mkdir(mode=0o700)
        archive = staged / "database.dump"
        postgres(args, "pg_dump", "--format=custom", f"--file={archive}")
        media = {}
        for ref in sorted(refs):
            origin = args.media / ref
            media[ref] = digest(origin)
            shutil.copyfile(origin, staged / "media" / ref)
        validate_media(staged / "media", media)
        if snapshot(args) != before:
            raise Refused("SOURCE_CHANGED")
        manifest = dict(version=VERSION, capturedAt=captured, sourceDatabase=args.database,
                        migrations=ledger, databaseSha256=content_sha, archiveSha256=digest(archive), media=media)
        (staged / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        staged.rename(bundle)
    print("CAPTURE_VERIFIED")


def restore(args):
    if args.bundle.is_symlink() or not args.bundle.is_dir():
        raise Refused("BUNDLE_UNAVAILABLE")
    manifest_path = args.bundle / "manifest.json"
    if manifest_path.is_symlink() or not manifest_path.is_file():
        raise Refused("MANIFEST_UNAVAILABLE")
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    if (manifest["version"] != VERSION or not DB_NAME.fullmatch(manifest["sourceDatabase"])
            or manifest["sourceDatabase"] == args.database):
        raise Refused("INVALID_BUNDLE_SCOPE")
    captured = timestamp(manifest["capturedAt"])
    if captured > datetime.now(timezone.utc) or captured < timestamp(args.not_before):
        raise Refused("CAPTURE_OUTSIDE_WINDOW")
    ledger = json.loads(args.expected_migrations.read_text(encoding="utf-8"))
    if not ledger or manifest["migrations"] != ledger:
        raise Refused("MIGRATION_LEDGER_MISMATCH")
    media = manifest["media"]
    if not isinstance(media, dict) or not media:
        raise Refused("INVALID_MEDIA_ENTRY")
    validate_media(args.bundle / "media", media)
    archive = args.bundle / "database.dump"
    if digest(archive) != manifest["archiveSha256"]:
        raise Refused("ARCHIVE_DIGEST_MISMATCH")
    if psql(args, EMPTY_SQL) != b"t":
        raise Refused("TARGET_NOT_EMPTY")
    postgres(args, "pg_restore", "--single-transaction", "--no-owner", "--no-privileges", str(archive))
    if snapshot(args) != (ledger, set(media), manifest["databaseSha256"]):
        raise Refused("RESTORED_CONTENT_MISMATCH")
    print("RESTORE_VERIFIED")


def main():
    parser = argparse.ArgumentParser(description="Rehearse recovery on disposable loopback Resolve databases")
    commands = parser.add_subparsers(dest="operation", required=True)
    for operation in ("capture", "restore"):
        command = commands.add_parser(operation)
        command.add_argument("--database", required=True)
        command.add_argument("--port", required=True, type=int)
        command.add_argument("--bundle", required=True, type=Path)
        if operation == "capture":
            command.add_argument("--media", required=True, type=Path)
        else:
            command.add_argument("--expected-migrations", required=True, type=Path)
            command.add_argument("--not-before", required=True)
    args = parser.parse_args()
    os.umask(0o077)
    try:
        if not DB_NAME.fullmatch(args.database) or not 1024 <= args.port <= 65535:
            raise Refused("UNSAFE_DATABASE")
        (capture if args.operation == "capture" else restore)(args)
        return 0
    except Refused as error:
        print(f"RECOVERY_REFUSED {error}", file=sys.stderr)
    except (KeyError, TypeError, ValueError, OSError, subprocess.TimeoutExpired):
        print("RECOVERY_REFUSED INVALID_INPUT_OR_TOOL_FAILURE", file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main())
