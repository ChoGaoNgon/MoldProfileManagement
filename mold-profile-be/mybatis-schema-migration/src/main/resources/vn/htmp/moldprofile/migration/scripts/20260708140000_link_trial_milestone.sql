-- // link_trial_milestone
ALTER TABLE mold_trials ADD COLUMN IF NOT EXISTS milestone_id BIGINT REFERENCES mold_milestones(id);
-- //@UNDO
ALTER TABLE mold_trials DROP COLUMN IF EXISTS milestone_id;
