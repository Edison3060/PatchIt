# PatchIt planned source ownership map

**These are proposed file names, not implemented classes.** Project paths relative to `PatchIt Workspace/PatchIt`; current tree has only Caddyfile, README and Compose templates. Approve structure in Phase 01–02 before writing source. Expand `...` to `backend/src/main/java/io/muzoo/ssc/patchit`.

| Proposed path | Single domain owner | Phase |
|---|---|---|
| `backend/pom.xml` and `.../PatchItApplication.java` | Build/bootstrap and health | 02 |
| `backend/src/main/resources/db/migration` | Flyway and constraints | 02 |
| `.../security/TenantGuard.java`, `.../web/AuthController.java` | Auth, CSRF, tenant/membership | 03 |
| `.../ingest/TaskParser.java`, `.../service/TaskImportService.java` | Strict JudgeIt JSON parse and atomic idempotency | 04 |
| `.../service/AssetMatchService.java` | Imported reference to stable local asset | 04–05 |
| `.../domain/Asset.java`, `.../service/AssetService.java` | Durable asset identity, owner, alias, lifecycle | 05 |
| `.../domain/Ticket.java`, `.../service/TicketWorkflowService.java` | Ticket ID, status, assignment, concurrent transitions | 06 |
| `.../domain/SlaRecord.java`, `.../service/SlaClockService.java` | SLA event clock, pause/breach | 07 |
| `.../service/SlaEscalationService.java` | Idempotent escalation/outbox | 07 |
| `.../service/RetestService.java`, `.../domain/Verification.java` | Independent verification, failed retest | 08 |
| `.../service/RiskAcceptanceService.java` | Reasoned exception, authority and expiry | 08 |
| `frontend/src/pages/TicketBoard.tsx`, `TicketDetail.tsx`, `Assets.tsx` | Accessible operational UX, no authority | 09 |
| `.../service/PostureAggregationService.java` | Canonical metric windows and denominators | 10 |
| `.../service/PostureExportService.java` | PatchIt-owned posture-metrics.json producer | 10 |
| `contracts/remediation-tasks.schema.json` | **JudgeIt-owned upstream artifact** copied/validated for consumer | 04 |
| `contracts/posture-metrics.schema.json` | **PatchIt-owned downstream contract** | 10 |

**Mutation pipelines:** JSON import → validator → import journal → asset mapping → ticket creation → audit; ticket command → tenant/CSRF/version validator → TicketWorkflowService → immutable SLA/retest events → response; export request → PostureAggregationService → versioned JSON with window and denominator. Never update these domains from UI-local state or other apps' databases.
