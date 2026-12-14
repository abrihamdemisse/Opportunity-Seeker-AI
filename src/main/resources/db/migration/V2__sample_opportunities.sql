-- Sample fallback records. These are NOT live search results and are labelled SAMPLE in the API and UI
-- (SRS section 12). They let the workflow be demonstrated without external provider keys.

INSERT INTO skills (name, normalized_name) VALUES
    ('Java', 'java'), ('Spring Boot', 'spring boot'), ('SQL', 'sql'), ('JavaScript', 'javascript'),
    ('Python', 'python'), ('Data Analysis', 'data analysis'), ('Communication', 'communication'),
    ('Project Management', 'project management'), ('Public Health', 'public health'), ('Graphic Design', 'graphic design');

INSERT INTO interests (name) VALUES
    ('Software Engineering'), ('Public Health'), ('Climate'), ('Entrepreneurship'), ('Education'), ('Data Science');

INSERT INTO opportunities
    (canonical_url, title, organization_name, opportunity_type, description, location, mode, deadline,
     application_url, eligibility_summary, education_level, field_of_study, min_years_experience,
     experience_level, weekly_hours, status, data_origin)
VALUES
    ('https://example.org/opportunities/sample-java-internship',
     'Sample: Junior Java Backend Internship',
     'Sample TechNova (demo record)',
     'INTERNSHIP',
     'This is a SAMPLE record used to demonstrate the workflow. The intern works with a Spring Boot team on REST services, writes tests and learns code review practice.',
     'Addis Ababa, Ethiopia',
     'HYBRID',
     CURRENT_DATE + 21,
     'https://example.org/opportunities/sample-java-internship/apply',
     'Open to final-year students or recent graduates in computer science with Java coursework. Must be available 20 hours per week.',
     'BACHELORS', 'Computer Science', 0, 'ENTRY', 20, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-masters-scholarship',
     'Sample: Master''s Scholarship in Data Science',
     'Sample Horizon Foundation (demo record)',
     'SCHOLARSHIP',
     'This is a SAMPLE record. A partial tuition scholarship for a master''s degree in data science, including a mentor and a monthly stipend for the first year.',
     'Remote',
     'REMOTE',
     CURRENT_DATE + 45,
     'https://example.org/opportunities/sample-masters-scholarship/apply',
     'Applicants must hold a bachelor''s degree and show strong quantitative coursework. Field of study must be data science, statistics or computer science.',
     'BACHELORS', 'Data Science', 0, 'ENTRY', NULL, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-public-health-fellowship',
     'Sample: Community Public Health Fellowship',
     'Sample HealthBridge (demo record)',
     'FELLOWSHIP',
     'This is a SAMPLE record. A 12-month fellowship for early-career public health practitioners to design community outreach programs in rural districts.',
     'Amhara, Ethiopia',
     'ONSITE',
     CURRENT_DATE + 12,
     'https://example.org/opportunities/sample-public-health-fellowship/apply',
     'Applicants must have a public health background and at least two years of field experience.',
     'BACHELORS', 'Public Health', 2, 'JUNIOR', 40, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-hackathon',
     'Sample: Climate Data Hackathon',
     'Sample GreenLab (demo record)',
     'HACKATHON',
     'This is a SAMPLE record. A 48-hour hackathon for teams that build tools from open climate data. Teams of two to four people.',
     'Addis Ababa, Ethiopia',
     'ONSITE',
     CURRENT_DATE + 30,
     'https://example.org/opportunities/sample-hackathon/apply',
     'Open to all students and graduates. No minimum experience is stated.',
     NULL, NULL, NULL, 'NONE', NULL, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-python-job',
     'Sample: Junior Python Data Analyst',
     'Sample Insight Works (demo record)',
     'JOB',
     'This is a SAMPLE record. A junior analyst role that builds reporting pipelines in Python and SQL for a small analytics team.',
     'Nairobi, Kenya',
     'REMOTE',
     CURRENT_DATE + 60,
     'https://example.org/opportunities/sample-python-job/apply',
     'Applicants must have at least one year of experience with Python and SQL. A degree is preferred but not mandatory.',
     'BACHELORS', 'Statistics', 1, 'JUNIOR', 40, 'ACTIVE', 'SAMPLE'),

    ('https://example.org/opportunities/sample-design-training',
     'Sample: Graphic Design Training Program',
     'Sample Creators Hub (demo record)',
     'TRAINING',
     'This is a SAMPLE record. An eight-week evening training program on brand and product design with a portfolio review at the end.',
     'Bahir Dar, Ethiopia',
     'HYBRID',
     CURRENT_DATE + 5,
     'https://example.org/opportunities/sample-design-training/apply',
     'No formal education requirement is stated. A portfolio is requested.',
     NULL, 'Graphic Design', NULL, 'NONE', 8, 'ACTIVE', 'SAMPLE');

INSERT INTO opportunity_sources (opportunity_id, source_url, source_name, snippet, access_status, extraction_status)
SELECT id, canonical_url, 'Sample data (offline demo)', 'Sample record created for demonstration. No live page was retrieved.',
       'UNKNOWN', 'PARTIAL'
FROM opportunities
WHERE data_origin = 'SAMPLE';

INSERT INTO opportunity_skills (opportunity_id, skill_id, requirement_level)
SELECT o.id, s.id, v.level
FROM (VALUES
    ('sample-java-internship', 'java', 'REQUIRED'),
    ('sample-java-internship', 'spring boot', 'PREFERRED'),
    ('sample-java-internship', 'sql', 'REQUIRED'),
    ('sample-masters-scholarship', 'python', 'PREFERRED'),
    ('sample-masters-scholarship', 'data analysis', 'REQUIRED'),
    ('sample-public-health-fellowship', 'public health', 'REQUIRED'),
    ('sample-public-health-fellowship', 'communication', 'PREFERRED'),
    ('sample-python-job', 'python', 'REQUIRED'),
    ('sample-python-job', 'sql', 'REQUIRED'),
    ('sample-design-training', 'graphic design', 'REQUIRED')
) AS v (slug, skill, level)
JOIN opportunities o ON o.canonical_url = 'https://example.org/opportunities/' || v.slug
JOIN skills s ON s.normalized_name = v.skill;

INSERT INTO opportunity_requirements (opportunity_id, requirement_text, requirement_type, is_mandatory, verification_status)
SELECT o.id, v.requirement_text, v.requirement_type, v.is_mandatory, 'NEEDS_VERIFICATION'
FROM (VALUES
    ('sample-java-internship', 'Open to final-year students or recent graduates in computer science.', 'EDUCATION', TRUE),
    ('sample-java-internship', 'Must be available 20 hours per week.', 'AVAILABILITY', TRUE),
    ('sample-masters-scholarship', 'Applicants must hold a bachelor''s degree.', 'EDUCATION', TRUE),
    ('sample-public-health-fellowship', 'At least two years of field experience in public health.', 'EXPERIENCE', TRUE),
    ('sample-python-job', 'At least one year of experience with Python and SQL.', 'EXPERIENCE', TRUE),
    ('sample-hackathon', 'Open to students and graduates.', 'EDUCATION', FALSE)
) AS v (slug, requirement_text, requirement_type, is_mandatory)
JOIN opportunities o ON o.canonical_url = 'https://example.org/opportunities/' || v.slug;
