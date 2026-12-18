package com.vicky.studentportal.repo;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vicky.studentportal.model.AdmissionApplication;

public interface AdmissionApplicationRepo
        extends JpaRepository<AdmissionApplication, Long> {

    @Query(value = "SELECT * FROM admission_applications WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<AdmissionApplication> findForUpdate(@Param("id") Long id);

    List<AdmissionApplication> findByAccountIdOrderByIdDesc(Long accountId);

    List<AdmissionApplication> findByStatusOrderByIdDesc(
            AdmissionApplication.Status status);

    long countByStatus(AdmissionApplication.Status status);
    boolean existsByIdAndAccountId(Long id, Long accountId);
}