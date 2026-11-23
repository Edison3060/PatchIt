CREATE TABLE patchit.asset_finding_links (
    tenant_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    import_batch_id uuid NOT NULL,
    source_finding_id uuid NOT NULL,
    asset_ref varchar(120) NOT NULL,
    reviewed_by uuid NOT NULL,
    reviewed_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, asset_id, import_batch_id, source_finding_id),
    FOREIGN KEY (tenant_id, asset_id) REFERENCES patchit.assets (tenant_id, asset_id),
    FOREIGN KEY (tenant_id, reviewed_by) REFERENCES patchit.memberships (tenant_id, principal_id),
    FOREIGN KEY (tenant_id, import_batch_id, source_finding_id, asset_ref)
        REFERENCES patchit.source_import_records (tenant_id, import_batch_id, source_finding_id, asset_ref)
);

CREATE TRIGGER asset_finding_links_immutable
BEFORE UPDATE OR DELETE ON patchit.asset_finding_links
FOR EACH ROW EXECUTE FUNCTION patchit.reject_import_journal_rewrite();
