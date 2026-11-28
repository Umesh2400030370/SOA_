-- ============================================================================
-- V9__add_otp_and_unique_constraints.sql (draft migration)
-- Adds OTP verification table and enforces unique contacts.
-- ============================================================================

-- 1. OTP verifications table – matches OtpVerification.java entity
CREATE TABLE IF NOT EXISTS otp_verifications (
    id BIGSERIAL PRIMARY KEY,
    identifier VARCHAR(255) NOT NULL UNIQUE, -- email or phone used for OTP
    otp_hash VARCHAR(255) NOT NULL,        -- BCrypt hash of the generated OTP
    expiry TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pending_payload TEXT NOT NULL          -- JSON payload of RegisterRequest (hashed password only)
);

-- 2. Add verification flags to users table
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS phone_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- 3. Unique indexes with normalization for email and Indian phone numbers (exclude null/blank)
-- Email uniqueness using lower‑cased trimmed value
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_norm ON users ((LOWER(TRIM(email))))
    WHERE email IS NOT NULL AND TRIM(email) <> '';

-- Phone uniqueness for Indian numbers (normalize various formats)
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_phone_norm ON users (
    (
        CASE
            -- Remove all non‑digit characters
            WHEN regexp_replace(phone_number, '\\D', '', 'g') ~ '^\\d+$' THEN
                CASE
                    -- Already 10‑digit number
                    WHEN length(regexp_replace(phone_number, '\\D', '', 'g')) = 10 THEN regexp_replace(phone_number, '\\D', '', 'g')
                    -- Leading 0 (e.g., 09876543210) -> strip it
                    WHEN length(regexp_replace(phone_number, '\\D', '', 'g')) = 11 AND left(regexp_replace(phone_number, '\\D', '', 'g'),1) = '0' THEN substr(regexp_replace(phone_number, '\\D', '', 'g'),2)
                    -- Leading +91 or 91 (e.g., +919876543210 or 919876543210) -> strip country code
                    WHEN length(regexp_replace(phone_number, '\\D', '', 'g')) = 12 AND left(regexp_replace(phone_number, '\\D', '', 'g'),2) = '91' THEN substr(regexp_replace(phone_number, '\\D', '', 'g'),3)
                    -- Leading 091 (e.g., 0919876543210) -> strip leading 0 and country code
                    WHEN length(regexp_replace(phone_number, '\\D', '', 'g')) = 13 AND left(regexp_replace(phone_number, '\\D', '', 'g'),3) = '091' THEN substr(regexp_replace(phone_number, '\\D', '', 'g'),4)
                    ELSE regexp_replace(phone_number, '\\D', '', 'g') -- fallback: keep cleaned digits
                END
            ELSE NULL
        END
    )
) WHERE phone_number IS NOT NULL AND TRIM(phone_number) <> '';

-- End of V9 draft migration