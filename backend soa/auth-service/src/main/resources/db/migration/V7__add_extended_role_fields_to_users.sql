-- ============================================================================
-- V7__add_extended_role_fields_to_users.sql (auth-service)
-- Adds role-specific profile fields to the users table
-- ============================================================================

ALTER TABLE users ADD COLUMN IF NOT EXISTS designation VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS office_location VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS responder_category VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS employee_id VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS base_location VARCHAR(255);

