# Persistence and recovery inventory

The Phase 10 baseline uses PostgreSQL storage in Docker Compose. Flyway is configured to validate before migrating, refuse baseline-on-migrate and keep clean disabled. Migrations V1–V19 own tenant identity, assets, imported source IDs and raw JSON, tickets, SLA history, retest and verification, and append-only audit. Existing database tests cover migration and domain behavior. The baseline has no documented paired database and evidence restore rehearsal.

Retest and verification rows carry opaque evidence references. Ticket work activity also models attachment references. The repository provides no approved media repository, byte custody or retention policy. This exercise will pair synthetic media bytes with local test references. It will include database contents and verify the reference-to-byte association in a disposable restore. It will not recreate JudgeIt or GaugeIt stores.

Database and evidence operations belong to the PatchIt operations owner. JudgeIt owns its own producer retention. The PatchIt owner still needs to approve real media authority, data retention and recovery thresholds. Historical V2 validation requires the deployed migration history. The synthetic fixture starts from a fresh schema and preserves the existing checksums.
