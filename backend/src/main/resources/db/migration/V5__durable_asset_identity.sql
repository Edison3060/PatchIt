ALTER TABLE patchit.assets
    ADD COLUMN external_key varchar(120) COLLATE "C",
    ADD COLUMN environment varchar(40) COLLATE "C",
    ADD COLUMN updated_at timestamptz,
    ADD CONSTRAINT asset_external_key_unique UNIQUE (tenant_id, external_key),
    ADD CONSTRAINT asset_enrollment_fields CHECK (
        (external_key IS NULL AND environment IS NULL)
        OR (external_key IS NOT NULL AND environment IS NOT NULL
            AND external_key ~ '^[A-Za-z0-9][A-Za-z0-9._:-]{0,119}$'
            AND environment ~ '^[a-z][a-z0-9-]{0,39}$')
    );

UPDATE patchit.assets SET updated_at = created_at;

ALTER TABLE patchit.assets
    ALTER COLUMN updated_at SET DEFAULT CURRENT_TIMESTAMP,
    ALTER COLUMN updated_at SET NOT NULL,
    ADD CONSTRAINT asset_timestamp_order CHECK (updated_at >= created_at);

CREATE TABLE patchit.asset_aliases (
    tenant_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    alias varchar(120) COLLATE "C" NOT NULL,
    PRIMARY KEY (tenant_id, alias),
    CONSTRAINT asset_alias_asset_fk FOREIGN KEY (tenant_id, asset_id)
        REFERENCES patchit.assets (tenant_id, asset_id),
    CONSTRAINT asset_alias_valid CHECK (alias ~ '^[a-z0-9][a-z0-9._:-]{0,119}$')
);

CREATE INDEX asset_alias_by_asset_idx ON patchit.asset_aliases (tenant_id, asset_id, alias);

CREATE TABLE patchit.asset_identity_events (
    tenant_id uuid NOT NULL,
    event_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    actor_principal_id uuid NOT NULL,
    event_type varchar(24) NOT NULL CHECK (event_type IN ('CREATED', 'ALIAS_ADDED', 'RENAMED')),
    occurred_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY (tenant_id, event_id),
    CONSTRAINT identity_event_asset_fk FOREIGN KEY (tenant_id, asset_id)
        REFERENCES patchit.assets (tenant_id, asset_id),
    CONSTRAINT identity_event_actor_fk FOREIGN KEY (tenant_id, actor_principal_id)
        REFERENCES patchit.memberships (tenant_id, principal_id)
);

CREATE INDEX asset_identity_events_by_asset_idx
    ON patchit.asset_identity_events (tenant_id, asset_id, occurred_at);

CREATE TRIGGER asset_identity_events_immutable BEFORE UPDATE OR DELETE ON patchit.asset_identity_events
FOR EACH ROW EXECUTE FUNCTION patchit.reject_audit_changes();

CREATE FUNCTION patchit.guard_asset_identity() RETURNS trigger LANGUAGE plpgsql AS $guard$
BEGIN
    IF ROW(NEW.tenant_id, NEW.asset_id, NEW.created_at)
        IS DISTINCT FROM ROW(OLD.tenant_id, OLD.asset_id, OLD.created_at)
        OR (OLD.external_key IS NOT NULL AND NEW.external_key IS DISTINCT FROM OLD.external_key) THEN
        RAISE EXCEPTION 'asset identity is immutable' USING ERRCODE = '23514';
    END IF;
    NEW.updated_at := GREATEST(OLD.updated_at, statement_timestamp());
    RETURN NEW;
END;
$guard$;

CREATE TRIGGER asset_identity_immutable BEFORE UPDATE ON patchit.assets
FOR EACH ROW EXECUTE FUNCTION patchit.guard_asset_identity();
