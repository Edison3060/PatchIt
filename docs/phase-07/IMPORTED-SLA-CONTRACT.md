# Imported SLA provenance

JR-121 inventoried the immutable V4 journal, exact V7/V9 ticket binding and the missing producer contract. The PatchIt-owned provisional `patchit-judgeit/1` envelope extends the existing offline `patchit-judgeit/0` format with two required per-task fields. `policyVersion` is an opaque 1–80 character upstream identifier. `sourceEventAt` and a present `dueAt` are strict whole-second UTC timestamps. A null deadline remains unknown. PatchIt records `importedAt` from the server-owned import timestamp. Source and receipt times express distinct events and may differ.

The ticket read model resolves the existing exact reviewed journal linkage by tenant, asset reference, batch, issuer and finding. It returns the preserved source deadline, policy, source event, local receipt time and source identity. Historical v0 rows keep their existing due date and receipt time and have null policy and source event values. Historical tickets without a reviewed binding have no provenance result. An exact import replay must retain receipt time. Changed bytes under the same export identity conflict. Public mutation and override authority remain pending.

JudgeIt owns production SLA data and the signed producer contract. PatchIt owns typed projection and validation. The synthetic v1 contract requires review before any interoperability claim or routing.
