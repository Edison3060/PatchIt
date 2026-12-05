# Fix submission and retest request

`patchit-retest-request/0` is a provisional PatchIt-local command for the assigned engineer. The authentication layer supplies the tenant and actor. The caller supplies a request UUID, expected ticket revision, selected verifier UUID and opaque evidence reference. The verifier must be a different, active principal with the VERIFIER role in the same tenant. This selection rule applies to the isolated prototype pending DEC-03.

The ticket must be active and in IN_PROGRESS. The same transaction stores the original request, changes the ticket to AWAITING_RETEST, increments the revision and appends a state transition audit. The receipt returns ticket, request, submitter, verifier, evidence reference and the server submission timestamp, transition revision and replay flag. Exact repeats by the current assignee replay the receipt. Changed input at the same request ID, stale revisions and another request from the same revision conflict. The fix reference is an opaque local token in the form `ev_<1–64 ASCII letters, digits, underscores or hyphens>`. Evidence custody and authenticity are separate checks.

The versioned JSON shape is a fixture contract for internal commands. The service has no HTTP binding. JudgeIt finding IDs and existing imports are read through the original ticket and are preserved.
