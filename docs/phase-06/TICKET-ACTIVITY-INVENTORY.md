# Ticket work activity inventory

| Source | Current evidence | Owner |
|---|---|---|
| Roadmap JR-111–115 and PatchIt Product Spec §§4.2–4.3 | Work notes, proposed fix and tenant-scoped evidence metadata belong to PatchIt. A fix claim starts the verification loop. | PatchIt product |
| V3, V9 and V10 migrations and AuditService | Existing tenant and ticket foreign keys and append-only event trigger protect audit rows. Ticket events track creation and state changes. There is no work activity store. | PatchIt database |
| TicketWorkflowService and TenantReadController | Assigned operator workflow and authenticated ticket GET exist. No TicketActivity, TicketController, work log or managed attachment store exists in the inspected source. | PatchIt backend |
| Suite handoff and existing V4 import journal | JudgeIt source references are immutable external evidence. The expected producer schema returned 404 on both inspected refs. No upstream data is needed to record a PatchIt work note. | JudgeIt exporter and PatchIt import reviewer |

DEC-03 role review and evidence retention/storage authorization remain open. Use a default-disabled internal activity seam, same-tenant active assigned operator authorization, plain text and local metadata only. File content, sharing and externally routed writes await their own review. Phase 05 remains a draft prerequisite.
