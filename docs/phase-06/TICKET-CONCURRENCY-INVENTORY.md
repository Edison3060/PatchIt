# Ticket revision and operation journal inventory

| Write or dependency | Current ownership and evidence |
|---|---|
| Assigned state transition | TicketWorkflowService owns two work edges, an asset retirement lock and a guarded ticket state update. V10 audit carries actor and states. Stale state is detected, but there is no revision precondition or request receipt. |
| Historical start path | AuditService and TenantScopedRepository start only unassigned historical tickets. This path writes in a transaction and has no public mapping. Its state changes must still advance the stored ticket revision. |
| Assignment | V9 initializes the assignee from exact reviewed creation. The composite membership key protects tenant scope. There is no authorized reassignment path. |
| SLA | V4 stores immutable imported provenance. There is no mutable ticket SLA clock column or write in this phase. Phase 07 owns active clock semantics and must join the revision contract where it changes a ticket. |
| Operations and evidence | V3 audit records are append-only. No request UUID or receipt exists. The public ticket endpoint is GET. DEC-03 and mandatory review govern write and conflict-response exposure. |

The already-staged JudgeIt fixture supplies source data for local tests. The expected producer schema query returned HTTP 404 on both requested refs. No external contract change is required for local ticket revisions.
