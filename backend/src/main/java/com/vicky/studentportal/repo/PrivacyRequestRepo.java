package com.vicky.studentportal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vicky.studentportal.model.PrivacyRequest;

public interface PrivacyRequestRepo
        extends JpaRepository<PrivacyRequest, Long> {

    List<PrivacyRequest> findByAccountIdOrderByCreatedAtDescIdDesc(
            Long accountId);

    @Query(
        value = """
            SELECT *
            FROM privacy_requests
            WHERE id = :id
            FOR UPDATE
            """,
        nativeQuery = true
    )
    Optional<PrivacyRequest> findForReview(@Param("id") Long id);
}