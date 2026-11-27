# Search, filters and accessibility inputs

| Input | Verified state | Owner |
|---|---|---|
| Ticket board | `TicketPreviewRepository.board` selects the first 100 ticket UUIDs in one tenant. The v0 contract reports truncation. There is no search, stable cursor or matched count. | PatchIt backend |
| Ticket interaction | `TicketBoard` uses native Start work and Details buttons. Server action eligibility and audit ownership remain in TicketWorkflowService. | PatchIt workflow |
| Asset inventory | Session 18 introduced literal asset matching and exact team/state predicates. Search results already select assets by UUID. | PatchIt inventory |
| UI controls | Asset filters are inline in Assets. There is no shared Filters component. Existing CSS adapts the identity layout at 480px and shows a keyboard focus outline. | PatchIt frontend |
| Browser evidence | Session 17 has four Chromium scenarios for keyboard workflow, retry, detail and inert evidence. There are no prior narrow-viewport filter or stale-page browser fixtures. | PatchIt tests and independent reviewer |

DEC-03 still governs broader operator roles. The filtered ticket preview can be offered to an active tenant administrator while the existing board retains its grant. Use explicit labels, native controls, status and error announcements, and a visible focus indication. Evaluate 320 CSS pixels against [WCAG 2.2 Reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow), keyboard exit against [No Keyboard Trap](https://www.w3.org/WAI/WCAG22/Understanding/no-keyboard-trap.html), and feedback against [Status Messages](https://www.w3.org/WAI/WCAG22/Understanding/status-messages.html). Sources checked November 27, 2026.
