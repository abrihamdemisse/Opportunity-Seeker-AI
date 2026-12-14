-- Store sample education levels in the same human-readable form that AI extraction produces,
-- so the match explanation reads naturally.

UPDATE opportunities
SET education_level = 'Bachelor''s degree'
WHERE data_origin = 'SAMPLE' AND education_level IN ('BACHELORS', 'BACHELOR');

UPDATE opportunities
SET education_level = 'Master''s degree'
WHERE data_origin = 'SAMPLE' AND education_level IN ('MASTERS', 'MASTER');

UPDATE opportunities
SET education_level = 'Doctorate'
WHERE data_origin = 'SAMPLE' AND education_level IN ('PHD', 'DOCTORATE');
