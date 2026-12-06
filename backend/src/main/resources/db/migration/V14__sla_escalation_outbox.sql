CREATE TABLE resolve.sla_outbox (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    delivery_id uuid NOT NULL UNIQUE,
    due_at timestamptz NOT NULL,
    enqueued_at timestamptz NOT NULL,
    policy_version varchar(80) NOT NULL CHECK (policy_version ~ '^[A-Za-z0-9._/-]{1,80}$'),
    route_key varchar(64) NOT NULL CHECK (route_key ~ '^[a-z][a-z0-9_-]{0,63}$'),
    delay_seconds int NOT NULL CHECK (delay_seconds BETWEEN 0 AND 2592000),
    retry_seconds int NOT NULL CHECK (retry_seconds BETWEEN 1 AND 86400),
    max_attempts int NOT NULL CHECK (max_attempts BETWEEN 1 AND 5),
    attempts int NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND max_attempts),
    state varchar(16) NOT NULL DEFAULT 'PENDING',
    next_attempt_at timestamptz,
    PRIMARY KEY (tenant_id, ticket_id),
    FOREIGN KEY (tenant_id, ticket_id) REFERENCES resolve.tickets (tenant_id, ticket_id),
    CHECK (enqueued_at >= due_at + make_interval(secs => delay_seconds)),
    CHECK (
        (state = 'PENDING' AND next_attempt_at IS NOT NULL
            AND next_attempt_at >= enqueued_at AND attempts < max_attempts)
        OR (state = 'ACKNOWLEDGED' AND next_attempt_at IS NULL AND attempts > 0)
        OR (state = 'EXHAUSTED' AND next_attempt_at IS NULL AND attempts = max_attempts)
    )
);

CREATE FUNCTION resolve.guard_sla_outbox_attempt() RETURNS trigger LANGUAGE plpgsql AS $outbox$
BEGIN
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'SLA outbox cannot be deleted' USING ERRCODE = '23514';
    END IF;
    IF ROW(NEW.tenant_id, NEW.ticket_id, NEW.delivery_id, NEW.due_at, NEW.enqueued_at,
           NEW.policy_version, NEW.route_key, NEW.delay_seconds, NEW.retry_seconds, NEW.max_attempts)
        IS DISTINCT FROM
       ROW(OLD.tenant_id, OLD.ticket_id, OLD.delivery_id, OLD.due_at, OLD.enqueued_at,
           OLD.policy_version, OLD.route_key, OLD.delay_seconds, OLD.retry_seconds, OLD.max_attempts)
       OR OLD.state <> 'PENDING' OR NEW.attempts <> OLD.attempts + 1
       OR (NEW.state = 'PENDING'
           AND NEW.next_attempt_at < OLD.next_attempt_at + make_interval(secs => OLD.retry_seconds)) THEN
        RAISE EXCEPTION 'Invalid SLA outbox transition' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$outbox$;

CREATE TRIGGER sla_outbox_attempt_guard BEFORE UPDATE OR DELETE ON resolve.sla_outbox
    FOR EACH ROW EXECUTE FUNCTION resolve.guard_sla_outbox_attempt();
