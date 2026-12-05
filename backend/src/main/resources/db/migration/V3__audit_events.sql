CREATE TABLE patchit.audit_events (
    tenant_id uuid NOT NULL,
    event_id uuid NOT NULL,
    actor_principal_id uuid NOT NULL,
    ticket_id uuid,
    membership_principal_id uuid,
    event_type varchar(32) NOT NULL,
    occurred_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, event_id),
    CONSTRAINT audit_actor_fk FOREIGN KEY (tenant_id, actor_principal_id)
        REFERENCES patchit.memberships (tenant_id, principal_id),
    CONSTRAINT audit_ticket_fk FOREIGN KEY (tenant_id, ticket_id)
        REFERENCES patchit.tickets (tenant_id, ticket_id),
    CONSTRAINT audit_membership_fk FOREIGN KEY (tenant_id, membership_principal_id)
        REFERENCES patchit.memberships (tenant_id, principal_id),
    CONSTRAINT audit_subject_valid CHECK (
        (event_type = 'TICKET_STATE_CHANGED' AND ticket_id IS NOT NULL AND membership_principal_id IS NULL)
        OR (event_type = 'MEMBERSHIP_CHANGED' AND membership_principal_id IS NOT NULL AND ticket_id IS NULL))
);

CREATE INDEX audit_tenant_occurred_idx ON patchit.audit_events (tenant_id, occurred_at DESC);

CREATE FUNCTION patchit.reject_audit_changes() RETURNS trigger LANGUAGE plpgsql AS $audit_guard$
BEGIN
    RAISE EXCEPTION 'audit records are append only' USING ERRCODE = '23514';
END;
$audit_guard$;

CREATE TRIGGER audit_events_immutable BEFORE UPDATE OR DELETE ON patchit.audit_events
FOR EACH ROW EXECUTE FUNCTION patchit.reject_audit_changes();
