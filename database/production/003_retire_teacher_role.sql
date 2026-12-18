-- PRODUCTION MIGRATION: targets mydb, not student_portal_test.
-- Review the target connection and back up production before execution.
-- Apply 002 before 003; do not rerun 002 if the columns/table already exist.
USE mydb;

SET @previous_safe_updates = @@SESSION.sql_safe_updates;
SET SESSION sql_safe_updates = 0;
START TRANSACTION;
UPDATE student_accounts
SET role = 'DISABLED'
WHERE UPPER(TRIM(role)) IN ('TEACHER', 'ROLE_TEACHER');
COMMIT;
SET SESSION sql_safe_updates = @previous_safe_updates;

-- Only aggregate verification: no passwords or personal information are selected.
SELECT COUNT(*) AS remaining_teacher_accounts
FROM student_accounts
WHERE UPPER(TRIM(role)) IN ('TEACHER', 'ROLE_TEACHER');

-- Keep all account IDs, applications, document bytes and historical remarks intact.
-- No accounts are promoted to student or privacy administrator.
-- The application permits login only for STUDENT and PRIVACY_ADMIN.
-- Restart the backend to invalidate existing in-memory sessions.
