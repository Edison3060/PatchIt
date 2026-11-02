# PatchIt — task status and proof

Every task is **NOT STARTED**; product approval, implemented source, executed tests, deployment and live verification are distinct. Statuses: NOT STARTED, IN PROGRESS, IN REVIEW, BLOCKED, DONE.

| Phase | JR range | Status | Code/schema SHA | HTTP/negative proof | Client/CI/deploy | Approval |
|---|---|---|---|---|---|---|
| 01 Requirements, asset semantics and contracts | JR-001–JR-020 | NOT STARTED | — | — | — | — |
| 02 Build foundation and database | JR-021–JR-040 | NOT STARTED | — | — | — | — |
| 03 Authentication, tenant boundaries and role control | JR-041–JR-060 | NOT STARTED | — | — | — | — |
| 04 JudgeIt producer import and idempotency | JR-061–JR-080 | NOT STARTED | — | — | — | — |
| 05 Durable assets, ownership and provenance | JR-081–JR-100 | NOT STARTED | — | — | — | — |
| 06 Remediation ticket workflow | JR-101–JR-120 | NOT STARTED | — | — | — | — |
| 07 SLA clocks and escalation engine | JR-121–JR-140 | NOT STARTED | — | — | — | — |
| 08 Retest, resolution and risk acceptance | JR-141–JR-160 | NOT STARTED | — | — | — | — |
| 09 Boards, asset views and operator UX | JR-161–JR-180 | NOT STARTED | — | — | — | — |
| 10 Posture aggregation and GaugeIt export | JR-181–JR-200 | NOT STARTED | — | — | — | — |
| 11 Application hardening and operations | JR-201–JR-220 | NOT STARTED | — | — | — | — |
| 12 Integration tests and private release | JR-221–JR-240 | NOT STARTED | — | — | — | — |

```text
Task: JR-___ / owner / date:
Approved decision and upstream schema version:
Paths changed / source SHA / migration:
Exact fixture and expected API/domain response:
Observed positive test with command/result:
Observed invalid, cross-tenant, duplicate or race test:
Backend/React/test and scanner CI logs:
Production/deploy health (if relevant):
Blocker, safe correction, rollback:
Reviewer sign-off and next JR:
```

**Handoff:** Preserve last accepted JR, incomplete producer/consumer contract, explicit SLA methodology and retest rules, unmerged PR, test evidence and next action. Never store real client evidence, secrets or infrastructure fingerprints in Markdown.
