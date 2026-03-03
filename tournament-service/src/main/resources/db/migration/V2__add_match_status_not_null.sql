-- Add NOT NULL constraint to match status column with default value
-- First, update any existing NULL values to SCHEDULED
UPDATE `match` SET status = 'SCHEDULED' WHERE status IS NULL;

-- Then add NOT NULL constraint with DEFAULT
ALTER TABLE `match` MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED';
