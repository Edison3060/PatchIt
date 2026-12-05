ALTER TABLE patchit.audit_events
    ADD COLUMN from_state varchar(24),
    ADD COLUMN to_state varchar(24),
    ADD CONSTRAINT audit_ticket_state_pair CHECK (
        (from_state IS NULL AND to_state IS NULL)
        OR (event_type = 'TICKET_STATE_CHANGED' AND from_state IS NOT NULL AND to_state IS NOT NULL
            AND from_state IN ('TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST', 'RESOLVED', 'RISK_ACCEPTED')
            AND to_state IN ('TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST', 'RESOLVED', 'RISK_ACCEPTED')
            AND from_state <> to_state));
