# Ticket workflow and assignment inventory

JR-103 added an internal creation receipt and a persisted tenant-local assignee snapshot. V1 already recognizes TRIAGE, IN_PROGRESS, AWAITING_RETEST, RESOLVED and RISK_ACCEPTED. A check constraint limits the set of names. It does not express legal transitions or permit verification.

The older `TenantScopedRepository.startTicketInternal` and `AuditService.startTicketInternal` handle TRIAGE to IN_PROGRESS as an internal prototype. They authorize an administrator or the asset owner and append a generic audit event. They lack managed-ticket assignment, a path to AWAITING_RETEST, and from/to audit fields. No controller routes to the legacy service. The asset owner team added in Phase 05 is an operational grouping with no ticket role grant.

The product specification calls for explicit server rules. A provisional internal workflow can permit only the currently active assigned principal to start work and submit a fix claim for independent retest. RESOLVED and RISK_ACCEPTED require their separate policy and evidence paths. DEC-03, DEC-04, legacy assignment reconciliation, signed JudgeIt authority and Phase 05 acceptance remain open. The JudgeIt schema lookup returned 404. Ticket state and operator permissions remain PatchIt-owned.
