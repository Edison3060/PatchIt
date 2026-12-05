# Provisional GaugeIt reader expectations

The PatchIt compatibility checker consumes only `patchit-posture-export/0` in a local test. It verifies Draft 2020-12 structure, dataset invariants, content identity and exact equality to an out-of-band source tenant UUID. The file cannot establish authorization, signing identity or tenant mapping. The input budget is 8192 bytes, matching the size ceiling of the current GaugeIt synthetic parser.

The checker accepts one snapshot per tenant and half-open calendar month. Repeating the same canonical content is treated as a duplicate. A different ID for an overlapping period returns `OVERLAPPING_WINDOW` before adding an entry. Adjacent months are disjoint. A wrong tenant, inconsistent counts or noncanonical content ID is rejected before any change. The preview stores no durable data and runs sequentially.

The current GaugeIt importer uses raw-byte digests for its own synthetic snapshots. Align canonical identity with GaugeIt's audit and replay policy before approving this interface. The draft's intent is to preserve period, cutoff, exclusions, denominators, summary and unverified freshness without transformation. Only GaugeIt can implement and attest to transactional replay, sign-off and the real consumer pipeline.
