
-- ============================================================
-- TalentHub
-- Migration: V1
-- Description: Tenant and identity foundation
-- Database: PostgreSQL 15+
-- ============================================================

-- 1. TENANTS
CREATE TABLE tenants (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_tenant_status
        CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DEACTIVATED')),

    CONSTRAINT chk_tenant_deleted_status
        CHECK (deleted_at IS NULL OR status = 'DEACTIVATED')
);

CREATE UNIQUE INDEX uk_tenants_slug
    ON tenants (LOWER(slug));

-- 2. USERS
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL,
    password_hash VARCHAR(255),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    email_verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_user_status
        CHECK (status IN ('ACTIVE', 'DISABLED', 'LOCKED'))
);

CREATE UNIQUE INDEX uk_users_email
    ON users (LOWER(email));

-- 3. ROLES
CREATE TABLE roles (
    id UUID PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_roles_name UNIQUE (name)
);

-- 4. TENANT MEMBERSHIPS
CREATE TABLE tenant_memberships (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    user_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'INVITED',
    invited_at TIMESTAMPTZ,
    joined_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_membership_tenant
        FOREIGN KEY (tenant_id)
        REFERENCES tenants (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_membership_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_membership_tenant_user
        UNIQUE (tenant_id, user_id),

    CONSTRAINT uk_membership_id_tenant
        UNIQUE (id, tenant_id),

    CONSTRAINT chk_membership_status
        CHECK (status IN ('INVITED', 'ACTIVE', 'SUSPENDED', 'REVOKED'))
);

CREATE INDEX idx_memberships_user_status
    ON tenant_memberships (user_id, status);

CREATE INDEX idx_memberships_tenant_status
    ON tenant_memberships (tenant_id, status);

-- 5. MEMBERSHIP ROLES
CREATE TABLE membership_roles (
    membership_id UUID NOT NULL,
    role_id UUID NOT NULL,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_membership_roles
        PRIMARY KEY (membership_id, role_id),

    CONSTRAINT fk_membership_roles_membership
        FOREIGN KEY (membership_id)
        REFERENCES tenant_memberships (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_membership_roles_role
        FOREIGN KEY (role_id)
        REFERENCES roles (id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_membership_roles_role
    ON membership_roles (role_id);

-- 6. INITIAL SYSTEM ROLES
INSERT INTO roles (id, name, description)
VALUES
(
    '10000000-0000-0000-0000-000000000001',
    'TENANT_ADMIN',
    'Manages organization settings and tenant members'
),
(
    '10000000-0000-0000-0000-000000000002',
    'RECRUITER',
    'Manages candidates, jobs and recruitment workflows'
),
(
    '10000000-0000-0000-0000-000000000003',
    'HIRING_MANAGER',
    'Reviews candidates and recruitment applications'
),
(
    '10000000-0000-0000-0000-000000000004',
    'READ_ONLY',
    'Has read-only access to authorized recruitment data'
);
