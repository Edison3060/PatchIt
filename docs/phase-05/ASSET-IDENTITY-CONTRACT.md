# Provisional durable asset identity

`patchit-asset-identity/0` is a PatchIt-local candidate projection for enrolled assets. The tenant comes from verified server context. PatchIt generates an opaque UUID and UTC timestamps. A trusted inventory would supply the exact case-sensitive external key, which is unique per tenant and immutable after assignment. The external key is an opaque reference, never an IP, hostname, display label or implicit JudgeIt binding. The persistence layer does not infer whether a supplied token is trustworthy. DEC-03 and source authority govern enrollment before runtime exposure.

Display label and environment are descriptive. Aliases are explicit, lowercase ASCII tokens, unique within a tenant's alias namespace. They never establish JudgeIt matches or grant access. Creation initializes both timestamps. Later asset writes use a nondecreasing server timestamp. The Java model checks timestamp ordering and alias uniqueness, which are not cross-field JSON Schema assertions.

Existing rows retain their tenant, UUID, principal, label and create time. Rows without approved external identity are excluded from this projection and remain readable through the existing endpoint. No automatic backfill, no client-selected tenant, and no public write route. Reviewer approval is pending.
