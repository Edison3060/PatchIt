# Board input inventory

Reviewed Phase 08 head `c441d591182be3b2620265f608df90389b41018f`. Phase 09 stacks on that unmerged branch and inherits its acceptance gaps.

| Input | Verified state | Owner |
|---|---|---|
| Authenticated board | `frontend/src/App.tsx` renders the session placeholder at `/board`. No ticket list, workflow controls or board data client exists. | PatchIt frontend |
| Tenant ticket reads | `TenantReadController` and `TenantScopedRepository` serve a single scoped ticket and asset. No board list or advertised action contract exists. | PatchIt backend |
| Work transition | `TicketWorkflowService` already checks active membership, exact assignee, tenant, state and revision, and records a request receipt and audit. It defaults to disabled and has no HTTP controller. | PatchIt backend and security |
| Retest, recurrence and risk | Separate Phase 08 owners preserve independent verification, recurrence evidence and expiring risk exceptions. Protected grants and legacy evidence-free retest reconciliation are pending. | PatchIt product and security |
| Source evidence and SLA | The accepted local baseline is provisional offline ingestion. Existing source IDs, deadline and tenant binding must remain under backend ownership. | JudgeIt and PatchIt |
| Phase prerequisite | PR #8 is draft and unmerged. Its head reports zero check runs. Original Phase 08 acceptance remains pending. | Independent reviewers |

The route should use server-authoritative states, revisions and capabilities. An opt-in preview may start assigned work through the existing revisioned service. Keep evidence-free retest, closure, risk and reassignment out of its command surface. DEC-03/04/07, signed source binding and CI remain pending.
