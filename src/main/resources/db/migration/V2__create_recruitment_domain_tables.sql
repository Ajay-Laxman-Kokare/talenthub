
-- =========================================================
-- TALENTHUB
-- V2: RECRUITMENT DOMAIN TABLES
-- PostgreSQL 15+
-- =========================================================


-- =========================================================
-- 1. RECRUITERS
-- One recruiter profile per tenant membership.
-- =========================================================

CREATE TABLE recruiters (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    membership_id UUID NOT NULL,

    job_title VARCHAR(120),
    phone VARCHAR(30),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_recruiters_id_tenant
        UNIQUE (id, tenant_id),

    CONSTRAINT uk_recruiters_membership
        UNIQUE (membership_id),

    CONSTRAINT fk_recruiters_tenant
        FOREIGN KEY (tenant_id)
        REFERENCES tenants (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_recruiters_membership
        FOREIGN KEY (membership_id, tenant_id)
        REFERENCES tenant_memberships (id, tenant_id)
        ON DELETE RESTRICT
);


-- =========================================================
-- 2. CANDIDATES
-- Candidate records belong exclusively to one tenant.
-- =========================================================

CREATE TABLE candidates (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,

    assigned_recruiter_id UUID,
    created_by_membership_id UUID NOT NULL,

    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,

    email VARCHAR(320),
    phone VARCHAR(30),

    current_title VARCHAR(150),
    current_company VARCHAR(150),
    location VARCHAR(150),

    years_experience NUMERIC(4,1),

    summary TEXT,
    source VARCHAR(50),

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_candidates_id_tenant
        UNIQUE (id, tenant_id),

    CONSTRAINT fk_candidates_tenant
        FOREIGN KEY (tenant_id)
        REFERENCES tenants (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_candidates_recruiter
        FOREIGN KEY (assigned_recruiter_id, tenant_id)
        REFERENCES recruiters (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_candidates_creator
        FOREIGN KEY (created_by_membership_id, tenant_id)
        REFERENCES tenant_memberships (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_candidate_status
        CHECK (status IN ('ACTIVE', 'ARCHIVED')),

    CONSTRAINT chk_candidate_experience
        CHECK (
            years_experience IS NULL
            OR years_experience BETWEEN 0 AND 60
        ),

    CONSTRAINT chk_candidate_email_not_blank
        CHECK (
            email IS NULL
            OR LENGTH(BTRIM(email)) > 0
        ),

    CONSTRAINT chk_candidate_email_trimmed
        CHECK (
            email IS NULL
            OR email = BTRIM(email)
        )
);


-- Case-insensitive email uniqueness within a tenant.
-- Multiple candidates without email are allowed.

CREATE UNIQUE INDEX uk_candidates_tenant_email
    ON candidates (tenant_id, LOWER(email))
    WHERE email IS NOT NULL;

CREATE INDEX idx_candidates_tenant_status
    ON candidates (tenant_id, status);

CREATE INDEX idx_candidates_tenant_created
    ON candidates (tenant_id, created_at DESC);

CREATE INDEX idx_candidates_assigned_recruiter
    ON candidates (tenant_id, assigned_recruiter_id)
    WHERE assigned_recruiter_id IS NOT NULL;

CREATE INDEX idx_candidates_created_by
    ON candidates (created_by_membership_id, tenant_id);


-- =========================================================
-- 3. JOBS
-- Job openings belong to a tenant and may be assigned
-- to a recruiter belonging to the same tenant.
-- =========================================================

CREATE TABLE jobs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,

    recruiter_id UUID,
    created_by_membership_id UUID NOT NULL,

    title VARCHAR(200) NOT NULL,
    department VARCHAR(120),
    location VARCHAR(150),

    employment_type VARCHAR(30) NOT NULL,
    workplace_type VARCHAR(20) NOT NULL,

    description TEXT NOT NULL,
    requirements TEXT,

    salary_min NUMERIC(14,2),
    salary_max NUMERIC(14,2),
    salary_currency CHAR(3),

    openings INTEGER NOT NULL DEFAULT 1,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    published_at TIMESTAMPTZ,
    closing_date DATE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_jobs_id_tenant
        UNIQUE (id, tenant_id),

    CONSTRAINT fk_jobs_tenant
        FOREIGN KEY (tenant_id)
        REFERENCES tenants (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_jobs_recruiter
        FOREIGN KEY (recruiter_id, tenant_id)
        REFERENCES recruiters (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_jobs_creator
        FOREIGN KEY (created_by_membership_id, tenant_id)
        REFERENCES tenant_memberships (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_job_employment_type
        CHECK (
            employment_type IN (
                'FULL_TIME',
                'PART_TIME',
                'CONTRACT',
                'INTERNSHIP',
                'TEMPORARY'
            )
        ),

    CONSTRAINT chk_job_workplace_type
        CHECK (
            workplace_type IN (
                'ONSITE',
                'REMOTE',
                'HYBRID'
            )
        ),

    CONSTRAINT chk_job_status
        CHECK (
            status IN (
                'DRAFT',
                'OPEN',
                'ON_HOLD',
                'CLOSED',
                'CANCELLED'
            )
        ),

    CONSTRAINT chk_job_salary
        CHECK (
            (salary_min IS NULL OR salary_min >= 0)
            AND
            (salary_max IS NULL OR salary_max >= 0)
            AND
            (
                salary_min IS NULL
                OR salary_max IS NULL
                OR salary_min <= salary_max
            )
        ),

    CONSTRAINT chk_job_salary_currency
        CHECK (
            (
                salary_min IS NULL
                AND salary_max IS NULL
            )
            OR salary_currency IS NOT NULL
        ),

    CONSTRAINT chk_job_currency_format
        CHECK (
            salary_currency IS NULL
            OR BTRIM(salary_currency) ~ '^[A-Z]{3}$'
        ),

    CONSTRAINT chk_job_openings
        CHECK (openings > 0),

    CONSTRAINT chk_job_closing_date
        CHECK (
            closing_date IS NULL
            OR published_at IS NULL
            OR closing_date >= published_at::date
        )
);


CREATE INDEX idx_jobs_tenant_status
    ON jobs (tenant_id, status);

CREATE INDEX idx_jobs_tenant_created
    ON jobs (tenant_id, created_at DESC);

CREATE INDEX idx_jobs_recruiter
    ON jobs (tenant_id, recruiter_id)
    WHERE recruiter_id IS NOT NULL;

CREATE INDEX idx_jobs_created_by
    ON jobs (created_by_membership_id, tenant_id);


-- =========================================================
-- 4. APPLICATIONS
-- Connects candidates and jobs within the same tenant.
-- A candidate cannot apply to the same job twice.
-- =========================================================

CREATE TABLE applications (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,

    candidate_id UUID NOT NULL,
    job_id UUID NOT NULL,

    created_by_membership_id UUID,

    status VARCHAR(30) NOT NULL DEFAULT 'APPLIED',

    source VARCHAR(50),
    cover_letter TEXT,
    notes TEXT,

    applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_applications_id_tenant
        UNIQUE (id, tenant_id),

    CONSTRAINT uk_application_candidate_job
        UNIQUE (tenant_id, candidate_id, job_id),

    CONSTRAINT fk_applications_tenant
        FOREIGN KEY (tenant_id)
        REFERENCES tenants (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_applications_candidate
        FOREIGN KEY (candidate_id, tenant_id)
        REFERENCES candidates (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_applications_job
        FOREIGN KEY (job_id, tenant_id)
        REFERENCES jobs (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_applications_creator
        FOREIGN KEY (created_by_membership_id, tenant_id)
        REFERENCES tenant_memberships (id, tenant_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_application_status
        CHECK (
            status IN (
                'APPLIED',
                'SCREENING',
                'SHORTLISTED',
                'INTERVIEW',
                'OFFERED',
                'HIRED',
                'REJECTED',
                'WITHDRAWN'
            )
        )
);


CREATE INDEX idx_applications_tenant_status
    ON applications (tenant_id, status);

CREATE INDEX idx_applications_job_status
    ON applications (tenant_id, job_id, status);

CREATE INDEX idx_applications_candidate
    ON applications (
        tenant_id,
        candidate_id,
        applied_at DESC
    );

CREATE INDEX idx_applications_created_by
    ON applications (created_by_membership_id, tenant_id)
    WHERE created_by_membership_id IS NOT NULL;


-- =========================================================
-- END OF V2 MIGRATION
-- =========================================================
