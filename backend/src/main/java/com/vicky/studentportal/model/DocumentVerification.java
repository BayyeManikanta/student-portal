package com.vicky.studentportal.model;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import jakarta.persistence.*;

@Entity
@Table(name = "document_verifications", uniqueConstraints = @UniqueConstraint(
        name = "uq_verification_type", columnNames = {"application_id", "document_type"}))
public class DocumentVerification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "application_id", nullable = false) private Long applicationId;
    @Column(name = "document_type", nullable = false, length = 40) private String documentType;
    @Column(name = "content_sha256", nullable = false, length = 64) private String contentSha256;
    @Lob @Column(name = "assessment_json", nullable = false, columnDefinition = "TEXT") private String assessmentJson;
    @Column(name = "reviewed_at", nullable = false) private LocalDateTime reviewedAt;
    protected DocumentVerification() {}
    public DocumentVerification(Long applicationId, String documentType) {
        this.applicationId = applicationId;
        this.documentType = documentType;
    }
    public void record(String digest, String json) {
        contentSha256 = digest;
        assessmentJson = json;
        reviewedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
    public String getDocumentType() { return documentType; }
    public String getContentSha256() { return contentSha256; }
    public String getAssessmentJson() { return assessmentJson; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
