-- Database Migration Script v4
-- Fix for LoginAttempt table field name mismatch: 'successful' vs 'success'

-- First, let's check the current table structure
-- DESCRIBE login_attempts;

-- Step 1: Drop the 'successful' field if it exists (since we're using 'success' in our model)
ALTER TABLE login_attempts DROP COLUMN IF EXISTS successful;

-- Step 2: Make sure the 'success' field is properly configured with a default value
ALTER TABLE login_attempts MODIFY COLUMN success BIT NOT NULL DEFAULT 0;

-- Step 3: Update any remaining NULL values in 'success' to false
UPDATE login_attempts SET success = 0 WHERE success IS NULL;

-- Step 4: Verify the table structure
-- DESCRIBE login_attempts;

-- Alternative approach if the above doesn't work:
-- If you prefer to keep the 'successful' field name instead of 'success', 
-- you can uncomment the following lines and comment out the above:

-- -- Rename 'success' to 'successful' to match existing database
-- ALTER TABLE login_attempts CHANGE COLUMN success successful BIT NOT NULL DEFAULT 0;
-- -- Then update the Java model to use 'successful' instead of 'success'
