# Provisional persisted aggregation

`patchit-posture-aggregation/0` is an internal view of the eligible cohort defined by [the population contract](METRIC-POPULATION-CONTRACT.md). No individual records, evidence references, asset names or source identifiers are returned. No persisted snapshot, HTTP endpoint or offline producer is provided in this increment.

| Measure | Provisional rule |
|---|---|
| Open at cutoff | Count every eligible ticket except a ticket whose latest recorded revision before the exclusive cutoff is a verified resolution. A legacy risk state or a resolution without matching independent evidence remains open. A ticket with no revisioned transition is treated as triage. |
| Verified closed in period | One ticket with at least one durable passing verification in [start, end), joined to the actual AWAITING_RETEST to RESOLVED audit transition by tenant, ticket, verification ID and revision. The latest passing verification in the window supplies its sample. A later reopen does not erase closure activity. |
| MTTR | Mean wall-clock seconds from ticket creation to the selected independent verification's recorded time, floored after averaging. No sample yields null. This is independent of SLA pauses and measures ticket handling time starting in PatchIt. |
| Reopened in period | Distinct tickets with a V18 recurrence and matching RESOLVED to IN_PROGRESS audit event in [start, end). One ticket may contribute to both close and reopen activity. |
| SLA breaches observed in period | Distinct tickets with a V15 BREACHED observation recorded in [start, end) with the exact bound source due date. An overdue source date or a PAUSED record alone cannot count. Observation time and original due time can differ. Report missing due dates separately. |
| Risk accepted at cutoff | Count open tickets with a V19 exception for the selected audit revision, approved before month-end and unexpired immediately before month-end. Expiry exactly at month-end covers the left-hand limit; a newer revision invalidates the earlier exception. An exception never removes exposure. |
| Asset exposure and severity | Count unique eligible assets with an open ticket and group open tickets by original source severity. Exposure is the quotient of exposed and eligible assets, rounded half-up to six decimals, or null for an empty denominator. |
| Unverified resolved state | Open tickets with an audit resolution but no matching passing verification by cutoff. |

Each event must belong to the same tenant and canonical ticket. Period activity uses the same end-of-month asset cohort as the exposure calculation. Counts cannot be summed across months as distinct tickets or assets. A later commit can change a historical read until publication pins a snapshot. The business calendar, exposure coverage, late-event reconciliation and producer authority remain provisional under DEC-08 and INT-003.
