package com.vicky.studentportal.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class DocumentRetention {
    private final JdbcTemplate jdbc;
    private final int days;
    public DocumentRetention(JdbcTemplate jdbc,
            @Value("${admission.review.document-retention-days:0}") int days) {
        if (days < 0) throw new IllegalArgumentException("Retention days must be zero (disabled) or positive");
        this.jdbc = jdbc; this.days = days;
    }
    @Scheduled(cron = "0 15 2 * * *", zone = "UTC")
    public void removeExpiredOriginals() {
        if (days == 0) return;
        // Explicit opt-in. Pending/correction documents are never deleted by this job.
        // Extracted review data, DB logs and backups need their own documented retention.
        jdbc.update("""
            DELETE FROM admission_documents
            WHERE uploaded_at < ? AND application_id IN (
                SELECT id FROM admission_applications WHERE status IN ('APPROVED','REJECTED','CANCELLED')
            )
            """, Timestamp.from(Instant.now().minus(days, ChronoUnit.DAYS)));
    }
}
