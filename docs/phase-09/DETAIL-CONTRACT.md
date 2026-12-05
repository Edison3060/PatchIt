# Ticket detail preview contract

`GET /api/tickets/{ticketId}/detail` returns `patchit-ticket-detail/0` for the active assigned administrator under the default-disabled ticket preview switch. The board advertises this capability as `canViewDetails`. The authenticated actor supplies tenant and viewer context. Unavailable, foreign and unassigned tickets return the same 404. A revoked or changed membership returns 401. Responses are no-store.

The response contains `ticket`, `events` and a nullable `nextBefore`. Ticket fields are ticketId, assetId, assetLabel, state, revision, sourceIssuer, sourceFindingId, sourceExportId, severity and sourceDueAt. Finding and export IDs come from the immutable ticket and batch. Exact bound source severity and due time can be null. The shown deadline is the imported SLA deadline. Authoritative clock policy remains a separate gate.

Events carry eventId, occurredAt, kind, fromState, toState, noteText, attachmentName, attachmentSizeBytes and verificationOutcome. Notes, attachment metadata, requests and independent results are projected through exact scoped audit associations. Render notes as plain text. An attachment name and size provide a description only, and missing backing content is displayed as unavailable. No risk reason, raw source payload, author account or evidence locator is exposed. The newest 100 events are served first, with stable ordering by occurrence time and event ID. An older page uses `?before={nextBefore}`, with the anchor bound to the same tenant and ticket. No migration or writes are required.

Reviewer, authorization and evidence custody approvals remain pending.
