CREATE TABLE patchit.ticket_recurrences (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    occurrence_id uuid NOT NULL,
    verification_id uuid NOT NULL,
    actor_principal_id uuid NOT NULL,
    audit_event_id uuid NOT NULL,
    evidence_ref varchar(67) NOT NULL CHECK (evidence_ref ~ '^ev_[A-Za-z0-9_-]{1,64}$'),
    ticket_revision bigint NOT NULL CHECK (ticket_revision BETWEEN 3 AND 9007199254740991),
    PRIMARY KEY (tenant_id, ticket_id, occurrence_id),
    UNIQUE (tenant_id, ticket_id, verification_id),
    UNIQUE (tenant_id, ticket_id, evidence_ref),
    FOREIGN KEY (tenant_id, ticket_id, verification_id)
        REFERENCES patchit.verifications (tenant_id, ticket_id, verification_id),
    FOREIGN KEY (tenant_id, audit_event_id, ticket_id, actor_principal_id)
        REFERENCES patchit.audit_events (tenant_id, event_id, ticket_id, actor_principal_id)
);

CREATE TRIGGER ticket_recurrences_immutable BEFORE UPDATE OR DELETE ON patchit.ticket_recurrences
    FOR EACH ROW EXECUTE FUNCTION patchit.reject_audit_changes();

CREATE TRIGGER ticket_recurrences_no_truncate BEFORE TRUNCATE ON patchit.ticket_recurrences
    FOR EACH STATEMENT EXECUTE FUNCTION patchit.reject_audit_changes();
