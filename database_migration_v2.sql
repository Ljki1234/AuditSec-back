-- Database Migration Script v2
-- Fix for LoginAttempt table schema mismatch

-- First, let's check if the email field exists and has data
-- If it exists but is empty, we can populate it from the users table

-- Update existing login_attempts records to have proper email values
-- This assumes that user_id is properly set and we can join with users table
UPDATE login_attempts la 
JOIN users u ON la.user_id = u.id 
SET la.email = u.email 
WHERE la.email IS NULL OR la.email = '';

-- If the email field doesn't exist, add it
-- (This should not be needed if the field already exists, but just in case)
-- ALTER TABLE login_attempts ADD COLUMN IF NOT EXISTS email VARCHAR(255) NOT NULL DEFAULT '';

-- Make sure all required fields are properly set
ALTER TABLE login_attempts MODIFY COLUMN user_id BIGINT NOT NULL;
ALTER TABLE login_attempts MODIFY COLUMN ip_address VARCHAR(255) NOT NULL;
ALTER TABLE login_attempts MODIFY COLUMN attempt_time DATETIME NOT NULL;
ALTER TABLE login_attempts MODIFY COLUMN success BIT NOT NULL;

-- Add indexes for better performance
CREATE INDEX IF NOT EXISTS idx_login_attempts_user_id ON login_attempts(user_id);
CREATE INDEX IF NOT EXISTS idx_login_attempts_email ON login_attempts(email);
CREATE INDEX IF NOT EXISTS idx_login_attempts_attempt_time ON login_attempts(attempt_time);
CREATE INDEX IF NOT EXISTS idx_login_attempts_success ON login_attempts(success);

-- Verify the table structure
-- DESCRIBE login_attempts;
