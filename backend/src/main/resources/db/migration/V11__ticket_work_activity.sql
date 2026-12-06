ALTER TABLE resolve.audit_events
    DROP CONSTRAINT audit_subject_valid,
    ADD CONSTRAINT audit_subject_valid CHECK (
        (event_type IN ('TICKET_CREATED', 'TICKET_STATE_CHANGED', 'TICKET_ACTIVITY_ADDED')
            AND ticket_id IS NOT NULL AND membership_principal_id IS NULL)
        OR (event_type = 'MEMBERSHIP_CHANGED'
            AND membership_principal_id IS NOT NULL AND ticket_id IS NULL)),
    ADD CONSTRAINT audit_ticket_actor_identity UNIQUE (tenant_id, event_id, ticket_id, actor_principal_id);

CREATE TABLE resolve.ticket_activities (
    tenant_id uuid NOT NULL,
    activity_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    actor_principal_id uuid NOT NULL,
    feed_sequence bigint GENERATED ALWAYS AS IDENTITY,
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    activity_kind varchar(24) NOT NULL,
    body_text varchar(2000),
    filename varchar(200),
    size_bytes bigint,
    PRIMARY KEY (tenant_id, activity_id),
    CONSTRAINT activity_audit_fk FOREIGN KEY (tenant_id, activity_id, ticket_id, actor_principal_id)
        REFERENCES resolve.audit_events (tenant_id, event_id, ticket_id, actor_principal_id),
    CONSTRAINT activity_payload_valid CHECK (
        (activity_kind IN ('WORK_NOTE', 'PROPOSED_FIX') AND body_text IS NOT NULL
            AND length(btrim(body_text, E' \t\n')) > 0 AND body_text !~ '[<>]'
            AND translate(body_text, E'\t\n', '') !~ '[[:cntrl:]]'
            AND filename IS NULL AND size_bytes IS NULL)
        OR (activity_kind = 'ATTACHMENT_METADATA' AND body_text IS NULL AND filename IS NOT NULL
            AND filename ~ '^([A-Za-z0-9][A-Za-z0-9 ._()-]{0,199})$'
            AND size_bytes IS NOT NULL AND size_bytes BETWEEN 1 AND 10485760))
);

CREATE UNIQUE INDEX ticket_activity_feed_idx
    ON resolve.ticket_activities (tenant_id, ticket_id, feed_sequence);

CREATE TRIGGER ticket_activity_immutable BEFORE UPDATE OR DELETE ON resolve.ticket_activities
    FOR EACH ROW EXECUTE FUNCTION resolve.reject_audit_changes();
