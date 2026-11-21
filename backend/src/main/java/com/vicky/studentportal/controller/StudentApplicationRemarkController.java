package com.vicky.studentportal.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.StudentAccount;
import com.vicky.studentportal.repo.AdmissionApplicationRepo;
import com.vicky.studentportal.repo.ApplicationRemarkRepo;
import com.vicky.studentportal.repo.StudentAccountRepo;

@RestController
@RequestMapping("/admissions/mine")
public class StudentApplicationRemarkController {

    private final StudentAccountRepo accounts;
    private final AdmissionApplicationRepo applications;
    private final ApplicationRemarkRepo remarks;

    public StudentApplicationRemarkController(
            StudentAccountRepo accounts,
            AdmissionApplicationRepo applications,
            ApplicationRemarkRepo remarks) {
        this.accounts = accounts;
        this.applications = applications;
        this.remarks = remarks;
    }

    @GetMapping("/{applicationId}/remarks")
    public List<StudentRemark> getRemarks(
            @PathVariable("applicationId") Long applicationId,
            Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Sign in as a student"
            );
        }

        StudentAccount account = accounts.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Student account not found"
            ));

        if (!applications.existsByIdAndAccountId(applicationId, account.getId())) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Application not found"
            );
        }

        return remarks.findByApplication_IdOrderByIdDesc(applicationId)
            .stream()
            .map(remark -> new StudentRemark(
                remark.getId(),
                remark.getComment(),
                remark.getCreatedAt()
            ))
            .toList();
    }

    public record StudentRemark(
        Long id,
        String comment,
        Instant createdAt
    ) {}
}