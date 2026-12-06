ALTER TABLE resolve.asset_finding_links
    ADD CONSTRAINT ticket_binding_exact_reference_unique
        UNIQUE (tenant_id, asset_id, import_batch_id, source_finding_id, asset_ref);

ALTER TABLE resolve.tickets
    ADD COLUMN binding_asset_ref varchar(120),
    ADD COLUMN assignee_principal_id uuid,
    ADD CONSTRAINT ticket_binding_and_assignee_paired CHECK
        ((binding_asset_ref IS NULL) = (assignee_principal_id IS NULL)),
    ADD CONSTRAINT ticket_binding_exact_fk
        FOREIGN KEY (tenant_id, asset_id, import_batch_id, source_finding_id, binding_asset_ref)
        REFERENCES resolve.asset_finding_links (tenant_id, asset_id, import_batch_id, source_finding_id, asset_ref),
    ADD CONSTRAINT ticket_assignee_fk
        FOREIGN KEY (tenant_id, assignee_principal_id) REFERENCES resolve.memberships (tenant_id, principal_id);

CREATE OR REPLACE FUNCTION resolve.reject_ticket_identity_rewrite() RETURNS trigger LANGUAGE plpgsql AS $guard$
BEGIN
    IF ROW(NEW.tenant_id, NEW.ticket_id, NEW.asset_id, NEW.import_batch_id, NEW.source_issuer,
           NEW.source_finding_id, NEW.created_at, NEW.binding_asset_ref)
       IS DISTINCT FROM
       ROW(OLD.tenant_id, OLD.ticket_id, OLD.asset_id, OLD.import_batch_id, OLD.source_issuer,
           OLD.source_finding_id, OLD.created_at, OLD.binding_asset_ref) THEN
        RAISE EXCEPTION 'ticket source identity is immutable' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$guard$;

ALTER TABLE resolve.audit_events
    DROP CONSTRAINT audit_subject_valid,
    ADD CONSTRAINT audit_subject_valid CHECK (
        (event_type IN ('TICKET_CREATED', 'TICKET_STATE_CHANGED')
            AND ticket_id IS NOT NULL AND membership_principal_id IS NULL)
        OR (event_type = 'MEMBERSHIP_CHANGED'
            AND membership_principal_id IS NOT NULL AND ticket_id IS NULL));
