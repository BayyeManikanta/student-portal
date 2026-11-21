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

    @Column(nullable = false)
    private String teacherEmail;

    @Column(nullable = false, length = 1000)
    private String comment;

    @Column(nullable = false)
    private Instant createdAt;

    protected ApplicationRemark() {
    }

    public ApplicationRemark(
            AdmissionApplication application, String teacherEmail, String comment) {
        this.application = application;
        this.teacherEmail = teacherEmail;
        this.comment = comment;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTeacherEmail() {
        return teacherEmail;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}