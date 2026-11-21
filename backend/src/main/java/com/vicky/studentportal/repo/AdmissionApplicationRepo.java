package com.vicky.studentportal.repo;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vicky.studentportal.model.AdmissionApplication;

public interface AdmissionApplicationRepo
        extends JpaRepository<AdmissionApplication, Long> {

    List<AdmissionApplication> findByAccountIdOrderByIdDesc(Long accountId);

    List<AdmissionApplication> findByStatusOrderByIdDesc(
            AdmissionApplication.Status status);

    long countByStatus(AdmissionApplication.Status status);
    boolean existsByIdAndAccountId(Long id, Long accountId);
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE AdmissionApplication application
        SET application.status = :decision
        WHERE application.id = :applicationId
          AND application.status = :submitted
        """)
    int decideSubmittedApplication(
            @Param("applicationId") Long applicationId,
            @Param("decision") AdmissionApplication.Status decision,
            @Param("submitted") AdmissionApplication.Status submitted);
}