-- SRS FR-04: organization profiles also record needs.
ALTER TABLE organization_profiles ADD COLUMN needs TEXT;

-- SRS 2.4: organizations discover grants, partnerships, training and competitions.
-- Sample collaboration records. They are labelled SAMPLE and are NOT live search results.
INSERT INTO opportunities
    (canonical_url, title, organization_name, opportunity_type, description, location, mode, deadline,
     application_url, eligibility_summary, education_level, field_of_study, min_years_experience,
     experience_level, weekly_hours, status, data_origin)
VALUES
    ('https://example.org/opportunities/sample-stem-partnership',
     'Sample: Regional STEM Education Partnership Call',
     'Sample EduLink Network (demo record)',
     'PARTNERSHIP',
     'This is a SAMPLE record. A call for organizations to co-design a regional STEM curriculum, share teacher training resources and co-host school events.',
     'Addis Ababa, Ethiopia',
     'HYBRID',
     CURRENT_DATE + 40,
     'https://example.org/opportunities/sample-stem-partnership/apply',
     'Open to registered organizations, schools and training providers. No individual eligibility rules apply.',
     NULL, 'Education', NULL, NULL, NULL, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-youth-innovation-event',
     'Sample: National Youth Innovation Event 2026',
     'Sample Innovators Council (demo record)',
     'EVENT',
     'This is a SAMPLE record. A two-day national event for organizations to exhibit programs, run workshops and meet partners in technology and entrepreneurship.',
     'Addis Ababa, Ethiopia',
     'ONSITE',
     CURRENT_DATE + 25,
     'https://example.org/opportunities/sample-youth-innovation-event/apply',
     'Open to organizations that run youth programs. Exhibition space is limited.',
     NULL, NULL, NULL, NULL, NULL, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-community-grant',
     'Sample: Community Digital Skills Grant',
     'Sample Horizon Foundation (demo record)',
     'GRANT',
     'This is a SAMPLE record. A small grant for organizations that run digital skills training and community technology events.',
     'Remote',
     'REMOTE',
     CURRENT_DATE + 55,
     'https://example.org/opportunities/sample-community-grant/apply',
     'Open to non-profit and education organizations with an active training program.',
     NULL, NULL, NULL, NULL, NULL, 'ACTIVE', 'SAMPLE');

INSERT INTO opportunity_sources (opportunity_id, source_url, source_name, snippet, access_status, extraction_status)
SELECT id, canonical_url, 'Sample data (offline demo)', 'Sample record created for demonstration. No live page was retrieved.',
       'UNKNOWN', 'PARTIAL'
FROM opportunities
WHERE canonical_url IN (
    'https://example.org/opportunities/sample-stem-partnership',
    'https://example.org/opportunities/sample-youth-innovation-event',
    'https://example.org/opportunities/sample-community-grant');

INSERT INTO opportunity_skills (opportunity_id, skill_id, requirement_level)
SELECT o.id, s.id, v.level
FROM (VALUES
    ('sample-stem-partnership', 'project management', 'REQUIRED'),
    ('sample-stem-partnership', 'communication', 'PREFERRED'),
    ('sample-youth-innovation-event', 'communication', 'REQUIRED'),
    ('sample-community-grant', 'project management', 'PREFERRED'),
    ('sample-community-grant', 'data analysis', 'PREFERRED')
) AS v (slug, skill, level)
JOIN opportunities o ON o.canonical_url = 'https://example.org/opportunities/' || v.slug
JOIN skills s ON s.normalized_name = v.skill;
