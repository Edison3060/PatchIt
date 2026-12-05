# Provisional asset team ownership

`patchit-asset-ownership/0` is an internal candidate projection of a fully assigned asset. It preserves the durable asset and tenant UUIDs. A provisioned team UUID belongs to one tenant. The current owner team, classification (`INTERNAL` or `RESTRICTED`) and status (`ACTIVE` or `INACTIVE`) transfer as one tuple. An unassigned asset has no ownership projection. Team and status are descriptive here and carry no permissions or lifecycle side effects.

Only an active administrator in the internal test seam can write. Use the server tenant, scope the target and destination team to that tenant, lock current state, and write an append-only event with old and new tuples and actor in the same transaction. An identical request creates no event. Keep request diagnostics generic for missing or foreign scope.

The V1 owner principal continues to control existing asset-owner permissions. The candidate team field does not reassign tickets, alter imported provenance, or grant team membership. Existing ticket assignment behavior requires its own signed policy and evidence. No public ownership controller is proposed while DEC-03 is open.
