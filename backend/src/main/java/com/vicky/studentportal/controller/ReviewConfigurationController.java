package com.vicky.studentportal.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
public class ReviewConfigurationController {
    private final boolean automated;
    public ReviewConfigurationController(@Value("${admission.review.enabled:true}") boolean automated) {
        if (!automated) throw new IllegalArgumentException("Automated review must remain enabled: manual review has been removed");
        this.automated = automated;
    }
    public record Configuration(boolean automatedReview) {}
    @GetMapping("/admissions/review-configuration")
    public Configuration get() { return new Configuration(automated); }
}
