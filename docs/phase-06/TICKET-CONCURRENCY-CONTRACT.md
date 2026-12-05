# Internal optimistic ticket transitions

`patchit-ticket-transition-command/0` carries a request UUID, expected revision, and one of the current allowed work edges. The caller passes the ticket UUID separately. The server derives tenant and actor. New and migrated tickets start at revision zero. State and assignee updates advance the revision by one. Imported SLA provenance remains immutable. Phase 07 will define how active clock writes participate.

| Outcome | Contract |
|---|---|
| Apply | Exact current revision and allowed edge, confirmed assigned principal. One transaction applies state, advances revision and appends the operation journal. The receipt includes the request UUID and the new revision. |
| Replay | Same request UUID, authenticated owner, ticket, expected revision and edge. Return the original applied revision and edge with replayed true. |
| Conflict | A stale revision/state or mismatched reuse of a request UUID returns a fixed internal 409. No update or additional audit event. |
| Unavailable | A missing ticket, foreign tenant, inactive membership, wrong assignee or retired asset is subject to the current authentication and generic authorization checks. |
| Fault | Failure to record the event rolls back the state and revision together. A retry can then apply. |

Authentication and current assignment are checked before accessing the receipt. The operation key is scoped to the tenant and ticket, and its receipt is actor-bound. The new service entry remains internal under the existing disabled-by-default flag. The legacy transition overload retains its existing result type and uses a server-generated request UUID. No public mutation route or additional writer role is introduced. DEC-03 and independent review remain open.
