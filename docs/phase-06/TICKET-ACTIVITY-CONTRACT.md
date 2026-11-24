# Internal ticket work activity contract

The default-disabled service accepts the local ticket UUID and a `patchit-ticket-activity/0` command. It obtains the tenant and actor from current membership and the ticket's assigned principal. The existing Administrator or Asset Owner work roles may operate only on their assigned tickets. Active related assets are required for append. An unavailable ticket has the same response across absence, mismatched assignment and foreign tenancy.

| Kind | Command body | Limits |
|---|---|---|
| WORK_NOTE | Plain text | 1–2000 characters. Angle brackets and ASCII controls other than tab and line feed are rejected. |
| PROPOSED_FIX | Plain text | Same bounds. The note leaves ticket state, independent retest and SLA unchanged. |
| ATTACHMENT_METADATA | Local filename label and declared size | 1–200 ASCII label characters. The label begins with a letter or digit and may contain spaces, dots, underscores, hyphens and parentheses. Size is 1–10,485,760 bytes. |

The service generates the activity UUID, actor, timestamp and feed sequence. A feed page has at most 100 rows ordered by increasing sequence within the authorized ticket. Use the last returned sequence as the next cursor, starting with zero. The activity and an event containing its UUID but no activity body commit together.

The metadata describes evidence associated with this local ticket. Its command accepts no storage reference, file bytes, path, URL or caller-supplied tenant, actor or timestamp. The service creates no upload, download, sharing, editing, deletion or HTTP surface. The renderer, storage and retention policies and DEC-03 require review separately. Audit events and activity records are append-only.
