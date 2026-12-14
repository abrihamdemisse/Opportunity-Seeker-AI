-- Remove the demonstration sample records so live search results are not mixed with sample data.
DELETE FROM opportunity_skills
WHERE opportunity_id IN (SELECT id FROM opportunities WHERE data_origin = 'SAMPLE');

DELETE FROM opportunity_requirements
WHERE opportunity_id IN (SELECT id FROM opportunities WHERE data_origin = 'SAMPLE');

DELETE FROM opportunity_sources
WHERE opportunity_id IN (SELECT id FROM opportunities WHERE data_origin = 'SAMPLE');

DELETE FROM saved_opportunities
WHERE opportunity_id IN (SELECT id FROM opportunities WHERE data_origin = 'SAMPLE');

DELETE FROM match_results
WHERE opportunity_id IN (SELECT id FROM opportunities WHERE data_origin = 'SAMPLE');

DELETE FROM opportunities
WHERE data_origin = 'SAMPLE';