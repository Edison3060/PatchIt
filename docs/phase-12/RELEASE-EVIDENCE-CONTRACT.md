# Private release evidence record

The offline `patchit-private-release-evidence/0` record identifies the assessed scope, source baseline, optional exact candidate revision, last assessed and accepted Phase 12 JRs, next unresolved JR, provisional interface versions and rollback references. Its twelve named gates cover independent release obligations. A passed gate requires an evidence SHA-256. A pending or failed gate may omit a digest by recording null. Use an opaque protected evidence digest and keep the evidence body, tenant identifiers, database locations and credentials outside this record.

The record validator checks the closed schema and reports the assessed JR, acceptance pointer and outstanding gate names. It returns a blocked result while any gate remains open, a candidate revision is missing, or an unresolved JR remains. A structurally complete record is ready for owner review. Reviewers verify the referenced evidence and provenance independently. The validator runs offline and has no release or deployment operation.

Use [the schema](../../contracts/patchit-private-release-evidence-0.schema.json). Rehearsal and source reverts remain scoped as described in the [recovery procedure](../operations/RECOVERY-REHEARSAL.md).
