ALTER TABLE patchit.audit_events
    DROP CONSTRAINT audit_subject_valid,
    ADD CONSTRAINT audit_subject_valid CHECK (
        (event_type IN ('TICKET_CREATED', 'TICKET_STATE_CHANGED', 'TICKET_ACTIVITY_ADDED', 'RISK_EXCEPTION_RECORDED')
            AND ticket_id IS NOT NULL AND membership_principal_id IS NULL)
        OR (event_type = 'MEMBERSHIP_CHANGED'
            AND membership_principal_id IS NOT NULL AND ticket_id IS NULL));

CREATE TABLE patchit.risk_acceptances (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    acceptance_id uuid NOT NULL,
    ticket_revision bigint NOT NULL CHECK (ticket_revision BETWEEN 0 AND 9007199254740990),
    approver_id uuid NOT NULL,
    owner_id uuid NOT NULL,
    audit_event_id uuid NOT NULL,
    reason varchar(500) NOT NULL CHECK (char_length(btrim(reason)) >= 12 AND reason ~ '[^[:space:]]' AND reason !~ '[[:cntrl:]<>]'),
    approved_at timestamptz NOT NULL CHECK (isfinite(approved_at)),
    expires_at timestamptz NOT NULL CHECK (isfinite(expires_at)),
    PRIMARY KEY (tenant_id, ticket_id, acceptance_id),
    UNIQUE (tenant_id, audit_event_id),
    FOREIGN KEY (tenant_id, owner_id) REFERENCES patchit.memberships (tenant_id, principal_id),
    FOREIGN KEY (tenant_id, audit_event_id, ticket_id, approver_id)
        REFERENCES patchit.audit_events (tenant_id, event_id, ticket_id, actor_principal_id),
    CHECK (owner_id <> approver_id),
    CHECK (expires_at > approved_at AND expires_at <= approved_at + interval '2160 hours')
);

CREATE INDEX risk_acceptances_active_scope
    ON patchit.risk_acceptances (tenant_id, ticket_id, ticket_revision, expires_at);

CREATE TRIGGER risk_acceptances_immutable BEFORE UPDATE OR DELETE ON patchit.risk_acceptances
    FOR EACH ROW EXECUTE FUNCTION patchit.reject_audit_changes();

CREATE TRIGGER risk_acceptances_no_truncate BEFORE TRUNCATE ON patchit.risk_acceptances
    FOR EACH STATEMENT EXECUTE FUNCTION patchit.reject_audit_changes();
