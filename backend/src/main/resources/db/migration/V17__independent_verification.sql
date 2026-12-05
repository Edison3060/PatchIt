CREATE TABLE patchit.verifications (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    request_id uuid NOT NULL,
    verification_id uuid NOT NULL,
    verifier_id uuid NOT NULL,
    method varchar(16) NOT NULL CHECK (method IN ('MANUAL_REVIEW', 'RETEST_REPORT')),
    observed_at timestamptz NOT NULL,
    recorded_at timestamptz NOT NULL,
    outcome varchar(6) NOT NULL CHECK (outcome IN ('PASSED', 'FAILED')),
    evidence_ref varchar(67) NOT NULL CHECK (evidence_ref ~ '^ev_[A-Za-z0-9_-]{1,64}$'),
    policy_version varchar(32) NOT NULL CHECK (policy_version = 'patchit-retest-policy/0'),
    ticket_revision bigint NOT NULL CHECK (ticket_revision BETWEEN 2 AND 9007199254740991),
    PRIMARY KEY (tenant_id, ticket_id, request_id),
    UNIQUE (tenant_id, ticket_id, verification_id),
    FOREIGN KEY (tenant_id, ticket_id, request_id, verifier_id)
        REFERENCES patchit.retest_requests (tenant_id, ticket_id, request_id, verifier_id),
    CHECK (observed_at <= recorded_at)
);

CREATE TRIGGER verifications_immutable BEFORE UPDATE OR DELETE ON patchit.verifications
    FOR EACH ROW EXECUTE FUNCTION patchit.reject_audit_changes();

CREATE TRIGGER verifications_no_truncate BEFORE TRUNCATE ON patchit.verifications
    FOR EACH STATEMENT EXECUTE FUNCTION patchit.reject_audit_changes();
