# Defensive authorization regression contract

The test uses the existing patchit-judgeit/1 synthetic fixture and a second synthetic tenant. The internal caller supplies the trusted tenant and issuer. Persisted imports retain the producer's finding ID and exact payload. Ticket and asset reads return the current tenant's typed records. The posture download returns only the signed-in administrator's tenant and aggregated counts. The ordinary session cannot download posture and the same session loses that access when its administrator role changes.

| Boundary | Positive control | Rejected control |
|---|---|---|
| Internal import | Valid local fixture journals one finding and replays the same receipt | Mismatched tenant or malformed JSON leaves batches, payloads and records unchanged |
| Local HTTP | Authenticated asset/ticket reads and authorized ticket start | Another tenant's IDs behave like absent IDs, and missing CSRF leaves ticket and audit unchanged |
| Public evidence | Existing ticket/asset reads expose only their documented fields | Import, evidence download and verification endpoints are unavailable; the server does not receive or resolve an evidence filename through an application route |
| Independent retest | The selected active verifier records a decision | A different verifier cannot record it and leaves verification, ticket and audit state unchanged |
| Request budget | The configured window allows 30 local API requests | Surplus requests return 429 with Retry-After. Oversize bodies return 413. The internal parser separately caps its UTF-8 payload at 1,000,000 bytes |
| Live grants | Administrator can download a closed month | Downgraded session and ordinary users receive the same denial for the scoped download |

The journal, ticket and audit before/after snapshots are test assertions. Public evidence filename handling and import or retest HTTP outcomes remain unverified until approved routes exist. These tests exercise synthetic defensive controls on a fresh loopback database. DEC-03, Phase 10 acceptance and independent reviewer sign-off remain pending.
