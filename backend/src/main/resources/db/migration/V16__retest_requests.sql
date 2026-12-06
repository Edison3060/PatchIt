CREATE TABLE resolve.retest_requests (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    request_id uuid NOT NULL,
    submitter_id uuid NOT NULL,
    verifier_id uuid NOT NULL,
    evidence_ref varchar(67) NOT NULL CHECK (evidence_ref ~ '^ev_[A-Za-z0-9_-]{1,64}$'),
    submitted_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    ticket_revision bigint NOT NULL CHECK (ticket_revision BETWEEN 1 AND 9007199254740991),
    PRIMARY KEY (tenant_id, ticket_id, request_id),
    UNIQUE (tenant_id, ticket_id, ticket_revision),
    UNIQUE (tenant_id, ticket_id, request_id, verifier_id),
    FOREIGN KEY (tenant_id, ticket_id) REFERENCES resolve.tickets (tenant_id, ticket_id),
    FOREIGN KEY (tenant_id, submitter_id) REFERENCES resolve.memberships (tenant_id, principal_id),
    FOREIGN KEY (tenant_id, verifier_id) REFERENCES resolve.memberships (tenant_id, principal_id),
    CHECK (submitter_id <> verifier_id)
);

CREATE TRIGGER retest_requests_immutable BEFORE UPDATE OR DELETE ON resolve.retest_requests
    FOR EACH ROW EXECUTE FUNCTION resolve.reject_audit_changes();

CREATE TRIGGER retest_requests_no_truncate BEFORE TRUNCATE ON resolve.retest_requests
    FOR EACH STATEMENT EXECUTE FUNCTION resolve.reject_audit_changes();
