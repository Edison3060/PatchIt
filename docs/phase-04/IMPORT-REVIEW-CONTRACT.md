# Provisional import preview contract

`patchit-import-preview/0` is a PatchIt-local projection for authorized import review. It adds no fields to JudgeIt's input. Its server caller must establish the tenant, trusted issuer and asset-binding authority independently of imported JSON.

| Outcome | Allowed fields |
|---|---|
| READY_FOR_REVIEW | contractVersion, status, sourceIssuer, exportId, accepted, skipped, conflicts, ticketCandidateCount, findings |
| REJECTED | contractVersion, status, code |

Accepted counts exact matched rows, skipped counts unmatched rows still available for review, and conflicts counts ambiguous rows. The three counts partition all findings. ticketCandidateCount counts distinct finding and durable asset UUID pairs within this batch. These are preview counts. The preview never creates tickets, persists a batch or claims recorded audit evidence.

Each finding contains sourceFindingId, sourceLogIds, status and assetId. assetId is present as a UUID only for MATCHED. It is null for UNMATCHED and AMBIGUOUS. The preview retains immutable provenance through issuer, export ID, finding ID and log IDs. It excludes the source payload, asset reference, raw log evidence and parser exception details.

Rejections carry INVALID_FILE or SOURCE_NOT_AUTHORIZED and no counts or source data. The client maps each code to fixed operator guidance. A malformed response must fail closed. A successful parse does not certify a file signature or authorize an upload. Server route, real audit, grants, producer signature and persisted review require independent acceptance.

The fixture pair demonstrates a valid preview and an invalid response that attempts to attach counts to a rejection. Frontend and backend checks belong to JR-078 through JR-080.
