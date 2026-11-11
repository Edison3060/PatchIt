# JR-062: provisional JudgeIt remediation JSON contract

The sole currently verified handoff is PatchIt's own `patchit-provisional/0` prototype. This **new** `patchit-judgeit/0` draft is NOT signed or producer-approved; `contracts/remediation-tasks.schema.json` and synthetic fixtures are replaceable.

Root: `schemaVersion=patchit-judgeit/0`, `sourceApp=JudgeIt`, producerNamespace configured separately by trusted importer, tenantId and exportId UUID, tasks 1..1000. Task fields: immutable sourceFindingId UUID; sourceLogIds UUID list unique max100; opaque assetRef string; full ordered CVSS:3.1 base vector (other versions fail closed); producer-supplied cvssScore (0–10) and severity; dueAt either null (unknown) or YYYY-MM-DDTHH:mm:ssZ UTC. Reject extras, malformed values and duplicates. Preserve raw original JSON after validation for future reconciliation. File tenant ID never authorizes a write.

Client cannot directly call an import endpoint; until DEC-03 signed, only a future trusted server-only import path is considered. Data is journaled as pending asset review, not resolved to an ambiguous hostname/IP or converted into remediation tickets. Tenant, issuer, exportId and finding identity retained. Re-export with changed bytes for same key conflicts; identical repeat is idempotent.

Expected/observed: Python jsonschema Draft2020-12 with FormatChecker: local synthetic valid ACCEPT, invalid vector/version/UTC offset/oversize/duplicate log REJECT. An initial extra UUID group failed validation and was corrected before checkpoint. Reviewer approval, real signed JudgeIt fixture, Spring/DB/HTTP evidence absent; keep JR-062 IN REVIEW. Rollback: revert Phase04 contract commit, do not rewrite applied migrations.
