-- Opportunity Seeker AI - initial relational schema (SRS section 8)

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(120) NOT NULL,
    account_type  VARCHAR(20)  NOT NULL CHECK (account_type IN ('INDIVIDUAL', 'ORGANIZATION', 'ADMIN')),
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE individual_profiles (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    education_level         VARCHAR(80),
    field_of_study          VARCHAR(120),
    institution             VARCHAR(160),
    graduation_year         INTEGER CHECK (graduation_year IS NULL OR graduation_year BETWEEN 1950 AND 2100),
    years_experience        INTEGER CHECK (years_experience IS NULL OR years_experience BETWEEN 0 AND 60),
    experience_level        VARCHAR(20) CHECK (experience_level IS NULL OR experience_level IN ('NONE', 'ENTRY', 'JUNIOR', 'MID', 'SENIOR')),
    career_goals            TEXT,
    preferred_location      VARCHAR(120),
    preferred_mode          VARCHAR(20) CHECK (preferred_mode IS NULL OR preferred_mode IN ('REMOTE', 'ONSITE', 'HYBRID', 'UNKNOWN')),
    available_hours_per_week INTEGER CHECK (available_hours_per_week IS NULL OR available_hours_per_week >= 0),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE organization_profiles (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    organization_name VARCHAR(160) NOT NULL,
    sector            VARCHAR(120),
    description       TEXT,
    goals             TEXT,
    website           VARCHAR(255),
    location          VARCHAR(120),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE organization_preferred_categories (
    organization_profile_id BIGINT NOT NULL REFERENCES organization_profiles (id) ON DELETE CASCADE,
    opportunity_type        VARCHAR(40) NOT NULL,
    PRIMARY KEY (organization_profile_id, opportunity_type)
);

CREATE TABLE skills (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(80) NOT NULL UNIQUE,
    normalized_name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE user_skills (
    user_id           BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    skill_id          BIGINT NOT NULL REFERENCES skills (id) ON DELETE CASCADE,
    proficiency_level VARCHAR(20) CHECK (proficiency_level IS NULL OR proficiency_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT')),
    years_experience  NUMERIC(4, 1) CHECK (years_experience IS NULL OR years_experience >= 0),
    PRIMARY KEY (user_id, skill_id)
);

CREATE TABLE interests (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE user_interests (
    user_id     BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    interest_id BIGINT NOT NULL REFERENCES interests (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, interest_id)
);

CREATE TABLE organization_capabilities (
    id                      BIGSERIAL PRIMARY KEY,
    organization_profile_id BIGINT NOT NULL REFERENCES organization_profiles (id) ON DELETE CASCADE,
    capability_name         VARCHAR(120) NOT NULL,
    description             TEXT
);

CREATE TABLE opportunities (
    id                  BIGSERIAL PRIMARY KEY,
    canonical_url       VARCHAR(1024) NOT NULL UNIQUE,
    title               VARCHAR(300) NOT NULL,
    organization_name   VARCHAR(200),
    opportunity_type    VARCHAR(40)  NOT NULL DEFAULT 'OTHER',
    description         TEXT,
    location            VARCHAR(160),
    mode                VARCHAR(20)  NOT NULL DEFAULT 'UNKNOWN',
    deadline            DATE,
    application_url     VARCHAR(1024),
    eligibility_summary TEXT,
    education_level     VARCHAR(80),
    field_of_study      VARCHAR(120),
    min_years_experience INTEGER CHECK (min_years_experience IS NULL OR min_years_experience BETWEEN 0 AND 60),
    experience_level    VARCHAR(20),
    weekly_hours        INTEGER CHECK (weekly_hours IS NULL OR weekly_hours >= 0),
    status              VARCHAR(20)  NOT NULL DEFAULT 'UNKNOWN' CHECK (status IN ('ACTIVE', 'EXPIRED', 'CLOSED', 'UNKNOWN')),
    data_origin         VARCHAR(10)  NOT NULL DEFAULT 'LIVE' CHECK (data_origin IN ('LIVE', 'SAMPLE')),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_opportunities_type ON opportunities (opportunity_type);
CREATE INDEX idx_opportunities_location ON opportunities (location);
CREATE INDEX idx_opportunities_deadline ON opportunities (deadline);
CREATE INDEX idx_opportunities_created ON opportunities (created_at DESC);

CREATE TABLE opportunity_sources (
    id                BIGSERIAL PRIMARY KEY,
    opportunity_id    BIGINT NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    source_url        TEXT NOT NULL,
    source_name       VARCHAR(200),
    snippet           TEXT,
    retrieved_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_checked_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    access_status     VARCHAR(20) NOT NULL DEFAULT 'OK'
        CHECK (access_status IN ('OK', 'PARTIAL', 'UNREACHABLE', 'BLOCKED', 'UNKNOWN')),
    extraction_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (extraction_status IN ('PENDING', 'SUCCESS', 'PARTIAL', 'FAILED', 'NEEDS_REVIEW')),
    UNIQUE (opportunity_id, source_url)
);

CREATE TABLE opportunity_skills (
    opportunity_id    BIGINT NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    skill_id          BIGINT NOT NULL REFERENCES skills (id) ON DELETE CASCADE,
    requirement_level VARCHAR(20) NOT NULL DEFAULT 'REQUIRED'
        CHECK (requirement_level IN ('REQUIRED', 'PREFERRED')),
    PRIMARY KEY (opportunity_id, skill_id)
);

CREATE TABLE opportunity_requirements (
    id                  BIGSERIAL PRIMARY KEY,
    opportunity_id      BIGINT NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    requirement_text    TEXT NOT NULL,
    requirement_type    VARCHAR(30) NOT NULL DEFAULT 'OTHER'
        CHECK (requirement_type IN ('EDUCATION', 'DEGREE_FIELD', 'EXPERIENCE', 'LOCATION', 'AVAILABILITY', 'LANGUAGE', 'WORK_AUTHORIZATION', 'OTHER')),
    is_mandatory        BOOLEAN NOT NULL DEFAULT FALSE,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'NEEDS_VERIFICATION'
        CHECK (verification_status IN ('VERIFIED', 'NEEDS_VERIFICATION'))
);

CREATE TABLE saved_opportunities (
    id                 BIGSERIAL PRIMARY KEY,
    user_id            BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    opportunity_id     BIGINT NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    application_status VARCHAR(20) NOT NULL DEFAULT 'SAVED'
        CHECK (application_status IN ('SAVED', 'INTERESTED', 'APPLIED', 'INTERVIEW', 'ACCEPTED', 'REJECTED', 'EXPIRED')),
    saved_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, opportunity_id)
);

CREATE INDEX idx_saved_user ON saved_opportunities (user_id);

CREATE TABLE application_notes (
    id                  BIGSERIAL PRIMARY KEY,
    saved_opportunity_id BIGINT NOT NULL REFERENCES saved_opportunities (id) ON DELETE CASCADE,
    note_text           TEXT NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE match_results (
    id                 BIGSERIAL PRIMARY KEY,
    user_id            BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    opportunity_id     BIGINT NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    profile_type       VARCHAR(20) NOT NULL CHECK (profile_type IN ('INDIVIDUAL', 'ORGANIZATION')),
    score              NUMERIC(5, 2) CHECK (score IS NULL OR (score >= 0 AND score <= 100)),
    match_level        VARCHAR(20) CHECK (match_level IS NULL OR match_level IN ('HIGH', 'MEDIUM', 'LOW', 'INSUFFICIENT')),
    eligibility_status VARCHAR(30) CHECK (eligibility_status IS NULL OR eligibility_status IN ('ELIGIBLE', 'NOT_ELIGIBLE', 'NEEDS_VERIFICATION')),
    explanation_json   TEXT,
    calculated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_match_user_opportunity ON match_results (user_id, opportunity_id, calculated_at DESC);

CREATE TABLE search_history (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT REFERENCES users (id) ON DELETE SET NULL,
    query_text      VARCHAR(300) NOT NULL,
    category_filter VARCHAR(40),
    location_filter VARCHAR(160),
    searched_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    result_count    INTEGER NOT NULL DEFAULT 0
);
