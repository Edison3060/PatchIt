# Aggregation ledger inventory

The proposed PostureAggregationService did not exist in Phase 09. The Phase 01 PostureMetricsAdapter reads caller-supplied synthetic states and lacks persisted reopen, pause and revision evidence. JR-183 introduced a verified, read-only monthly population query on V1–V19.

- V1 and V9 keep the original JudgeIt finding ID and exact asset/import binding. V4 enforces source export uniqueness and immutable severity. Posture counts the canonical ticket key once, regardless of later staged imports.
- V12 supplies request and revision receipts. RetestService ties terminal transitions to V16 requests and V17 independent verdicts. TicketWorkflowService ties reopened state to V18 recurrence evidence. Ticket revision ranks events deterministically.
- V15 distinguishes recorded breach evidence from the original deadline and recorded pause intervals. The calculated-clock and escalation policies are provisional.
- V19 exceptions are independently approved, tied to a ticket revision, and time-limited. They overlay exposure without closing a ticket or altering an SLA.
- PatchIt owns the local ledger. PatchIt and GaugeIt owners must approve metric definitions and comparability. JudgeIt and PatchIt owners still must attest signed source binding. Required CI and Phase 09 acceptance remain pending.

Use the same monthly cohort for severity, exposure and activity counts. A packet with no independent verification or no durable breach observation cannot substitute deadline arithmetic or an operator's claimed fix.
