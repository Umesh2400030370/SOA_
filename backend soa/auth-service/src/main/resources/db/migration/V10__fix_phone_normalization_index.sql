-- ============================================================================
-- V10__fix_phone_normalization_index.sql
-- Fix phone number normalization unique index using digit‑only regex (no backslashes).
-- ============================================================================

-- 1. Drop the previous index (created by V9)
DROP INDEX IF EXISTS uq_users_phone_norm;

-- 2. Recreate a unique expression index that normalizes Indian mobile numbers.
--    • Extract only digits using regexp_replace(phone_number, '[^0-9]', '', 'g')
--    • Validate that the cleaned value contains only digits (^[0-9]+$)
--    • Normalization rules:
--        - 10‑digit numbers remain unchanged
--        - Leading 0 (e.g., 09876543210) → strip the leading 0
--        - Leading 91 (e.g., 919876543210) → strip the country code
--        - Leading +91 (e.g., +919876543210) is handled after stripping non‑digits
--        - Leading 091 (e.g., 0919876543210) → strip the leading 0 and country code
--    • For any other non‑blank value we keep the cleaned digits as a fallback so that
--      duplicates cannot bypass the constraint.
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_phone_norm ON users (
    (
        CASE
            -- Extract digits only
            WHEN regexp_replace(phone_number, '[^0-9]', '', 'g') ~ '^[0-9]+$' THEN
                CASE
                    -- Cleaned digits
                    WHEN length(regexp_replace(phone_number, '[^0-9]', '', 'g')) = 10 THEN regexp_replace(phone_number, '[^0-9]', '', 'g')
                    WHEN length(regexp_replace(phone_number, '[^0-9]', '', 'g')) = 11 AND left(regexp_replace(phone_number, '[^0-9]', '', 'g'),1) = '0' THEN substr(regexp_replace(phone_number, '[^0-9]', '', 'g'),2)
                    WHEN length(regexp_replace(phone_number, '[^0-9]', '', 'g')) = 12 AND left(regexp_replace(phone_number, '[^0-9]', '', 'g'),2) = '91' THEN substr(regexp_replace(phone_number, '[^0-9]', '', 'g'),3)
                    WHEN length(regexp_replace(phone_number, '[^0-9]', '', 'g')) = 13 AND left(regexp_replace(phone_number, '[^0-9]', '', 'g'),3) = '091' THEN substr(regexp_replace(phone_number, '[^0-9]', '', 'g'),4)
                    ELSE regexp_replace(phone_number, '[^0-9]', '', 'g') -- fallback for other formats
                END
            ELSE NULL
        END
    )
) WHERE phone_number IS NOT NULL AND TRIM(phone_number) <> '';

-- The existing email uniqueness index (uq_users_email_norm) is left untouched.

-- End of V10 migration
