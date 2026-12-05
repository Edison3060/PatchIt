# CI and dependency inventory

Reviewed Phase 11 at `cb38b859c868c33cc3d3680e45acac42237ce244` on 2026-11-29. The recursive GitHub tree contains no Actions workflow, npm lockfile, Semgrep configuration or Trivy configuration. The draft PR targets unmerged Phase 10. At the baseline commit GitHub returned zero workflow runs, check runs, status contexts and reviews.

The backend POM uses Spring Boot 4.1.2 with Java 21 and Maven Surefire via the Boot parent. Database and browser tests are conditional on disposable fixture settings. Session 21 records PostgreSQL 17.12 and Chromium results, and identifies PostgreSQL 16 recovery as outstanding. The frontend manifest pins direct dependencies and defines lint, build and tests, while the frontend image uses npm install without a lock. Backend, frontend and Compose images use mutable tags. The development Compose database is PostgreSQL 16.

PatchIt owns its CI, credentials, schema and remediation tests. JudgeIt owns the signed findings and tenant-binding contract. GaugeIt owns acceptance of posture exports. Existing synthetic records and locally restored evidence have no release authority. Review the signed cross-app evidence, role and custody policies (DEC-03/04/07/08), Phase 10 acceptance, and mandatory repository checks before merging or releasing Phase 11.

Inventory source includes both Dockerfiles, both Compose manifests, the frontend manifest, backend POM, the original Phase 11 roadmap, the suite handoff contracts and the Session 21 report.
