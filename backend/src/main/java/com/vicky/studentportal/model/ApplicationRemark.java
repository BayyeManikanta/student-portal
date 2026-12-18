package com.vicky.studentportal.model;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "application_remarks")
public class ApplicationRemark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private AdmissionApplication application;

    // Preserve the existing database column solely as historical author metadata.
    @Column(name = "teacher_email", nullable = false)
    private String authorEmail;

    @Column(nullable = false, length = 1000)
    private String comment;

    @Column(nullable = false)
    private Instant createdAt;

    protected ApplicationRemark() {
    }

    public ApplicationRemark(
            AdmissionApplication application, String authorEmail, String comment) {
        this.application = application;
        this.authorEmail = authorEmail;
        this.comment = comment;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
