-- =====================================================================
--  DEMO DATA ONLY  -  FOR LOCAL TESTING AND PROJECT DEMONSTRATION
--  Do NOT load this file into a real/production database.
--  These accounts use publicly documented passwords.
--
--  Demo accounts (password in brackets):
--    Administrator : demo_admin     [DemoAdmin@123]
--    Warden        : demo_warden    [DemoWarden@123]
--    Security      : demo_security  [DemoSecurity@123]
--    Student       : 21CS001        [DemoStudent@123]
--    Student       : 21CS002        [DemoStudent@123]
--
--  Production setup: do not use this file. Use the one-time /setup page
--  (see docs/setup_guide.md) to create the first real administrator.
-- =====================================================================
USE hostel_outpass_db;

INSERT INTO administrators (username, full_name, email, phone, password_hash) VALUES
 ('demo_admin','Demo Administrator','demo.admin@example.edu','9000000001','pbkdf2_sha256$310000$KdKAVY4P0XNWSsgVD8ttlw==$MyvTij7mqjELKxSkuhg/I9EOI4la8Mr7yBiOQ0bj1Jw=');

INSERT INTO wardens (username, full_name, email, phone, password_hash) VALUES
 ('demo_warden','Demo Warden','demo.warden@example.edu','9000000002','pbkdf2_sha256$310000$OyQpT0qXe54CVOXoVWMEtQ==$HNSv0/RQFzqTxyAZ4d52kvTWyjqnjPyWWwX+ctEBGH4=');

INSERT INTO security_staff (username, full_name, email, phone, password_hash) VALUES
 ('demo_security','Demo Security Guard','demo.security@example.edu','9000000003','pbkdf2_sha256$310000$ODhAZEeHFeqBPsGxxu7MAQ==$khpXUnYwVTnEIvRWDJyxU6kgxZnZf7TMGMRjoESBIWg=');

INSERT INTO students (register_no, full_name, department, year_of_study, email, phone, password_hash) VALUES
 ('21CS001','Demo Student One','Computer Science and Engineering',4,'student1@example.edu','9000000011','pbkdf2_sha256$310000$6jrSDfNGqJLF2wlPml5FDw==$5dhuNe31/ol/c0uo76xUOSIdfcGqGfe8lvtClXpO/PA='),
 ('21CS002','Demo Student Two','Computer Science and Engineering',4,'student2@example.edu','9000000012','pbkdf2_sha256$310000$aPqk6yPuVbmzKu6eY1F1rw==$5b/RTOn0KtLpkaoAqpcxzxdmmsdo1rgKua6EG8+ZFDQ=');
