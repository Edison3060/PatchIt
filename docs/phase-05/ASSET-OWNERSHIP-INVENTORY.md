# Asset ownership inventory

Baseline Phase 04 `d5fa3d83e`, current JR-084 `cf75ffa0`. GitHub contents for `service/AssetService.java` and `web/AssetController.java` returned HTTP 404. The actual `TenantReadController` exposes a tenant-scoped read with the V1 owner principal. V2 stores active asserted roles. V3 audits ticket state and membership events. The provisional V5 identity service adds asset identity events and keeps its internal write flag disabled by default. The ticket table has no team or assignee field. No team directory or approved reassignment policy was found.

PatchIt owns operational ownership. DEC-2026-11-06-03 must settle production actor grants and the owner must approve how a transfer affects existing tickets. Leave the principal owner and ticket path in place. No new JudgeIt field was found or required. Inventory rollback is a documentation revert.
