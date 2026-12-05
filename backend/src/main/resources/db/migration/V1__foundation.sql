CREATE SCHEMA IF NOT EXISTS patchit;

CREATE TABLE patchit.tenants (
    tenant_id uuid PRIMARY KEY,
    tenant_key varchar(120) NOT NULL UNIQUE,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT tenant_key_nonempty CHECK (length(btrim(tenant_key)) > 0)
);

CREATE TABLE patchit.assets (
    tenant_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    owner_principal_id uuid NOT NULL,
    display_label varchar(200) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, asset_id),
    CONSTRAINT asset_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT asset_label_nonempty CHECK (length(btrim(display_label)) > 0)
);

CREATE TABLE patchit.import_batches (
    tenant_id uuid NOT NULL,
    import_batch_id uuid NOT NULL,
    source_issuer varchar(120) NOT NULL,
    source_export_id uuid NOT NULL,
    source_schema_version varchar(80) NOT NULL,
    imported_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, import_batch_id),
    CONSTRAINT batch_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT batch_source_unique UNIQUE (tenant_id, source_issuer, source_export_id),
    CONSTRAINT batch_issuer_reference_unique UNIQUE (tenant_id, import_batch_id, source_issuer),
    CONSTRAINT batch_source_issuer_nonempty CHECK (length(btrim(source_issuer)) > 0)
);

CREATE TABLE patchit.tickets (
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    import_batch_id uuid NOT NULL,
    source_issuer varchar(120) NOT NULL,
    source_finding_id uuid NOT NULL,
    state varchar(24) NOT NULL DEFAULT 'TRIAGE',
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, ticket_id),
    CONSTRAINT ticket_asset_fk FOREIGN KEY (tenant_id, asset_id) REFERENCES patchit.assets (tenant_id, asset_id),
    CONSTRAINT ticket_batch_fk FOREIGN KEY (tenant_id, import_batch_id, source_issuer) REFERENCES patchit.import_batches (tenant_id, import_batch_id, source_issuer),
    CONSTRAINT ticket_source_unique UNIQUE (tenant_id, asset_id, source_issuer, source_finding_id),
    CONSTRAINT ticket_issuer_nonempty CHECK (length(btrim(source_issuer)) > 0),
    CONSTRAINT ticket_state_valid CHECK (state IN ('TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST', 'RESOLVED', 'RISK_ACCEPTED'))
);

CREATE INDEX ticket_state_by_tenant_idx ON patchit.tickets (tenant_id, state);

CREATE FUNCTION patchit.reject_ticket_identity_rewrite() RETURNS trigger LANGUAGE plpgsql AS $guard$
BEGIN
    IF ROW(NEW.tenant_id, NEW.asset_id, NEW.import_batch_id, NEW.source_issuer, NEW.source_finding_id)
       IS DISTINCT FROM ROW(OLD.tenant_id, OLD.asset_id, OLD.import_batch_id, OLD.source_issuer, OLD.source_finding_id) THEN
        RAISE EXCEPTION 'ticket source identity is immutable' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$guard$;

CREATE TRIGGER ticket_identity_immutable BEFORE UPDATE ON patchit.tickets
FOR EACH ROW EXECUTE FUNCTION patchit.reject_ticket_identity_rewrite();

CREATE FUNCTION patchit.reject_import_batch_identity_rewrite() RETURNS trigger LANGUAGE plpgsql AS $guard$
BEGIN
    IF ROW(NEW.tenant_id, NEW.source_issuer, NEW.source_export_id, NEW.source_schema_version)
       IS DISTINCT FROM ROW(OLD.tenant_id, OLD.source_issuer, OLD.source_export_id, OLD.source_schema_version) THEN
        RAISE EXCEPTION 'import source identity is immutable' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$guard$;

CREATE TRIGGER import_batch_identity_immutable BEFORE UPDATE ON patchit.import_batches
FOR EACH ROW EXECUTE FUNCTION patchit.reject_import_batch_identity_rewrite();
