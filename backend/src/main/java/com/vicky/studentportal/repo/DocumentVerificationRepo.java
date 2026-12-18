package com.vicky.studentportal.repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.vicky.studentportal.model.DocumentVerification;

public interface DocumentVerificationRepo extends JpaRepository<DocumentVerification, Long> {
    Optional<DocumentVerification> findByApplicationIdAndDocumentType(Long applicationId, String type);
    List<DocumentVerification> findByApplicationIdOrderByDocumentType(Long applicationId);
}
