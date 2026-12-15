package com.vicky.studentportal.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "privacy_requests")
public class PrivacyRequest {

    public enum RequestType {
        ACCESS, CORRECTION, ERASURE
    }

    public enum Status {
        OPEN, IN_PROGRESS, COMPLETED, DECLINED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 20)
    private RequestType requestType;

    @Column(nullable = false, length = 1000)
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.OPEN;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "response_message", length = 1000)
    private String responseMessage;

    protected PrivacyRequest() {
        // Required by JPA.
    }

    public PrivacyRequest(
            Long accountId,
            RequestType requestType,
            String details) {
        this.accountId = accountId;
        this.requestType = requestType;
        this.details = details;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public RequestType getRequestType() {
        return requestType;
    }

    public String getDetails() {
        return details;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public String getResponseMessage() {
        return responseMessage;
    }

    public void updateReview(Status newStatus, String response) {
        if (status == Status.COMPLETED || status == Status.DECLINED) {
            throw new IllegalStateException(
                    "This request has already been closed");
        }

        if (newStatus == null || newStatus == Status.OPEN) {
            throw new IllegalArgumentException(
                    "Choose IN_PROGRESS, COMPLETED, or DECLINED");
        }

        String message = response == null ? "" : response.trim();

        if (message.isEmpty() || message.length() > 1000) {
            throw new IllegalArgumentException(
                    "Enter a response between 1 and 1000 characters");
        }

        this.status = newStatus;
        this.responseMessage = message;
        this.resolvedAt =
                newStatus == Status.COMPLETED || newStatus == Status.DECLINED
                        ? LocalDateTime.now(ZoneOffset.UTC)
                        : null;
    }
}