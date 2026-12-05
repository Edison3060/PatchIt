package io.muzoo.ssc.patchit.web.dto;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record DomainDtoEnvelope(String contractVersion, UUID tenantId, Asset asset,
        ImportBatch importBatch, Ticket ticket, Verification verification,
        SLAEvent slaEvent, PostureSnapshot postureSnapshot) {
    public DomainDtoEnvelope {
        if (!"patchit-domain/0".equals(contractVersion)) {
            throw new IllegalArgumentException("Unsupported domain contract version");
        }
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(asset, "asset");
        Objects.requireNonNull(importBatch, "importBatch");
        Objects.requireNonNull(ticket, "ticket");
        Objects.requireNonNull(verification, "verification");
        Objects.requireNonNull(slaEvent, "slaEvent");
        Objects.requireNonNull(postureSnapshot, "postureSnapshot");
        if (!tenantId.equals(asset.tenantId()) || !tenantId.equals(importBatch.tenantId())
                || !tenantId.equals(ticket.tenantId()) || !tenantId.equals(verification.tenantId())
                || !tenantId.equals(slaEvent.tenantId()) || !tenantId.equals(postureSnapshot.tenantId())) {
            throw new IllegalArgumentException("Tenant scope mismatch");
        }
        if (!ticket.assetId().equals(asset.assetId())
                || !ticket.importBatchId().equals(importBatch.importBatchId())
                || !ticket.sourceIssuer().equals(importBatch.sourceIssuer())
                || !ticket.ticketId().equals(verification.ticketId())
                || !ticket.ticketId().equals(slaEvent.ticketId())) {
            throw new IllegalArgumentException("Domain provenance reference mismatch");
        }
    }

    public record Asset(UUID tenantId, UUID assetId, UUID ownerPrincipalId, String displayLabel) {
        public Asset {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(assetId, "assetId");
            Objects.requireNonNull(ownerPrincipalId, "ownerPrincipalId");
            requireText(displayLabel, "displayLabel");
        }
    }

    public record ImportBatch(UUID tenantId, UUID importBatchId, String sourceIssuer,
            UUID sourceExportId, String sourceSchemaVersion) {
        public ImportBatch {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(importBatchId, "importBatchId");
            requireText(sourceIssuer, "sourceIssuer");
            Objects.requireNonNull(sourceExportId, "sourceExportId");
            requireText(sourceSchemaVersion, "sourceSchemaVersion");
        }
    }

    public record Ticket(UUID tenantId, UUID ticketId, UUID assetId, UUID importBatchId,
            String sourceIssuer, UUID sourceFindingId, String state) {
        public Ticket {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(ticketId, "ticketId");
            Objects.requireNonNull(assetId, "assetId");
            Objects.requireNonNull(importBatchId, "importBatchId");
            requireText(sourceIssuer, "sourceIssuer");
            Objects.requireNonNull(sourceFindingId, "sourceFindingId");
            if (!java.util.Set.of("TRIAGE", "IN_PROGRESS", "AWAITING_RETEST", "RESOLVED", "RISK_ACCEPTED").contains(state)) {
                throw new IllegalArgumentException("Invalid ticket state");
            }
        }
    }

    public record Verification(UUID tenantId, UUID verificationId, UUID ticketId,
            UUID verifierPrincipalId, String outcome, Instant verifiedAt) {
        public Verification {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(verificationId, "verificationId");
            Objects.requireNonNull(ticketId, "ticketId");
            Objects.requireNonNull(verifierPrincipalId, "verifierPrincipalId");
            if (!java.util.Set.of("PASSED", "FAILED").contains(outcome)) {
                throw new IllegalArgumentException("Invalid verification outcome");
            }
            Objects.requireNonNull(verifiedAt, "verifiedAt");
        }
    }

    public record SLAEvent(UUID tenantId, UUID slaEventId, UUID ticketId,
            String eventType, Instant occurredAt, Instant dueAt) {
        public SLAEvent {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(slaEventId, "slaEventId");
            Objects.requireNonNull(ticketId, "ticketId");
            if (!java.util.Set.of("SOURCE_DUE_SET", "SOURCE_DUE_UNKNOWN", "BREACHED").contains(eventType)) {
                throw new IllegalArgumentException("Invalid SLA event type");
            }
            Objects.requireNonNull(occurredAt, "occurredAt");
            if ("SOURCE_DUE_UNKNOWN".equals(eventType) && dueAt != null) {
                throw new IllegalArgumentException("Unknown deadline cannot have dueAt");
            }
        }
    }

    public record PostureSnapshot(UUID tenantId, UUID postureSnapshotId, Instant windowStart,
            Instant windowEnd, Instant sourceDataCutoff) {
        public PostureSnapshot {
            Objects.requireNonNull(tenantId, "tenantId");
            Objects.requireNonNull(postureSnapshotId, "postureSnapshotId");
            Objects.requireNonNull(windowStart, "windowStart");
            Objects.requireNonNull(windowEnd, "windowEnd");
            Objects.requireNonNull(sourceDataCutoff, "sourceDataCutoff");
            if (!windowStart.isBefore(windowEnd) || sourceDataCutoff.isBefore(windowEnd)) {
                throw new IllegalArgumentException("Invalid snapshot window or cutoff");
            }
        }
    }

    private static void requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required");
        }
    }
}
