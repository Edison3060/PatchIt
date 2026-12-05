# Internal assignee workflow

| Expected state | Target state | Required actor |
|---|---|---|
| TRIAGE | IN_PROGRESS | The active assigned principal with the ADMINISTRATOR or ASSET_OWNER role |
| IN_PROGRESS | AWAITING_RETEST | The active assigned principal with the ADMINISTRATOR or ASSET_OWNER role |

The caller supplies the local ticket UUID and the requested edge. The server derives tenant, actor and assignment from checked membership and persisted data. The initial assignee comes from the asset owner at creation. Team membership and administrator role alone grant no access to a managed ticket write. Unassigned historical rows remain outside this managed path. Retired assets cannot receive managed state changes.

`patchit-ticket-transition/0` is the internal success receipt and contains ticketId, fromState and toState. Each successful edge and its audit record commit together. The audit retains the tenant, local actor, ticket UUID, event timestamp and both states. An illegal edge returns TRANSITION_NOT_ALLOWED. An authorized but stale change returns TRANSITION_CONFLICT. An absent or unauthorized ticket uses a generic unavailable response. Operational denial logging uses fixed reason codes without actor, asset or ticket identifiers.

AWAITING_RETEST records the assignee's fix claim. Independent verification and risk acceptance have separate later phases. There is no HTTP mutation route, new role grant, or browser write in this increment. This prototype defaults to disabled and awaits DEC-03 review.
