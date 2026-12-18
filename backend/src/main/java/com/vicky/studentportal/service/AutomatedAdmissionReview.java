package com.vicky.studentportal.service;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.vicky.studentportal.model.*;
import com.vicky.studentportal.repo.*;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AutomatedAdmissionReview {
    private final AdmissionApplicationRepo applications;
    private final AdmissionDocumentRepo documents;
    private final DocumentVerificationRepo verifications;
    private final LocalMemoReader reader;
    private final AdmissionPolicy policy;
    private final JsonMapper json = JsonMapper.builder().build();
    private final boolean enabled;
    public AutomatedAdmissionReview(AdmissionApplicationRepo applications,
            AdmissionDocumentRepo documents, DocumentVerificationRepo verifications,
            LocalMemoReader reader, AdmissionPolicy policy,
            @Value("${admission.review.enabled:false}") boolean enabled) {
        this.applications = applications; this.documents = documents;
        this.verifications = verifications; this.reader = reader;
        this.policy = policy; this.enabled = enabled;
    }
    public boolean enabled() { return enabled; }
    public record DocumentReport(String documentType, MemoAssessment assessment, LocalDateTime reviewedAt) {}
    public record Report(String status, List<String> reasons, String policyVersion,
            LocalDateTime reviewedAt, List<DocumentReport> documents) {}
    public record UploadResult(Long documentId, Long applicationId, String documentType,
            boolean accepted, MemoAssessment assessment, Report review) {}

    public AdmissionApplication owned(Long id, Long accountId) {
        AdmissionApplication app = applications.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (!Objects.equals(app.getAccountId(), accountId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        return app;
    }
    public MemoAssessment inspect(AdmissionApplication app, String type, byte[] data, String contentType) {
        if (!enabled) return null;
        String expected = "CLASS_10_MARKS_MEMO".equals(type) ? "CLASS_10" : app.getQualifyingExam();
        if (!Set.of("CLASS_10", "INTERMEDIATE", "DIPLOMA").contains(expected == null ? "" : expected))
            return new MemoAssessment("UNCERTAIN", List.of("Choose Intermediate/Class 12 or Diploma for automated review."),
                    "ocr-rules-1", false, null, null, null, null, null, null, null, null, List.of());
        return reader.assess(data, contentType, expected);
    }
    @Transactional
    public UploadResult store(Long id, Long accountId, String type, String filename,
            String contentType, byte[] data, MemoAssessment assessment, boolean replace) {
        AdmissionApplication app = lockOwned(id, accountId);
        if (!app.isEditable()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending applications can be changed");
        var old = documents.findByApplicationIdAndDocumentType(id, type);
        if (!replace && old.isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Document already exists; use replace");
        // Replace also acts as an upsert for a previously rejected/missing memo.
        if (enabled) {
            if (assessment == null) assessment = MemoAssessment.unavailable();
            var verification = verifications.findByApplicationIdAndDocumentType(id, type)
                    .orElseGet(() -> new DocumentVerification(id, type));
            verification.record(digest(data), json.writeValueAsString(assessment));
            verifications.saveAndFlush(verification);
            if (!assessment.accepted()) {
                Report report = evaluate(app, false);
                return new UploadResult(null, id, type, false, assessment, report);
            }
        }
        Long documentId;
        if (old.isPresent()) {
            documentId = old.get().getId();
            // Use the managed entity to avoid persistence-context clearing by bulk updates.
            old.get().replace(filename, contentType, data);
            documents.flush();
        } else {
            documentId = documents.saveAndFlush(new AdmissionDocument(id, type, filename, contentType, data)).getId();
        }
        Report report = enabled ? evaluate(app, false) : null;
        return new UploadResult(documentId, id, type, true, assessment, report);
    }
    @Transactional
    public Report review(Long id, Long accountId) {
        if (!enabled) throw new ResponseStatusException(HttpStatus.CONFLICT, "Automated review is not enabled");
        AdmissionApplication app = lockOwned(id, accountId);
        if (!app.isEditable()) return report(app);
        return evaluate(app, true);
    }
    @Transactional(readOnly = true)
    public Report current(Long id, Long accountId) { return report(owned(id, accountId)); }
    public Report report(AdmissionApplication app) {
        if (app.getAutomatedReviewJson() == null)
            return new Report(app.getStatus().name(), List.of(enabled ? "Upload both memos and request review." : "Automated review disabled."), null, null, List.of());
        Report saved = json.readValue(app.getAutomatedReviewJson(), Report.class);
        return new Report(app.getStatus().name(), saved.reasons(), saved.policyVersion(), saved.reviewedAt(), saved.documents());
    }
    private Report evaluate(AdmissionApplication app, boolean finalise) {
        List<String> issues = new ArrayList<>();
        List<DocumentReport> reports = new ArrayList<>();
        Map<String, MemoAssessment> accepted = new HashMap<>();
        var files = documents.findAllByApplicationId(app.getId());
        for (String type : List.of("CLASS_10_MARKS_MEMO", "QUALIFYING_MARKS_MEMO")) {
            var v = verifications.findByApplicationIdAndDocumentType(app.getId(), type);
            var d = files.stream().filter(f -> type.equals(f.getDocumentType())).findFirst();
            if (v.isEmpty()) { issues.add(type + ": upload a memo for content verification."); continue; }
            MemoAssessment memo = json.readValue(v.get().getAssessmentJson(), MemoAssessment.class);
            reports.add(new DocumentReport(type, memo, v.get().getReviewedAt()));
            if (!memo.accepted()) { issues.add(type + ": " + String.join(" ", memo.reasons())); continue; }
            if (d.isEmpty() || !digest(d.get().getFileData()).equals(v.get().getContentSha256())) {
                issues.add(type + ": document changed or is missing; upload again."); continue;
            }
            accepted.put(type, memo);
            boolean tenth = type.equals("CLASS_10_MARKS_MEMO");
            compare(issues, type, "name", app.getFullName(), memo.name());
            compare(issues, type, "board/university", tenth ? app.getTenthBoard() : app.getEducationBoard(), memo.board());
            compare(issues, type, "roll number", tenth ? app.getTenthRollNumber() : app.getHallTicketNumber(), memo.rollNumber());
            if (!Objects.equals(tenth ? app.getTenthPassingYear() : app.getPassingYear(), memo.passingYear()))
                issues.add(type + ": passing year differs from the application.");
            if (!Objects.equals(tenth ? "CLASS_10" : app.getQualifyingExam(), memo.qualification()))
                issues.add(type + ": qualification differs from the application.");
            String gradeType = tenth ? app.getTenthGradingType() : app.getGradingType();
            BigDecimal claimed = tenth ? app.getTenthPercentage() : app.getQualifyingPercentage();
            if (!"PERCENTAGE".equals(gradeType) || claimed == null || memo.percentage() == null
                    || claimed.compareTo(memo.percentage()) != 0)
                issues.add(type + ": aggregate percentage is missing or differs; do not guess a CGPA conversion.");
        }
        if (!Boolean.TRUE.equals(app.getDeclarationAccepted()) || app.getDepartment() == null
                || app.getDateOfBirth() == null || app.getMobileNumber() == null || app.getAddressLine1() == null
                || app.getState() == null || app.getDistrict() == null || app.getCity() == null || app.getPinCode() == null)
            issues.add("Required application details are missing; correct and resubmit the form.");
        AdmissionPolicy.Decision decision = policy.decide(issues, accepted.get("CLASS_10_MARKS_MEMO"), accepted.get("QUALIFYING_MARKS_MEMO"));
        // Complete a batch of uploads before making an irreversible final decision.
        if (!finalise && !"NEEDS_CORRECTION".equals(decision.status()))
            decision = new AdmissionPolicy.Decision("SUBMITTED", List.of("Documents checked. Submit the completed application for a final eligibility decision."), decision.policyVersion());
        Report report = new Report(decision.status(), decision.reasons(), decision.policyVersion(),
                java.time.LocalDateTime.now(java.time.ZoneOffset.UTC), reports);
        app.recordAutomatedReview(decision.status(), json.writeValueAsString(report));
        applications.saveAndFlush(app);
        return report;
    }
    private static void compare(List<String> issues, String type, String field, String expected, String actual) {
        if (expected == null || actual == null || !normalise(expected).equals(normalise(actual)))
            issues.add(type + ": " + field + " could not be matched. Correct the form or upload a clearer memo.");
    }
    private static String normalise(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }
    private AdmissionApplication lockOwned(Long id, Long accountId) {
        AdmissionApplication app = applications.findForUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
        if (!Objects.equals(app.getAccountId(), accountId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        return app;
    }
    public static String digest(byte[] data) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)); }
        catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
