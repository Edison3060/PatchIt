# Ticket detail and audit inventory

Reviewed Phase 08 at `c441d591182be3b2620265f608df90389b41018f` and the Session 17 board checkpoint. The existing ticket GET returns ticket ID, asset ID and state. There is no detail page, audit timeline component, authorized attachment reader or server route for an expanded audit projection.

| Input | Verified source | Owner |
|---|---|---|
| Finding and severity | V4 and V9 preserve the issuer and finding ID and bind managed tickets to the exact source row. The import journal is immutable. Historical unbound tickets have no matched severity or deadline. | JudgeIt producer and PatchIt import reviewer |
| SLA | `ImportedSlaService` uses the exact bound source row and an internal administrator grant. Durable clock authority and stop, pause and restart semantics remain pending. | PatchIt SLA owner |
| Audit and remediation | V3, V10–V12 and `TicketActivityService` provide append-only events, actor-bound transitions and an assigned-operator feed. Notes are plain text. Attachments have a name and size only. | PatchIt workflow and privacy owners |
| Retest | V16/V17 and `RetestService` record request and independent verification separately. Audits can be matched by scoped request or verdict ID and exact ticket revision. Historical Awaiting Retest state alone proves no retest. | PatchIt retest owner |
| Recurrence and risk | V18/V19 retain their own evidence. Risk rationale and operational evidence tokens remain restricted. | PatchIt security and policy owners |

Use an opt-in read-only preview for the active assigned administrator. This overlaps existing administrator provenance authority and assigned activity access. DEC-03, evidence custody, authentic producer tenant binding and an operational attachment service remain pending. See Phase 08 and the mirrored Suite Handoff Contracts and Evidence.
