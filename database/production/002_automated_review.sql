-- PRODUCTION MIGRATION: targets mydb, not student_portal_test.
-- Review the target connection and back up production before execution.
-- Apply 002 before 003; do not rerun 002 if the columns/table already exist.
USE mydb;

ALTER TABLE admission_applications
    MODIFY COLUMN status ENUM('APPROVED','CANCELLED','REJECTED','SUBMITTED','NEEDS_CORRECTION') NOT NULL,
    ADD COLUMN automated_review_json TEXT DEFAULT NULL,
    ADD COLUMN automated_reviewed_at DATETIME(6) DEFAULT NULL;

CREATE TABLE document_verifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    document_type VARCHAR(40) NOT NULL,
    content_sha256 VARCHAR(64) NOT NULL,
    assessment_json TEXT NOT NULL,
    reviewed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_verification_type (application_id, document_type),
    CONSTRAINT fk_verification_application FOREIGN KEY (application_id)
        REFERENCES admission_applications(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- The migration is intentionally not automatic. Run it once; inspect an existing
-- table/columns rather than dropping them if re-running reports an existing object.
