# Provisional finding-to-asset mapping

This internal interface accepts a validated PatchIt source batch and explicit asset bindings supplied by a trusted PatchIt caller. Each binding contains its tenant UUID, JudgeIt issuer, exact opaque source asset reference and durable PatchIt asset UUID. Binding ownership and audit are prerequisites for a live caller. The source JSON supplies the reference to look up. It supplies neither a binding nor the authoritative tenant.

For each source task, look up the exact reference within its tenant and issuer. A single distinct bound asset yields MATCHED with that UUID. Zero or multiple eligible assets yield UNMATCHED or AMBIGUOUS, respectively, with no asset UUID. Repeated identical binding rows have one meaning. Ineligible bindings contribute neither candidates nor conflict detail. All three outcomes retain the original source task, including its immutable finding and log IDs. Results follow input order and never mutate the journal, inventory or tickets.

| Fixture | Expected |
|---|---|
| Explicit same-tenant and same-issuer binding for the first task of the Session 07 synthetic file | MATCHED with the durable UUID. The other task stays UNMATCHED and preserves its finding ID. |
| Shared IP or hostname without an explicit trusted binding | UNMATCHED. |
| Two distinct eligible UUIDs for one exact reference | AMBIGUOUS and null UUID. |
| Binding exists only in another tenant or issuer | UNMATCHED and null UUID. |

The producer contract, binding authority, persistence and operator visibility remain subject to review. This contract adds no input JSON fields and does not grant roles.
