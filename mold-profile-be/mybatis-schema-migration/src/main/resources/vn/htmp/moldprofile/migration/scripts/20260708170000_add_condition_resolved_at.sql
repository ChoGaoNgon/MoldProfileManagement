-- // add_condition_resolved_at
ALTER TABLE mold_trial_conditions ADD COLUMN IF NOT EXISTS resolved_at DATE;
-- //@UNDO
ALTER TABLE mold_trial_conditions DROP COLUMN IF EXISTS resolved_at;
