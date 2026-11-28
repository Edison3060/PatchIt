import hashlib
import json
from datetime import datetime
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker


SCHEMA = Path(__file__).resolve().parents[1] / "contracts" / "posture-export.schema.json"
VALIDATOR = Draft202012Validator(json.loads(SCHEMA.read_bytes()), format_checker=FormatChecker())
MAX_BYTES = 8192


def unique_fields(pairs):
    fields = dict(pairs)
    if len(fields) != len(pairs):
        raise ValueError("INVALID_JSON")
    return fields


def reject_number(_literal):
    raise ValueError("INVALID_JSON")


def content_id(snapshot):
    body = {key: value for key, value in snapshot.items() if key != "snapshotId"}
    canonical = json.dumps(body, sort_keys=True, separators=(",", ":")).encode("utf-8")
    return "sha256-" + hashlib.sha256(canonical).hexdigest()


def read_snapshot(raw, expected_tenant):
    if not 0 < len(raw) <= MAX_BYTES:
        raise ValueError("INVALID_SIZE")
    try:
        snapshot = json.loads(raw.decode("utf-8"), object_pairs_hook=unique_fields,
                              parse_float=reject_number, parse_constant=reject_number)
    except (UnicodeDecodeError, ValueError, RecursionError):
        raise ValueError("INVALID_JSON") from None
    if not VALIDATOR.is_valid(snapshot):
        raise ValueError("INVALID_SCHEMA")
    if snapshot["tenantId"] != expected_tenant:
        raise ValueError("TENANT_MISMATCH")
    period = snapshot["period"]
    start = datetime.fromisoformat(period["startUtc"])
    end = datetime.fromisoformat(period["endExclusiveUtc"])
    month_delta = (end.year - start.year) * 12 + end.month - start.month
    if start.day != 1 or end.day != 1 or month_delta != 1:
        raise ValueError("INVALID_WINDOW")
    if snapshot["sourceCutoffUtc"] != period["endExclusiveUtc"]:
        raise ValueError("INVALID_CUTOFF")
    validate_counts(snapshot["denominator"], snapshot["summary"])
    if snapshot["snapshotId"] != content_id(snapshot):
        raise ValueError("INVALID_CONTENT_ID")
    return snapshot


def validate_counts(denominator, summary):
    tickets = denominator["eligibleTickets"]
    assets = denominator["eligibleAssets"]
    open_tickets = summary["openTicketsAtCutoff"]
    ticket_counts = ("openTicketsAtCutoff", "verifiedClosedInPeriod", "reopenedInPeriod",
                     "observedSlaBreachesInPeriod", "unknownDueAtCutoff")
    if (assets == 0 and tickets != 0
            or any(summary[key] > tickets for key in ticket_counts)
            or summary["exposedAssetsAtCutoff"] > min(assets, open_tickets)
            or summary["riskAcceptedAtCutoff"] > open_tickets
            or summary["unverifiedResolvedAtCutoff"] > open_tickets
            or sum(summary["openBySeverity"].values()) != open_tickets
            or (summary["verifiedClosedInPeriod"] == 0)
            != (summary["meanVerifiedRemediationSeconds"] is None)):
        raise ValueError("INVALID_COUNTS")


class PreviewLedger:
    def __init__(self, expected_tenant):
        self.expected_tenant = expected_tenant
        self._periods = {}

    @property
    def snapshot_count(self):
        return len(self._periods)

    def accept(self, raw):
        snapshot = read_snapshot(raw, self.expected_tenant)
        identity = snapshot["snapshotId"]
        if identity in self._periods:
            return "DUPLICATE"
        period = snapshot["period"]
        start, end = period["startUtc"], period["endExclusiveUtc"]
        if any(start < previous_end and previous_start < end
               for previous_start, previous_end in self._periods.values()):
            raise ValueError("OVERLAPPING_WINDOW")
        self._periods[identity] = (start, end)
        return "IMPORTED"
