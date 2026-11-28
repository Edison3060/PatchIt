# Provisional metric population

`patchit-posture-population/0` is an internal projection. PatchIt derives the tenant from a verified active administrator, with no HTTP route or export. The requested period is a single UTC calendar month, represented by [start, end). Partial or overlapping windows are rejected. A repeated month is another read of the same cohort. Snapshot identity and deduplication belong to JR-191–JR-200.

The exclusive cutoff is the UTC month end. The month must have ended when the database transaction opened. `observedAt` is PostgreSQL's transaction time for the read, distinct from the event cutoff. `freshness` is always `SOURCE_UNVERIFIED`. A later read can include newly committed events with earlier effective timestamps. A transaction-consistent read is insufficient for an immutable published snapshot or a producer freshness attestation.

The denominator includes enrolled assets created before cutoff and not retired before cutoff. Legacy unenrolled and already retired assets are separate exclusions. The ticket cohort includes tickets created before cutoff on those eligible assets with an exact reviewed source journal binding. The import record and reviewed link must predate cutoff too. Legacy or otherwise unbound tickets on eligible assets and tickets on excluded assets are separate exclusions. Source records with no ticket are outside the ticket denominator. All sources are scoped to the same tenant.

Zero assets is `EMPTY_POPULATION`. Counts can be zero, but exposure ratios and MTTR have no numeric value without their applicable denominators. This is a locally defined population and makes no coverage, risk-improvement or compliance claim.

Use Draft 2020-12 validation for structural constraints and the server domain model for exact month arithmetic, bounds between counts, and cutoff/freshness ordering. The previous `patchit-posture/0` offline format is independent.
