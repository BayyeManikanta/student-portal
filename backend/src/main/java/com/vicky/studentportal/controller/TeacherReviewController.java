package com.vicky.studentportal.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.AdmissionApplication;
import com.vicky.studentportal.model.ApplicationRemark;
import com.vicky.studentportal.repo.AdmissionApplicationRepo;
import com.vicky.studentportal.repo.ApplicationRemarkRepo;

@RestController
@RequestMapping("/admissions/review")
public class TeacherReviewController {

    private final AdmissionApplicationRepo applications;
    private final ApplicationRemarkRepo remarks;

    public TeacherReviewController(
            AdmissionApplicationRepo applications,
            ApplicationRemarkRepo remarks) {
        this.applications = applications;
        this.remarks = remarks;
    }

    public record ReviewItem(Long applicationId, String fullName, String department) {}

    public record RemarkRequest(String comment) {}

    public record RemarkResponse(
            Long id, String teacherEmail, String comment, Instant createdAt) {}

    @GetMapping
    public List<ReviewItem> getReviewQueue() {
        return applications
            .findByStatusOrderByIdDesc(AdmissionApplication.Status.SUBMITTED)
            .stream()
            .map(application -> new ReviewItem(
                application.getId(),
                application.getFullName(),
                application.getDepartment()
            ))
            .toList();
    }

    @GetMapping("/{applicationId}/remarks")
    public List<RemarkResponse> getRemarks(@PathVariable Long applicationId) {
        findApplication(applicationId);

        return remarks.findByApplication_IdOrderByIdDesc(applicationId)
            .stream()
            .map(TeacherReviewController::toResponse)
            .toList();
    }

    @PostMapping("/{applicationId}/remarks")
    @ResponseStatus(HttpStatus.CREATED)
    public RemarkResponse addRemark(
            @PathVariable Long applicationId,
            @RequestBody RemarkRequest request,
            Authentication authentication) {
        AdmissionApplication application = findApplication(applicationId);

        if (application.getStatus() != AdmissionApplication.Status.SUBMITTED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Only submitted applications are open for review"
            );
        }

        String comment = request.comment() == null ? "" : request.comment().strip();
        if (comment.isEmpty() || comment.length() > 1000) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a remark between 1 and 1000 characters"
            );
        }

        ApplicationRemark remark = new ApplicationRemark(
            application, authentication.getName(), comment
        );

        return toResponse(remarks.save(remark));
    }
    public record DecisionRequest(String status) {}

    public record DecisionResponse(
            Long applicationId,
            AdmissionApplication.Status status) {}

    @PostMapping("/{applicationId}/decision")
    public DecisionResponse decideApplication(
            @PathVariable("applicationId") Long applicationId,
            @RequestBody DecisionRequest request) {

        String status = request.status();

        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Choose APPROVED or REJECTED"
            );
        }

        AdmissionApplication.Status decision =
            AdmissionApplication.Status.valueOf(status);

        int updated = applications.decideSubmittedApplication(
            applicationId,
            decision,
            AdmissionApplication.Status.SUBMITTED
        );

        if (updated == 0) {
            findApplication(applicationId);

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This application has already been decided or cancelled"
            );
        }

        return new DecisionResponse(applicationId, decision);
    }

    private AdmissionApplication findApplication(Long applicationId) {
        return applications.findById(applicationId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Application not found"
            ));
    }

    private static RemarkResponse toResponse(ApplicationRemark remark) {
        return new RemarkResponse(
            remark.getId(),
            remark.getTeacherEmail(),
            remark.getComment(),
            remark.getCreatedAt()
        );
    }
}