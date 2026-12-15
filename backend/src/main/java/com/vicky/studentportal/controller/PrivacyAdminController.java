package com.vicky.studentportal.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.PrivacyRequest;
import com.vicky.studentportal.repo.PrivacyRequestRepo;

@RestController
@RequestMapping("/api/privacy/admin")
public class PrivacyAdminController {

    private final PrivacyRequestRepo requests;

    public PrivacyAdminController(PrivacyRequestRepo requests) {
        this.requests = requests;
    }

    public record ReviewInput(
            PrivacyRequest.Status status,
            String responseMessage) {
    }

    public record ReviewResponse(
            Long id,
            Long accountId,
            PrivacyRequest.RequestType requestType,
            String details,
            PrivacyRequest.Status status,
            LocalDateTime createdAt,
            LocalDateTime resolvedAt,
            String responseMessage) {
    }

    @GetMapping("/requests")
    public List<ReviewResponse> list(
            @RequestParam(defaultValue = "0") int page,
            Authentication authentication) {

        requirePrivacyAdmin(authentication);

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater");
        }

        PageRequest pageable = PageRequest.of(
                page,
                20,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")));

        return requests.findAll(pageable)
                .getContent()
                .stream()
                .map(PrivacyAdminController::toResponse)
                .toList();
    }

    @PostMapping("/requests/{id}/review")
    @Transactional
    public ReviewResponse review(
            @PathVariable Long id,
            @RequestBody ReviewInput input,
            Authentication authentication) {

        requirePrivacyAdmin(authentication);

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid request ID");
        }

        PrivacyRequest request = requests.findForReview(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Privacy request not found"));

        try {
            request.updateReview(
                    input.status(),
                    input.responseMessage());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage());
        }

        requests.flush();

        return toResponse(request);
    }

    private void requirePrivacyAdmin(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Login required");
        }

        boolean authorised = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_PRIVACY_ADMIN".equals(
                                authority.getAuthority()));

        if (!authorised) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Privacy administrator access required");
        }
    }

    private static ReviewResponse toResponse(
            PrivacyRequest request) {

        return new ReviewResponse(
                request.getId(),
                request.getAccountId(),
                request.getRequestType(),
                request.getDetails(),
                request.getStatus(),
                request.getCreatedAt(),
                request.getResolvedAt(),
                request.getResponseMessage());
    }
}