-- Preferred opportunity types for individual profiles (supports the "Opportunity type" matching criterion,
-- SRS section 9.2). Mirrors organization_preferred_categories.

CREATE TABLE individual_preferred_categories (
    individual_profile_id BIGINT NOT NULL REFERENCES individual_profiles (id) ON DELETE CASCADE,
    opportunity_type      VARCHAR(40) NOT NULL,
    PRIMARY KEY (individual_profile_id, opportunity_type)
);
