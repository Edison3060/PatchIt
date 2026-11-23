CREATE TABLE patchit.asset_retirements (
    tenant_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    retired_by uuid NOT NULL,
    retired_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    reason varchar(240) NOT NULL CHECK (reason ~ '[^[:space:]]' AND reason !~ '[[:cntrl:]]'),
    PRIMARY KEY (tenant_id, asset_id),
    FOREIGN KEY (tenant_id, asset_id) REFERENCES patchit.assets (tenant_id, asset_id),
    FOREIGN KEY (tenant_id, retired_by) REFERENCES patchit.memberships (tenant_id, principal_id)
);

CREATE TRIGGER asset_retirements_immutable
BEFORE UPDATE OR DELETE ON patchit.asset_retirements
FOR EACH ROW EXECUTE FUNCTION patchit.reject_audit_changes();

CREATE FUNCTION patchit.guard_asset_lifecycle_insert() RETURNS trigger LANGUAGE plpgsql AS $guard$
BEGIN
    PERFORM 1 FROM patchit.assets
    WHERE tenant_id = NEW.tenant_id AND asset_id = NEW.asset_id AND external_key IS NOT NULL
    FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'enrolled asset is unavailable' USING ERRCODE = '23514';
    END IF;
    IF TG_TABLE_NAME = 'asset_finding_links' AND EXISTS (
        SELECT 1 FROM patchit.asset_retirements
        WHERE tenant_id = NEW.tenant_id AND asset_id = NEW.asset_id
    ) THEN
        RAISE EXCEPTION 'asset is retired' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$guard$;

CREATE TRIGGER asset_retirements_lock_asset
BEFORE INSERT ON patchit.asset_retirements
FOR EACH ROW EXECUTE FUNCTION patchit.guard_asset_lifecycle_insert();

CREATE TRIGGER asset_finding_links_require_active_asset
BEFORE INSERT ON patchit.asset_finding_links
FOR EACH ROW EXECUTE FUNCTION patchit.guard_asset_lifecycle_insert();
