-- Run ONCE on an EXISTING hostel_outpass_db created before the parent-verification feature.
-- (New installs using the current schema.sql already have these columns - do not run it there.)
-- mysql -u root -p hostel_outpass_db < database/migration_parent_verification.sql
USE hostel_outpass_db;

ALTER TABLE outpass_applications
  ADD COLUMN parent_phone       VARCHAR(20)  NULL AFTER remarks,
  ADD COLUMN parent_verified    TINYINT(1)   NOT NULL DEFAULT 0 AFTER parent_phone,
  ADD COLUMN parent_verified_by BIGINT UNSIGNED NULL AFTER parent_verified,
  ADD COLUMN parent_verified_at DATETIME     NULL AFTER parent_verified_by,
  ADD COLUMN parent_verify_note VARCHAR(200) NULL AFTER parent_verified_at,
  ADD CONSTRAINT fk_app_parent_warden FOREIGN KEY (parent_verified_by) REFERENCES wardens (id);

-- Older requests keep parent_phone = NULL; they can still be approved without a parent call.
