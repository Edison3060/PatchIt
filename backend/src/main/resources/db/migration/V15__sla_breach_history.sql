CREATE TABLE resolve.sla_history (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    event_id uuid NOT NULL,
    actor_id uuid NOT NULL,
    event_sequence bigint GENERATED ALWAYS AS IDENTITY,
    kind varchar(16) NOT NULL CHECK (kind IN ('BREACHED', 'RUNNING', 'PAUSED', 'STOPPED', 'RESOLVED', 'RISK_ACCEPTED')),
    recorded_at timestamptz NOT NULL CHECK (isfinite(recorded_at)),
    due_at timestamptz,
    breach_at timestamptz,
    interval_kind varchar(8),
    interval_start timestamptz,
    interval_end timestamptz,
    PRIMARY KEY (tenant_id, event_id),
    FOREIGN KEY (tenant_id, ticket_id) REFERENCES resolve.tickets (tenant_id, ticket_id),
    FOREIGN KEY (tenant_id, actor_id) REFERENCES resolve.memberships (tenant_id, principal_id),
    CHECK (
        (kind = 'BREACHED' AND due_at IS NOT NULL AND breach_at IS NOT NULL
            AND isfinite(due_at) AND breach_at = due_at AND breach_at < recorded_at)
        OR (kind <> 'BREACHED' AND due_at IS NULL AND breach_at IS NULL)
    ),
    CHECK (
        (interval_kind IS NULL AND interval_start IS NULL AND interval_end IS NULL)
        OR (kind IN ('RUNNING', 'PAUSED', 'STOPPED') AND interval_kind IS NOT NULL
            AND interval_kind IN ('ACTIVE', 'PAUSE') AND interval_start IS NOT NULL AND interval_end IS NOT NULL
            AND isfinite(interval_start) AND interval_start < interval_end AND interval_end = recorded_at)
    )
);

CREATE UNIQUE INDEX sla_history_single_observation
    ON resolve.sla_history (tenant_id, ticket_id, kind)
    WHERE kind IN ('BREACHED', 'RESOLVED', 'RISK_ACCEPTED');

CREATE INDEX sla_history_report_idx ON resolve.sla_history (tenant_id, ticket_id, recorded_at, event_sequence);

CREATE FUNCTION resolve.guard_sla_history_append() RETURNS trigger LANGUAGE plpgsql AS $history$
BEGIN
    PERFORM 1 FROM resolve.tickets
        WHERE tenant_id = NEW.tenant_id AND ticket_id = NEW.ticket_id FOR UPDATE;
    IF EXISTS (
        SELECT 1 FROM resolve.sla_history
        WHERE tenant_id = NEW.tenant_id AND ticket_id = NEW.ticket_id AND recorded_at > NEW.recorded_at
    ) THEN
        RAISE EXCEPTION 'SLA history cannot be backdated' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$history$;

CREATE TRIGGER sla_history_append_guard BEFORE INSERT ON resolve.sla_history
    FOR EACH ROW EXECUTE FUNCTION resolve.guard_sla_history_append();

CREATE TRIGGER sla_history_immutable BEFORE UPDATE OR DELETE ON resolve.sla_history
    FOR EACH ROW EXECUTE FUNCTION resolve.reject_audit_changes();

CREATE TRIGGER sla_history_no_truncate BEFORE TRUNCATE ON resolve.sla_history
    FOR EACH STATEMENT EXECUTE FUNCTION resolve.reject_audit_changes();
