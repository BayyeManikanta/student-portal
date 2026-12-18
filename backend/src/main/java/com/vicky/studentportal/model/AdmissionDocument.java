package com.vicky.studentportal.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "admission_documents")
public class AdmissionDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "document_type", nullable = false, length = 40)
    private String documentType;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size_bytes", nullable = false)
    private int fileSizeBytes;

    @Lob
    @Column(name = "file_data", nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] fileData;

    @Column(name = "uploaded_at", insertable = false)
    private java.time.Instant uploadedAt;

    protected AdmissionDocument() {
        // Required by JPA.
    }

    public AdmissionDocument(
            Long applicationId,
            String documentType,
            String originalFilename,
            String contentType,
            byte[] fileData) {
        this.applicationId = applicationId;
        this.documentType = documentType;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.fileData = fileData;
        this.fileSizeBytes = fileData.length;
    }

    public Long getId() {
        return id;
    }
    public void replace(String filename, String type, byte[] data) {
        originalFilename = filename; contentType = type; fileData = data; fileSizeBytes = data.length;
        uploadedAt = java.time.Instant.now();
    }
    public String getDocumentType() { return documentType; }
    public String getContentType() { return contentType; }
    public byte[] getFileData() { return fileData; }
}
