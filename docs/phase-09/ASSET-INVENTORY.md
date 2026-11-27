# Asset inventory inputs

The Phase 09 base for Session 18 is `dba46e66541af5414c21f489a5778d83fa2bcb8f`. The source and stacked PR file lists contain no Assets or AssetDetail component. `TenantReadController` and `TenantScopedRepository` expose a single-asset V1 projection scoped to active membership and tenant.

| Data | Source | Owner |
|---|---|---|
| Stable UUID, label, owner principal | V1/V5 assets and AssetIdentityService | PatchIt identity |
| External key, normalized tenant-unique aliases, changes | V5 aliases and immutable identity events | PatchIt identity |
| Current team, classification and status | V6 and AssetService | PatchIt ownership |
| Reviewed source findings and ticket states | V7, V9 and V18, with exact issuer/finding identity | PatchIt remediation and JudgeIt producer |
| Retirement | V8 immutable record separate from ownership status | PatchIt lifecycle |

Search can list multiple matches. Navigation uses the selected local UUID and a server tenant check. An exact alias may exist in more than one tenant. Keep internal evidence references and retirement rationale out of the previews. DEC-03/04, signed JudgeIt tenant binding and Phase 08 acceptance remain open. PR #9 is draft, with its base on Phase 08.
