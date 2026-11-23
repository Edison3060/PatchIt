# Provisional asset finding association

After an explicit review, an internal caller can associate a durable asset UUID with one exact journal row. The server gets tenant and reviewer from a current membership. Input identifies the asset, local import batch, original finding UUID and exact opaque source reference. The readback uses the original issuer, export UUID, record SHA-256 and ordered source log UUIDs (which may be empty in the existing producer adapter) from the referenced journal. The saved row records the reviewer's principal and the database timestamp.

Exactly one association is permitted per tenant, asset, import batch and finding. Distinct approved assets for the same finding remain distinct. An exact repeat returns the existing association. A different source reference for the same association is a conflict requiring review. A later batch may preserve a separate revision. This model grants no revision authority to replace or reopen tickets.

`patchit-asset-finding/0` describes local readback and has no HTTP or producer boundary. Internal writes use the existing default-disabled asset administration flag. DEC-03, DEC-04, producer conformance and field review remain pending.
