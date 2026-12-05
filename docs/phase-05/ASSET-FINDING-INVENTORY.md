# Asset-to-finding association inventory

Baseline [8b4833cf](https://github.com/Edison3060/PatchIt/commit/8b4833cfe4cfcf27a2f7e85e181cd82a09dc8917).

- V1 stores immutable namespaced JudgeIt finding and batch identity on each ticket. V4 stores an append-only source record per finding and opaque source reference, including the original log IDs and record digest.
- `TaskImportService` stages source rows. `AssetMatchService` evaluates explicit tenant/issuer/ref bindings in memory. `AssetFindingLink.java` and the proposed association repository are absent. An opaque producer reference alone grants no mapping authority.
- PatchIt owns approved asset associations. JudgeIt owns evidence IDs, export IDs and revisions. DEC-02 approves tenant-scoped durable asset identity and one ticket per namespaced finding and approved asset. DEC-03 and DEC-04 leave production mapping authority and revised-export adjudication open. Phase 04 acceptance and signed producer evidence remain pending.
- Add a local association to an exact immutable journal row after explicit approval. Keep association writes independent from ticket creation. Retain both the supplied record SHA and verified batch scope in the local reference. Documentation rollback is a revert.
