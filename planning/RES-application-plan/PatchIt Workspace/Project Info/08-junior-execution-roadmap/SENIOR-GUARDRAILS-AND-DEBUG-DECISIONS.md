# PatchIt senior guardrails and debug decisions

## Domain authority

- **JudgeIt** owns source findings, their CVSS vectors and SLA contract; **PatchIt** owns asset identity, local tickets, work history, retest, risk acceptance and metric aggregations. **GaugeIt** imports posture snapshots. No shared databases or direct runtime network calls.
- Tenant + producer namespace + sourceFindingId + stable asset ID must give deterministic idempotency. Ticket ID is separate and never replaces source UUID.
- Engineer marking "fixed" is **not** independent verification. An authorized verifier must decide retest outcome. Risk Accepted is not Resolved and must have expiry and audit.
- Date and MTTR methods are signed choices; server clock owns deadline/breach. Never hide overdue work through UI changes or unsupported exceptions.
- Only approved signed schemas, real producer fixtures, backend HTTP tests, browser tests, migrations and rollback demonstrate readiness.

| Symptom | Inspect first | Required correction/test |
|---|---|---|
| Same import creates two tickets | TaskImportService journal | Check tenant+exportId+finding+asset key and repeat import |
| Two hosts become one asset | AssetMatchService | Require stable asset identity and manual ambiguity resolution |
| Kanban displays Resolved but no verifier | TicketWorkflowService / RetestService | Independent verification state and audit |
| SLA breach disappears on reopen | SlaClockService and SlaEvent | Append-only timeline plus fake-clock boundary tests |
| Expired risk exception still suppresses risk | RiskAcceptanceService | Expiry job, review owner and original finding reference |
| CVSS changed by blue team | ImportedFinding immutable fields | Preserve JudgeIt score; priority/work status may be separate |
| Posture MTTR doubles | PostureAggregationService | Define population, period, reopen and exactly-once aggregation |
| GaugeIt reports identical snapshots twice | PostureExportService snapshot ID | Consumer duplicate/overlap contract test |
| Another tenant's ticket visible | TenantGuard and query filters | HTTP BOLA denial on all CRUD/import/export |
| CI success but runtime data lost | DB/media backups | Isolated restore and migration rehearsal |

## Escalation packet

```text
[BLOCKED JR-___] symptom
Approved decision/schema version, SHA and affected tenant (synthetic):
Input/expected/actual response; failed test and logs:
Owning service and attempted fix:
Impact to evidence, deadline, identity or privacy:
Smallest safe correction and rollback:
Next independent task:
```

Never mark DONE from code generation, screenshots of Kanban, documentation alone or a CI pass without corresponding runtime evidence. Protect private evidence and keep original process logs intact.
