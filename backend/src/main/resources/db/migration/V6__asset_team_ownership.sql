CREATE TABLE resolve.asset_owner_teams (
    tenant_id uuid NOT NULL REFERENCES resolve.tenants (tenant_id),
    team_id uuid NOT NULL,
    PRIMARY KEY (tenant_id, team_id)
);

ALTER TABLE resolve.assets
    ADD COLUMN owner_team_id uuid,
    ADD COLUMN classification varchar(16),
    ADD COLUMN asset_status varchar(16),
    ADD CONSTRAINT asset_owner_team_fk FOREIGN KEY (tenant_id, owner_team_id)
        REFERENCES resolve.asset_owner_teams (tenant_id, team_id),
    ADD CONSTRAINT asset_ownership_tuple CHECK (
        (owner_team_id IS NULL AND classification IS NULL AND asset_status IS NULL)
        OR (external_key IS NOT NULL AND owner_team_id IS NOT NULL
            AND classification IS NOT NULL AND classification IN ('INTERNAL', 'RESTRICTED')
            AND asset_status IS NOT NULL AND asset_status IN ('ACTIVE', 'INACTIVE'))
    );

CREATE TABLE resolve.asset_ownership_events (
    tenant_id uuid NOT NULL,
    event_id uuid NOT NULL,
    asset_id uuid NOT NULL,
    actor_principal_id uuid NOT NULL,
    previous_team_id uuid,
    previous_classification varchar(16),
    previous_status varchar(16),
    new_team_id uuid NOT NULL,
    new_classification varchar(16) NOT NULL CHECK (new_classification IN ('INTERNAL', 'RESTRICTED')),
    new_status varchar(16) NOT NULL CHECK (new_status IN ('ACTIVE', 'INACTIVE')),
    occurred_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY (tenant_id, event_id),
    CONSTRAINT ownership_event_asset_fk FOREIGN KEY (tenant_id, asset_id)
        REFERENCES resolve.assets (tenant_id, asset_id),
    CONSTRAINT ownership_event_actor_fk FOREIGN KEY (tenant_id, actor_principal_id)
        REFERENCES resolve.memberships (tenant_id, principal_id),
    CONSTRAINT ownership_event_previous_fk FOREIGN KEY (tenant_id, previous_team_id)
        REFERENCES resolve.asset_owner_teams (tenant_id, team_id),
    CONSTRAINT ownership_event_new_fk FOREIGN KEY (tenant_id, new_team_id)
        REFERENCES resolve.asset_owner_teams (tenant_id, team_id),
    CONSTRAINT ownership_event_previous_tuple CHECK (
        (previous_team_id IS NULL AND previous_classification IS NULL AND previous_status IS NULL)
        OR (previous_team_id IS NOT NULL AND previous_classification IS NOT NULL
            AND previous_classification IN ('INTERNAL', 'RESTRICTED') AND previous_status IS NOT NULL
            AND previous_status IN ('ACTIVE', 'INACTIVE'))
    ),
    CONSTRAINT ownership_event_changed CHECK (
        ROW(previous_team_id, previous_classification, previous_status)
            IS DISTINCT FROM ROW(new_team_id, new_classification, new_status)
    )
);

CREATE INDEX asset_ownership_events_by_asset_idx
    ON resolve.asset_ownership_events (tenant_id, asset_id, occurred_at);

CREATE TRIGGER asset_ownership_events_immutable BEFORE UPDATE OR DELETE ON resolve.asset_ownership_events
FOR EACH ROW EXECUTE FUNCTION resolve.reject_audit_changes();
