# Observability and accessibility inventory

The baseline has Spring Boot Actuator with only health exposed and no details. ApiSafetyFilter applies request budgets before Spring Security. Core services log some fixed denial codes at DEBUG. The ticket routes have no common bounded decision trace, dedicated counters, or alert threshold. Query strings, evidence, IDs and auth tokens are sensitive.

The React preview uses native buttons, focus restoration, live status and alert roles. Existing Session 17/18 browser tests exercise interaction, reflow, detail privacy and denial. Ticket detail has an audit label for recorded risk exceptions. The risk acceptance command is available within the trusted backend under DEC-03 and DEC-07; there is no approved browser mutation route. The approved source of evidence and policy for any additional controls remain owner decisions. A read-only risk acceptance section can use native disclosure semantics.

The [JudgeIt provisional producer schema](https://github.com/Edison3060/JudgeIt/blob/04fc2f9509fc25591daebe900e8afc89021a4e46/contracts/remediation-tasks-v1.schema.json) carries source finding IDs, asset references, and remediation guidance. None are appropriate for telemetry labels or log fields. PatchIt owns the operational signal and remains independent from producer/export functionality.

Missing at inspection were a dedicated operational telemetry component, a bounded metrics and log contract, and manual screen reader and alert routing evidence. Sources include the Phase 11 tree, application.yaml, ApiSafetyFilter, TicketPreviewController, TicketDetail, TicketTimeline and existing browser scripts.
