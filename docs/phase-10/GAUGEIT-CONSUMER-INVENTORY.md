# GaugeIt consumer inventory

GaugeIt Phase 10 [draft PR #9](https://github.com/Edison3060/GaugeIt/pull/9), head `9d59029f1b69e69f8afcb7751e76e3a21a76641e`, still uses `PatchItMetricsParser` for GaugeIt-owned synthetic versions. It requires the source namespace `PatchIt-mock`, synthetic marker, and a separately supplied expected tenant alias. The parser's exact root keys differ from `patchit-posture-export/0`. It cannot read the producer-owned envelope as a genuine snapshot.

GaugeIt's `SnapshotImportService` locks the local tenant, distinguishes same-ID equal raw digest from conflicting raw bytes, and validates new periods before insertion. Its `PeriodValidator` rejects incomplete cutoff, overlapping windows and cutoff inversion. The PatchIt draft reports exactly one completed UTC month and uses a canonical content ID. Probe the current rejection and keep the synthetic source as a positive control.

Suite Handoff Contracts and the PatchIt Product Spec expect aggregate-only offline files under the producer-owned schema. PatchIt owns the draft schema and fixtures. GaugeIt owns the actual importer, durable duplicate and overlap policy, and reader authority. Joint gates are a signed genuine export, tenant crosswalk, disclosure and source coverage rules, independent review and an approved methodology for comparisons. INT-003 and DEC-08 remain open.
