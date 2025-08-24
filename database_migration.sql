-- Database Migration Script for Security Features
-- Run this script to update existing users with default values for new security fields

-- Update existing users to have default values for new security fields
UPDATE users 
SET 
    account_locked = false,
    failed_login_attempts = 0,
    password_reset_required = false
WHERE 
    account_locked IS NULL 
    OR failed_login_attempts IS NULL 
    OR password_reset_required IS NULL;

-- Verify the update
SELECT 
    id, 
    email, 
    account_locked, 
    failed_login_attempts, 
    password_reset_required
FROM users 
WHERE 
    account_locked IS NULL 
    OR failed_login_attempts IS NULL 
    OR password_reset_required IS NULL;

-- If no results, all users have been updated successfully
