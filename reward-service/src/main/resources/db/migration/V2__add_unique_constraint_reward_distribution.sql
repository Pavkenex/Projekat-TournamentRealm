-- Add unique constraint to prevent duplicate distributions for the same reward
-- This enforces at DB-level that a reward can only be distributed once
ALTER TABLE reward_distribution ADD CONSTRAINT uk_reward_distribution_reward_id UNIQUE (reward_id);
