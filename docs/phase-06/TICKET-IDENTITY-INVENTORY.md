# Ticket identity inventory

The Phase 05 baseline is `ca8280baac1b8f609fc16b7b2d96f2dd03c654bf`. Start Phase 06 from that commit while Phase 05 PR #5 remains draft.

| Owner | Verified baseline | Gap |
|---|---|---|
| PatchIt ticket persistence | V1 has a tenant-local ticket UUID, asset and batch foreign keys, and a unique tenant/asset/issuer/finding key. | V1 allows a row without an exact journal mapping. Its update guard omits the local UUID and creation timestamp. |
| PatchIt import and asset binding | V4 preserves issuer, finding UUID, ordered evidence, exact asset reference, record digest and due date. V7 associates a reviewed asset with one journal record. V8 serializes asset retirement with new links. | Journal import and association produce no tickets. A trusted, transactional binding-to-ticket owner is absent. |
| PatchIt domain and HTTP | `RemediationCore` is an isolated in-memory prototype. The tenant-scoped ticket GET returns ticket ID, asset ID and state. | No `domain/Ticket.java`, managed creation service, or creation endpoint exists at the baseline. |
| JudgeIt producer and PatchIt policy | Core finding-by-approved-asset cardinality was approved in DEC-02. | The producer schema path returned 404 on JudgeIt main and Phase 04. Signed producer binding, DEC-03 permissions and DEC-04 revision or recurrence rules remain open. |

The internal service can consume the reviewed local V7 link while producer authority remains pending. It should keep one ticket for each issuer-qualified finding and approved asset, preserve the original revision, and surface a conflict when a different revision or an unverifiable legacy row occupies the key.
