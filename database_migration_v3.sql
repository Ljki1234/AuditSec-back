-- Database Migration Script v3
-- Fix for LoginAttempt table field name mismatch: 'success' vs 'successful'

-- First, let's check the current table structure
-- DESCRIBE login_attempts;

-- If the table has both 'success' and 'successful' fields, we need to consolidate them
-- Step 1: Copy data from 'success' to 'successful' if 'successful' is empty
UPDATE login_attempts 
SET successful = success 
WHERE (successful IS NULL OR successful = 0) AND success IS NOT NULL;

-- Step 2: Drop the old 'success' field
ALTER TABLE login_attempts DROP COLUMN success;

-- Step 3: Make sure 'successful' field is properly configured
ALTER TABLE login_attempts MODIFY COLUMN successful BIT NOT NULL DEFAULT 0;

-- Step 4: Update any remaining NULL values in 'successful' to false
UPDATE login_attempts SET successful = 0 WHERE successful IS NULL;

-- Step 5: Verify the table structure
-- DESCRIBE login_attempts;

-- Alternative approach if the above doesn't work:
-- If you prefer to keep the 'success' field name instead of 'successful', 
-- you can uncomment the following lines and comment out the above:

-- -- Rename 'successful' to 'success' to match existing database
-- ALTER TABLE login_attempts CHANGE COLUMN successful success BIT NOT NULL DEFAULT 0;
-- -- Then update the Java model to use 'success' instead of 'successful'
