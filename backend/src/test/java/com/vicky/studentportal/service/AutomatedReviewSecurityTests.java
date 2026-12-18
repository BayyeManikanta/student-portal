package com.vicky.studentportal.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.vicky.studentportal.model.*;
import com.vicky.studentportal.repo.*;

class AutomatedReviewSecurityTests {
    private final AdmissionApplicationRepo apps = mock(AdmissionApplicationRepo.class);
    private final AdmissionDocumentRepo docs = mock(AdmissionDocumentRepo.class);
    private final DocumentVerificationRepo verifications = mock(DocumentVerificationRepo.class);
    private final AutomatedAdmissionReview review = new AutomatedAdmissionReview(apps, docs, verifications,
            mock(LocalMemoReader.class), new AdmissionPolicy(true, new BigDecimal("50"), new BigDecimal("50"), "test"), true);

    @Test void anotherStudentCannotReadReport() {
        var application = new AdmissionApplication("Demo", "demo@example.com", "CSE");
        application.assignToAccount(1L);
        when(apps.findById(10L)).thenReturn(Optional.of(application));
        var failure = assertThrows(ResponseStatusException.class, () -> review.current(10L, 2L));
        assertEquals(404, failure.getStatusCode().value());
        verifyNoInteractions(docs, verifications);
    }

    @Test void anotherStudentCannotReplaceDocument() {
        var application = new AdmissionApplication("Demo", "demo@example.com", "CSE");
        application.assignToAccount(1L);
        when(apps.findForUpdate(10L)).thenReturn(Optional.of(application));
        assertThrows(ResponseStatusException.class, () -> review.store(10L, 2L, "CLASS_10_MARKS_MEMO",
                "memo.png", "image/png", new byte[]{1}, MemoAssessment.unavailable(), true));
        verifyNoInteractions(docs, verifications);
    }
}
