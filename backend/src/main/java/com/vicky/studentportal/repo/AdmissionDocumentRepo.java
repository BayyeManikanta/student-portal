package com.vicky.studentportal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.vicky.studentportal.model.AdmissionDocument;

public interface AdmissionDocumentRepo
        extends JpaRepository<AdmissionDocument, Long> {

    List<AdmissionDocument> findAllByApplicationId(Long applicationId);
    Optional<AdmissionDocument> findByApplicationIdAndDocumentType(Long applicationId, String documentType);

    boolean existsByApplicationIdAndDocumentType(
        Long applicationId, String documentType
    );

    List<DocumentSummary> findByApplicationIdOrderByIdAsc(
        Long applicationId
    );

    Optional<DocumentDownload> findByIdAndApplicationId(
        Long id, Long applicationId
    );

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE admission_documents d
        INNER JOIN admission_applications a
            ON a.id = d.application_id
        SET d.original_filename = :filename,
            d.content_type = :contentType,
            d.file_size_bytes = :fileSize,
            d.file_data = :fileData,
            d.uploaded_at = CURRENT_TIMESTAMP
        WHERE d.application_id = :applicationId
          AND d.document_type = :documentType
          AND a.account_id = :accountId
          AND a.status IN ('SUBMITTED', 'NEEDS_CORRECTION')
        """, nativeQuery = true)
    int replaceSubmittedDocument(
        @Param("applicationId") Long applicationId,
        @Param("documentType") String documentType,
        @Param("accountId") Long accountId,
        @Param("filename") String filename,
        @Param("contentType") String contentType,
        @Param("fileSize") int fileSize,
        @Param("fileData") byte[] fileData
    );

    interface DocumentSummary {
        Long getId();
        String getDocumentType();
        String getOriginalFilename();
        String getContentType();
        int getFileSizeBytes();
    }

    interface DocumentDownload {
        String getOriginalFilename();
        String getContentType();
        byte[] getFileData();
    }
}