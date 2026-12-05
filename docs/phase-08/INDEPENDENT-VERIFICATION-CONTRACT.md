# Independent verification

`patchit-independent-verification/0` is an internal command to record a selected verifier's judgment on one durable retest request. The authentication layer supplies the tenant and actor. The caller supplies the request UUID, verification UUID, expected ticket revision, method, observed time, outcome, opaque evidence token and policy version. The selected verifier needs active VERIFIER membership in the ticket tenant. The requester and currently assigned engineer must not be the verifier.

The provisional methodology accepts MANUAL_REVIEW and RETEST_REPORT for a human verdict. The caller supplies the observation time at microsecond precision or coarser. It must fall between submission and the database's current time. The database also records the receipt time. The result captures PASSED or FAILED, an evidence token separate from the claimed fix token and the provisional policy identifier `patchit-retest-policy/0`. Evidence is represented by a local opaque reference and remains subject to custody review.

Only the outstanding request and exact ticket revision can produce a result. One immutable result, one state audit and one revision update share a transaction. PASSED resolves. FAILED returns the ticket to IN_PROGRESS. An exact repeat by the active selected verifier returns the original receipt. A second result, conflicting repeat or stale revision is declined.

The command has no HTTP binding. This contract requires DEC-03 and independent review before application registration. Existing tickets and imports carry their original provenance. Legacy tickets in AWAITING_RETEST without a request require a reviewed reconciliation path.
