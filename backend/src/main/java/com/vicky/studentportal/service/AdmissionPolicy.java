package com.vicky.studentportal.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AdmissionPolicy {
    private final BigDecimal tenthMinimum;
    private final BigDecimal qualifyingMinimum;
    private final String version;
    public AdmissionPolicy(@Value("${admission.review.auto-approve:true}") boolean enabled,
            @Value("${admission.review.minimum-tenth:50}") BigDecimal tenthMinimum,
            @Value("${admission.review.minimum-qualifying:50}") BigDecimal qualifyingMinimum,
            @Value("${admission.review.policy-version:demo-50-v1}") String version) {
        if (tenthMinimum.signum() < 0 || tenthMinimum.compareTo(BigDecimal.valueOf(100)) > 0
                || qualifyingMinimum.signum() < 0 || qualifyingMinimum.compareTo(BigDecimal.valueOf(100)) > 0
                || version.isBlank()) throw new IllegalArgumentException("Invalid admission policy configuration");
        if (!enabled) throw new IllegalArgumentException("Automatic admission decisions must remain enabled: manual review has been removed");
        this.tenthMinimum = tenthMinimum;
        this.qualifyingMinimum = qualifyingMinimum;
        this.version = version;
    }
    public record Decision(String status, List<String> reasons, String policyVersion) {}
    public Decision decide(List<String> corrections, MemoAssessment tenth, MemoAssessment qualifying) {
        List<String> issues = new ArrayList<>(corrections);
        if (tenth == null || qualifying == null || !tenth.accepted() || !qualifying.accepted())
            issues.add("Both required memos must pass content and consistency checks.");
        for (MemoAssessment memo : new MemoAssessment[]{tenth, qualifying}) {
            if (memo == null) continue;
            if (!List.of("PASS", "FAIL").contains(memo.result() == null ? "" : memo.result()))
                issues.add("Explicit final pass/fail evidence is missing.");
            if (memo.percentage() == null || memo.percentage().signum() < 0
                    || memo.percentage().compareTo(BigDecimal.valueOf(100)) > 0)
                issues.add("A reliable aggregate percentage is required. No CGPA-to-percentage conversion is assumed.");
        }
        if (!issues.isEmpty()) return new Decision("NEEDS_CORRECTION", issues.stream().distinct().toList(), version);
        List<String> failures = new ArrayList<>();
        if (!"PASS".equals(tenth.result())) failures.add("Class 10 final result does not meet the configured PASS requirement.");
        if (!"PASS".equals(qualifying.result())) failures.add("Qualifying final result does not meet the configured PASS requirement.");
        if (tenth.percentage().compareTo(tenthMinimum) < 0) failures.add("Class 10 aggregate is below the configured minimum of " + tenthMinimum + "%.");
        if (qualifying.percentage().compareTo(qualifyingMinimum) < 0) failures.add("Qualifying aggregate is below the configured minimum of " + qualifyingMinimum + "%.");
        return failures.isEmpty()
                ? new Decision("APPROVED", List.of("Both final results are PASS and meet the configured aggregate thresholds. Content checked; issuer authenticity not verified."), version)
                : new Decision("REJECTED", failures, version);
    }
}
