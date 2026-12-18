package com.vicky.studentportal.service;

import java.math.BigDecimal;
import java.util.List;

public record MemoAssessment(
        String verdict, List<String> reasons, String engineVersion,
        boolean authenticityVerified, String qualification, String name,
        String board, String rollNumber, Integer passingYear,
        BigDecimal percentage, BigDecimal cgpa, String result, List<String> subjects) {

    public static MemoAssessment unavailable() {
        return new MemoAssessment("UNAVAILABLE", List.of(
                "Document reader unavailable. Retry later; no admission decision was made."),
                "ocr-rules-1", false, null, null, null, null, null, null, null, null, List.of());
    }

    public boolean accepted() { return "VALID".equals(verdict); }
}
