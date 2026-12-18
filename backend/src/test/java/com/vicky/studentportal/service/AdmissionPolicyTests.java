package com.vicky.studentportal.service;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class AdmissionPolicyTests {
    private final AdmissionPolicy policy = new AdmissionPolicy(true, new BigDecimal("50"), new BigDecimal("50"), "demo-50-v1");
    private MemoAssessment memo(String pct, String result) {
        return new MemoAssessment("VALID", List.of(), "test", false, "CLASS_10", "Demo", "Board", "123", 2024,
                pct == null ? null : new BigDecimal(pct), null, result, List.of("English", "Mathematics"));
    }
    @Test void boundaryIsInclusive() { assertEquals("APPROVED", policy.decide(List.of(), memo("50", "PASS"), memo("50", "PASS")).status()); }
    @Test void belowThresholdRejectsOnlyWithCompleteEvidence() { assertEquals("REJECTED", policy.decide(List.of(), memo("49.99", "PASS"), memo("80", "PASS")).status()); }
    @Test void mismatchPreventsFinalRejectionEvenBelowThreshold() { assertEquals("NEEDS_CORRECTION", policy.decide(List.of("name mismatch"), memo("20", "PASS"), memo("80", "PASS")).status()); }
    @Test void failRejects() { assertEquals("REJECTED", policy.decide(List.of(), memo("70", "FAIL"), memo("80", "PASS")).status()); }
    @Test void missingMemoNeverApproves() { assertEquals("NEEDS_CORRECTION", policy.decide(List.of(), null, memo("80", "PASS")).status()); }
    @Test void cgpaDoesNotInventPercentage() { assertEquals("NEEDS_CORRECTION", policy.decide(List.of(), memo(null, "PASS"), memo("80", "PASS")).status()); }
    @Test void unknownResultNeedsCorrection() { assertEquals("NEEDS_CORRECTION", policy.decide(List.of(), memo("70", null), memo("80", "PASS")).status()); }
    @Test void disablingTheOnlyDecisionWorkflowIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new AdmissionPolicy(false, new BigDecimal("50"), new BigDecimal("50"), "test"));
    }
}
