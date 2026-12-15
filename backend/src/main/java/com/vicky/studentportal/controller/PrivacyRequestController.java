package com.vicky.studentportal.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.PrivacyRequest;
import com.vicky.studentportal.model.StudentAccount;
import com.vicky.studentportal.repo.PrivacyRequestRepo;
import com.vicky.studentportal.repo.StudentAccountRepo;

@RestController
@RequestMapping("/api/privacy/requests")
public class PrivacyRequestController {

    private final PrivacyRequestRepo requests;
    private final StudentAccountRepo accounts;

    public PrivacyRequestController(
            PrivacyRequestRepo requests,
            StudentAccountRepo accounts) {
        this.requests = requests;
        this.accounts = accounts;
    }

    public record CreateRequest(
            PrivacyRequest.RequestType requestType,
            String details) {
    }

    public record RequestResponse(
            Long id,
            PrivacyRequest.RequestType requestType,
            String details,
            PrivacyRequest.Status status,
            LocalDateTime createdAt,
            LocalDateTime resolvedAt,
            String responseMessage) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestResponse create(
            @RequestBody CreateRequest input,
            Authentication authentication) {

        StudentAccount account = currentAccount(authentication);

        if (input.requestType() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select a request type");
        }

        String details = input.details() == null
                ? ""
                : input.details().trim();

        if (details.isEmpty() || details.length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter between 1 and 1000 characters");
        }

        PrivacyRequest request = new PrivacyRequest(
                account.getId(),
                input.requestType(),
                details);

        return toResponse(requests.saveAndFlush(request));
    }

    @GetMapping("/mine")
    public List<RequestResponse> mine(
            Authentication authentication) {

        StudentAccount account = currentAccount(authentication);

        return requests
                .findByAccountIdOrderByCreatedAtDescIdDesc(account.getId())
                .stream()
                .map(PrivacyRequestController::toResponse)
                .toList();
    }

    private StudentAccount currentAccount(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                    .noneMatch(authority ->
                        authority.getAuthority().equals("ROLE_STUDENT"))) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Student login required");
        }

        String email = authentication.getName()
                .trim()
                .toLowerCase(Locale.ROOT);

        return accounts.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Account not found"));
    }

    private static RequestResponse toResponse(
            PrivacyRequest request) {

        return new RequestResponse(
                request.getId(),
                request.getRequestType(),
                request.getDetails(),
                request.getStatus(),
                request.getCreatedAt(),
                request.getResolvedAt(),
                request.getResponseMessage());
    }
}