CREATE TABLE patchit.principals (
    principal_id uuid PRIMARY KEY,
    login_name varchar(64) NOT NULL UNIQUE,
    password_hash varchar(100) NOT NULL,
    disabled boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT principal_login_valid CHECK (login_name ~ '^[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}$'),
    CONSTRAINT principal_hash_bcrypt CHECK (char_length(password_hash) = 60
        AND left(password_hash, 4) IN ('$2a
);

CREATE TABLE patchit.memberships (
    tenant_id uuid NOT NULL,
    principal_id uuid NOT NULL,
    role varchar(24) NOT NULL,
    active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, principal_id),
    CONSTRAINT membership_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT membership_principal_fk FOREIGN KEY (principal_id) REFERENCES patchit.principals (principal_id),
    CONSTRAINT membership_role_valid CHECK (role IN
        ('TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'))
);

CREATE INDEX membership_principal_active_idx ON patchit.memberships (principal_id, active);
, '$2b
);

CREATE TABLE patchit.memberships (
    tenant_id uuid NOT NULL,
    principal_id uuid NOT NULL,
    role varchar(24) NOT NULL,
    active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, principal_id),
    CONSTRAINT membership_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT membership_principal_fk FOREIGN KEY (principal_id) REFERENCES patchit.principals (principal_id),
    CONSTRAINT membership_role_valid CHECK (role IN
        ('TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'))
);

CREATE INDEX membership_principal_active_idx ON patchit.memberships (principal_id, active);
, '$2y
);

CREATE TABLE patchit.memberships (
    tenant_id uuid NOT NULL,
    principal_id uuid NOT NULL,
    role varchar(24) NOT NULL,
    active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, principal_id),
    CONSTRAINT membership_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT membership_principal_fk FOREIGN KEY (principal_id) REFERENCES patchit.principals (principal_id),
    CONSTRAINT membership_role_valid CHECK (role IN
        ('TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'))
);

CREATE INDEX membership_principal_active_idx ON patchit.memberships (principal_id, active);
)
        AND substring(password_hash FROM 5 FOR 2) ~ '^[0-9]{2}
);

CREATE TABLE patchit.memberships (
    tenant_id uuid NOT NULL,
    principal_id uuid NOT NULL,
    role varchar(24) NOT NULL,
    active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, principal_id),
    CONSTRAINT membership_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT membership_principal_fk FOREIGN KEY (principal_id) REFERENCES patchit.principals (principal_id),
    CONSTRAINT membership_role_valid CHECK (role IN
        ('TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'))
);

CREATE INDEX membership_principal_active_idx ON patchit.memberships (principal_id, active);

        AND substring(password_hash FROM 7 FOR 1) = '
);

CREATE TABLE patchit.memberships (
    tenant_id uuid NOT NULL,
    principal_id uuid NOT NULL,
    role varchar(24) NOT NULL,
    active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, principal_id),
    CONSTRAINT membership_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT membership_principal_fk FOREIGN KEY (principal_id) REFERENCES patchit.principals (principal_id),
    CONSTRAINT membership_role_valid CHECK (role IN
        ('TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'))
);

CREATE INDEX membership_principal_active_idx ON patchit.memberships (principal_id, active);
)
);

CREATE TABLE patchit.memberships (
    tenant_id uuid NOT NULL,
    principal_id uuid NOT NULL,
    role varchar(24) NOT NULL,
    active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, principal_id),
    CONSTRAINT membership_tenant_fk FOREIGN KEY (tenant_id) REFERENCES patchit.tenants (tenant_id),
    CONSTRAINT membership_principal_fk FOREIGN KEY (principal_id) REFERENCES patchit.principals (principal_id),
    CONSTRAINT membership_role_valid CHECK (role IN
        ('TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'))
);

CREATE INDEX membership_principal_active_idx ON patchit.memberships (principal_id, active);
