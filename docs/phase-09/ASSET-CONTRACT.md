# Asset inventory preview contract

The default-disabled asset preview requires a currently active tenant administrator. Existing single-row API responses retain their shape. Requests use the authenticated session's tenant.

- `GET /api/assets/inventory` returns `patchit-asset-inventory/0` with `assets`, total matched rows and a nullable `nextCursor`. Each asset has stable `assetId`, `displayLabel`, `ownerPrincipalId`, nullable `ownerTeamId` and `status`, and a separate `retired` flag.
- `GET /api/assets/{assetId}/inventory-detail` returns `patchit-asset-detail/0` with the same asset fields, nullable `externalKey`, and bounded lists of `aliases`, `findings` and `history`. Each list has a separate truncation flag. Finding rows contain local ticket ID, original issuer and finding ID, current ticket state, and a recurrence flag backed by the recorded recurrence. Include ticket-backed findings across the lifecycle, with the current state and explicit recurrence recorded separately. Accepted risk remains distinguishable by its state. History records event kind, the UTC instant and the new team when applicable.
- Search uses bounded literal text over tenant asset ID, label, external key and aliases. A team and ticket state each narrow the result with exact matching. Empty results return 200 with total zero. Multiple matches display separate stable IDs. The client uses the selected stable ID for details.
- Responses carry `Cache-Control: no-store`. Foreign and unknown resources and disabled or unauthorized preview access return an empty 404. Malformed parameters return 400. No mutation, evidence locator, actor history, retirement rationale or new external integration is exposed.

The proposed contract requires independent review. See `fixtures/session18/asset-valid.json` and `asset-invalid.json`.
