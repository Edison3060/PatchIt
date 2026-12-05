# Asset lifecycle and reidentity inventory

On Phase 05 at `ed7df20178e45f106ab0b8d650eb535c686033c4`, the proposed AssetMergeService does not exist. V1 fixes each ticket to its original asset and source reference. V5 provides immutable durable identity and explicit aliases. V6 ownership status is an operational assignment property. V7 links an approved asset to immutable evidence. A row can retain its entire history under a separate retirement marker.

PatchIt owns lifecycle. DEC-02 covers durable identity and explicit mappings. DEC-03 leaves role grants pending. DEC-04 leaves approved replacement, merge, recurrence and conflict semantics pending. There is no authoritative persisted SLA lifecycle or permitted destination verification, so a merge cannot prove it would preserve all obligations. JudgeIt remains authoritative for its IDs and due dates. The synthetic staged due date is informational here.

Recommend internal, default-disabled retirement that preserves the source row, historical links, aliases and every ticket. Keep merge and replacement behind future approved identity, SLA and permission contracts. The rollback for this inventory is a documentation revert.
