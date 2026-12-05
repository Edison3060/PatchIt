# Import and authorization inventory

The Phase 10 baseline is commit 0544daf148519ae68bed24e9303012af80ae2990. Phase 11 stacks on draft PatchIt PR #10. Phase 10 acceptance remains an original roadmap prerequisite for accepting Phase 11.

- FoundationSecurity requires a session on asset, ticket and posture routes. ApiSafetyFilter owns the request budget. ActiveMembership checks the current database membership.
- TenantScopedRepository serves asset and ticket records scoped to the server's tenant. TicketPreviewController serves the default-disabled operator preview. PostureExportController serves the separate default-disabled administrator download.
- TaskImportService journals staged evidence in V4 tables from a trusted internal context. TaskParser bounds and validates the provisional JSON. RetestService enforces independent verification over V16 and V17 records and has no registered browser route. The HTTP import and evidence download routes are also absent. Application tests belong under backend/src/test.
- JudgeIt Phase 11 at 04fc2f9509fc25591daebe900e8afc89021a4e46 contains the provisional remediation-tasks-v1 schema and FinalizedRemediationExport. Its judgeit-remediation/1 version, CVSS 4.0 and metadata differ from the PatchIt parser's current wire contracts. Signed binding and production ingestion stay pending under DEC-03. Evidence custody and retention still require a policy decision.
- PatchIt owns the HTTP authorization and repository checks. JudgeIt owns its export contract. The security and CI gates require independent review and check results.
