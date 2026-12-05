# JR-017 through JR-020: provisional PatchIt-owned posture-metrics.json contract

**Status: INTERNAL PROVISIONAL `patchit-posture/0`, not a GaugeIt-approved consumer contract.**

## Ownership
PatchIt is the sole producer and aggregates its own authorized tenant state. GaugeIt consumes an offline file in another application/database. Neither party calls the other's service or shares persistence. JudgeIt remains sole owner of finding severity/CVSS and deadline provenance. Raw finding/log/ticket identifiers must not appear in the outgoing aggregate.

## Local snapshot specification
- `contractVersion: patchit-posture/0`, `sourceApp: PatchIt`, tenantId UUID, snapshotId UUID.
- `windowStart` inclusive UTC, `windowEnd` exclusive UTC, `dataCutoff` UTC bounded to the period. Reproducibility depends on persisted snapshot as-of semantics in later development; local JDK evaluator does not deliver point-in-time SQL consistency.
- `assetPopulation` independently provided tenant-specific denominator; it cannot be reverse-engineered from the observed ticket count, and one vulnerable asset is counted once. Asset denominator lineage is not yet approved.
- Counts include open tickets at cutoff, verified resolutions in window, affected assets, breached SLA, unknown due, active risk exceptions, awaiting independent retest and severity buckets. Exception counts do not subtract source findings or imply closure.
- `meanVerifiedRemediationSeconds` is nullable; when present it is mean elapsed seconds between source start and successful independent retest, among matching verified closes in that window. This is a **provisional MTTR definition** to reconcile with GaugeIt and source governance.
- `completeness` is exactly `PROVISIONAL_UNVERIFIED` to prevent false cross-product completeness claims; no unsupported `COMPLETE` values.
- JSON Schema Draft2020-12: strict additionalProperties, integers nonnegative, UTC timestamp pattern, UUID pattern, severity field set. Input to exporter must have tenant-scoped export permission and unique ticket references; negative/foreign-tenant records fail before publication.

## Tests executed in standalone local staging
`sh scripts/test_session02.sh` exit 0; 48 Java assertions including 40 same-JVM concurrent idempotent registrations, 2 schema-valid fixtures and 5 rejected fixtures. `java -ea -cp .build io.muzoo.ssc.patchit.domain.Session02ContractTest` exit 0, creates synthetic output and checks counts, tenant separation, duplicate rejection, deadline semantics, no identifier leakage. Schemas and fixtures reside in `contracts/`.

Not tested: GaugeIt parser or real source data, SQL aggregation, tenant authentication/session/CSRF, persistence/MTTR compliance, CI, browser, production deployment. No phase merge until signed scope/contract review and mandatory gates. INT-003.

## Temporal evidence in local export adapter (JR-020 resumed review)
The local `TicketMeasure` caller must supply `stateObservedAt` (a trusted state observation/event time) and, for an exception, both `riskAcceptedAt` and `riskAcceptedUntil`. The exporter rejects states observed after `sourceDataCutoff` and does not count an exception before approval or at/after its expiry. These inputs are **not new GaugeIt JSON fields** and do not confer producer/consumer approval.

A future database-backed exporter must reconstruct state as of the exact cutoff using append-only, tenant-scoped ticket events and persist the approval/retest provenance. Current caller-supplied timestamps are not that evidence. Synthetic tests: `sh scripts/test_session02.sh` exit 0, 55 Java assertions, 7 valid/invalid schema fixtures with expected outcomes, generated metrics schema pass. See DEC-08 and INT-003.
