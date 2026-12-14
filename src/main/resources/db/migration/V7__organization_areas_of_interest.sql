-- Organization profile: areas of interest (separate from capabilities, needs and preferred categories).
CREATE TABLE organization_areas_of_interest (
    id                      BIGSERIAL PRIMARY KEY,
    organization_profile_id BIGINT NOT NULL REFERENCES organization_profiles (id) ON DELETE CASCADE,
    area_name               VARCHAR(120) NOT NULL
);

CREATE INDEX idx_org_areas_profile ON organization_areas_of_interest (organization_profile_id);
