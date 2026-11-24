ALTER TABLE patchit.tickets
    ADD COLUMN revision bigint NOT NULL DEFAULT 0,
    ADD CONSTRAINT ticket_revision_valid CHECK (revision BETWEEN 0 AND 9007199254740991);

CREATE FUNCTION patchit.advance_ticket_revision() RETURNS trigger LANGUAGE plpgsql AS $revision$
BEGIN
    IF NEW.revision <> OLD.revision THEN
        RAISE EXCEPTION 'ticket revision is server-managed' USING ERRCODE = '23514';
    END IF;
    IF ROW(NEW.state, NEW.assignee_principal_id) IS DISTINCT FROM ROW(OLD.state, OLD.assignee_principal_id) THEN
        NEW.revision := OLD.revision + 1;
    END IF;
    RETURN NEW;
END;
$revision$;

CREATE TRIGGER ticket_versioned_updates BEFORE UPDATE OF state, assignee_principal_id, revision
    ON patchit.tickets FOR EACH ROW EXECUTE FUNCTION patchit.advance_ticket_revision();

ALTER TABLE patchit.audit_events
    ADD COLUMN request_id uuid,
    ADD COLUMN revision_after bigint,
    ADD CONSTRAINT audit_transition_receipt_valid CHECK (
        (request_id IS NULL AND revision_after IS NULL)
        OR (event_type = 'TICKET_STATE_CHANGED' AND request_id IS NOT NULL
            AND from_state IS NOT NULL AND to_state IS NOT NULL AND revision_after IS NOT NULL
            AND revision_after BETWEEN 1 AND 9007199254740991));

CREATE UNIQUE INDEX audit_ticket_request_idx ON patchit.audit_events (tenant_id, ticket_id, request_id)
    WHERE request_id IS NOT NULL;
