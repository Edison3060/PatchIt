# Ticket board preview contract

`GET /api/tickets/board` returns `patchit-ticket-board/0`, an array of `tickets` and a `truncated` boolean. The server orders rows by ticket ID and caps the preview at 100. Each row contains only ticketId, assetId, state, revision and canStart. State is one of TRIAGE, IN_PROGRESS, AWAITING_RETEST, RESOLVED or RISK_ACCEPTED. Revision is a nonnegative JavaScript safe integer. Late risk overlays remain separate from persisted workflow state.

`POST /api/tickets/{ticketId}/start` accepts `patchit-ticket-start/0`, a request UUID and an expected revision. The path determines the ticket. The authenticated session determines tenant and actor. Use the existing CSRF token. Only the exact active assignee may perform the TRIAGE to IN_PROGRESS transition under the current internal workflow role policy. The server forwards the same request ID to the transactional workflow owner and returns 204 on success. The client reads the board again after success, conflict or uncertain delivery. It retains the last confirmed snapshot until the read completes. If synchronization fails, it marks that snapshot stale and disables commands. An authentication failure clears data.

Disabled, absent and foreign resources return 404, expired authorization returns 401, missing or invalid CSRF returns 403, malformed input returns 400 and conflicts return 409. Independent retest, risk and resolution keep their existing approval and evidence requirements. The preview and internal workflow switches remain disabled by default. No migrations or external handoff changes.

The browser uses a native button for the server-advertised action. The server is authoritative even for requests submitted without the UI. Reviewer and DEC-03 approval remain pending.
