-- =====================================================================
--  QR Code-Based Digital Hostel Outpass Management System
--  MySQL 8.0 schema  (database: hostel_outpass_db)
--  Run:  mysql -u root -p < database/schema.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS hostel_outpass_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE hostel_outpass_db;

-- ---------------------------------------------------------------------
-- 1. students
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS students (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  register_no    VARCHAR(20)  NOT NULL,
  full_name      VARCHAR(100) NOT NULL,
  department     VARCHAR(80)  NOT NULL,
  year_of_study  TINYINT UNSIGNED NOT NULL,
  email          VARCHAR(120) NOT NULL,
  phone          VARCHAR(20)  NOT NULL,
  photo_url      VARCHAR(255) NULL,
  password_hash  VARCHAR(255) NOT NULL,
  status         ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_students_register_no (register_no),
  UNIQUE KEY uq_students_email (email),
  CONSTRAINT chk_students_year CHECK (year_of_study BETWEEN 1 AND 6)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. wardens
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS wardens (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username       VARCHAR(40)  NOT NULL,
  full_name      VARCHAR(100) NOT NULL,
  email          VARCHAR(120) NOT NULL,
  phone          VARCHAR(20)  NOT NULL,
  password_hash  VARCHAR(255) NOT NULL,
  status         ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_wardens_username (username),
  UNIQUE KEY uq_wardens_email (email)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. administrators
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS administrators (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username       VARCHAR(40)  NOT NULL,
  full_name      VARCHAR(100) NOT NULL,
  email          VARCHAR(120) NOT NULL,
  phone          VARCHAR(20)  NOT NULL,
  password_hash  VARCHAR(255) NOT NULL,
  status         ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_admins_username (username),
  UNIQUE KEY uq_admins_email (email)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. security_staff
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS security_staff (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username       VARCHAR(40)  NOT NULL,
  full_name      VARCHAR(100) NOT NULL,
  email          VARCHAR(120) NOT NULL,
  phone          VARCHAR(20)  NOT NULL,
  password_hash  VARCHAR(255) NOT NULL,
  status         ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_security_username (username),
  UNIQUE KEY uq_security_email (email)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 5. outpass_applications
--    status lifecycle:
--      PENDING -> APPROVED | REJECTED | CANCELLED | EXPIRED
--      APPROVED -> REVOKED (before OUT) | EXPIRED (never used)
--      APPROVED -> COMPLETED (IN recorded) | OVERDUE (OUT, no IN, past return time)
--      OVERDUE  -> COMPLETED (late IN recorded)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS outpass_applications (
  id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  outpass_code          VARCHAR(24)  NOT NULL,
  student_id            BIGINT UNSIGNED NOT NULL,
  purpose               VARCHAR(200) NOT NULL,
  destination           VARCHAR(150) NOT NULL,
  departure_time        DATETIME NOT NULL,
  expected_return_time  DATETIME NOT NULL,
  remarks               VARCHAR(500) NULL,
  status                ENUM('PENDING','APPROVED','REJECTED','CANCELLED','REVOKED',
                             'EXPIRED','COMPLETED','OVERDUE') NOT NULL DEFAULT 'PENDING',
  decided_by_warden_id  BIGINT UNSIGNED NULL,
  decision_remarks      VARCHAR(500) NULL,
  decided_at            DATETIME NULL,
  actual_out_time       DATETIME NULL,
  actual_in_time        DATETIME NULL,
  returned_late         TINYINT(1) NOT NULL DEFAULT 0,
  created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_outpass_code (outpass_code),
  KEY idx_app_student (student_id, created_at),
  KEY idx_app_status_return (status, expected_return_time),
  KEY idx_app_departure (departure_time),
  CONSTRAINT fk_app_student FOREIGN KEY (student_id) REFERENCES students (id),
  CONSTRAINT fk_app_warden  FOREIGN KEY (decided_by_warden_id) REFERENCES wardens (id),
  CONSTRAINT chk_app_times  CHECK (expected_return_time > departure_time)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 6. outpass_qr_tokens  (one token per approved outpass)
--    The QR image encodes ONLY this random token, never student data.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS outpass_qr_tokens (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  outpass_id  BIGINT UNSIGNED NOT NULL,
  token       VARCHAR(64) NOT NULL,
  status      ENUM('ACTIVE','USED','REVOKED','EXPIRED') NOT NULL DEFAULT 'ACTIVE',
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at  DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_qr_outpass (outpass_id),
  UNIQUE KEY uq_qr_token (token),
  CONSTRAINT fk_qr_outpass FOREIGN KEY (outpass_id) REFERENCES outpass_applications (id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 7. gate_logs  (separate OUT and IN rows)
--    UNIQUE (outpass_id, event_type) makes a duplicate OUT or a duplicate
--    IN impossible even under concurrent scans.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS gate_logs (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  outpass_id  BIGINT UNSIGNED NOT NULL,
  student_id  BIGINT UNSIGNED NOT NULL,
  event_type  ENUM('OUT','IN') NOT NULL,
  event_time  DATETIME NOT NULL,
  security_id BIGINT UNSIGNED NOT NULL,
  is_late     TINYINT(1) NOT NULL DEFAULT 0,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_gate_outpass_event (outpass_id, event_type),
  KEY idx_gate_student_time (student_id, event_time),
  KEY idx_gate_time (event_time),
  CONSTRAINT fk_gate_outpass  FOREIGN KEY (outpass_id)  REFERENCES outpass_applications (id),
  CONSTRAINT fk_gate_student  FOREIGN KEY (student_id)  REFERENCES students (id),
  CONSTRAINT fk_gate_security FOREIGN KEY (security_id) REFERENCES security_staff (id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 8. notifications (in-app). One row per recipient so read state is private.
--    dedupe_key is UNIQUE so the same alert can never be created twice.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  recipient_role  ENUM('STUDENT','WARDEN','ADMIN','SECURITY') NOT NULL,
  recipient_id    BIGINT UNSIGNED NOT NULL,
  title           VARCHAR(150) NOT NULL,
  message         VARCHAR(500) NOT NULL,
  outpass_id      BIGINT UNSIGNED NULL,
  is_read         TINYINT(1) NOT NULL DEFAULT 0,
  dedupe_key      VARCHAR(120) NULL,
  created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_notif_dedupe (dedupe_key),
  KEY idx_notif_recipient (recipient_role, recipient_id, is_read, created_at),
  CONSTRAINT fk_notif_outpass FOREIGN KEY (outpass_id) REFERENCES outpass_applications (id)
    ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 9. audit_logs
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  actor_role  VARCHAR(20)  NOT NULL,
  actor_id    BIGINT UNSIGNED NULL,
  actor_name  VARCHAR(100) NULL,
  action      VARCHAR(60)  NOT NULL,
  entity_type VARCHAR(40)  NULL,
  entity_id   VARCHAR(40)  NULL,
  details     VARCHAR(500) NULL,
  ip_address  VARCHAR(45)  NULL,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_action_time (action, created_at),
  KEY idx_audit_actor (actor_role, actor_id),
  KEY idx_audit_time (created_at)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 10. overdue_alerts (extra table) - exactly one alert per overdue outpass
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS overdue_alerts (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  outpass_id   BIGINT UNSIGNED NOT NULL,
  student_id   BIGINT UNSIGNED NOT NULL,
  detected_at  DATETIME NOT NULL,
  resolved_at  DATETIME NULL,
  email_sent   TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_overdue_outpass (outpass_id),
  KEY idx_overdue_open (resolved_at),
  CONSTRAINT fk_overdue_outpass FOREIGN KEY (outpass_id) REFERENCES outpass_applications (id),
  CONSTRAINT fk_overdue_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB;