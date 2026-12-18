package com.vicky.studentportal.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.vicky.studentportal.repo.StudentAccountRepo;
import com.vicky.studentportal.service.AutomatedAdmissionReview;

@RestController
@RequestMapping("/admissions/mine/{id}/automated-review")
public class AutomatedReviewController {
    private final AutomatedAdmissionReview review;
    private final StudentAccountRepo accounts;
    public AutomatedReviewController(AutomatedAdmissionReview review, StudentAccountRepo accounts) {
        this.review = review; this.accounts = accounts;
    }
    @GetMapping
    public AutomatedAdmissionReview.Report get(@PathVariable Long id, Authentication auth) {
        return review.current(id, account(auth));
    }
    @PostMapping
    public AutomatedAdmissionReview.Report resubmit(@PathVariable Long id, Authentication auth) {
        return review.review(id, account(auth));
    }
    private Long account(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return accounts.findByEmail(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)).getId();
    }
}
