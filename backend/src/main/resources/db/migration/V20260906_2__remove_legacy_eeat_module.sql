-- Remove the retired standalone E-E-A-T assessment module.

DELETE FROM quota_warning_record
WHERE resource_type = 'EEAT_ASSESSMENT';

DELETE FROM usage_quota
WHERE resource_type = 'EEAT_ASSESSMENT';

DELETE FROM plan_quota
WHERE resource_type = 'EEAT_ASSESSMENT';

DROP TABLE IF EXISTS eeat_suggestion;
DROP TABLE IF EXISTS eeat_assessment;

ALTER TABLE subscription_plan
    DROP COLUMN IF EXISTS eeat_assessment_quota;
