package com.vicky.studentportal.controller;

import java.io.IOException;
import java.util.Set;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.vicky.studentportal.repo.StudentAccountRepo;
import com.vicky.studentportal.service.AutomatedAdmissionReview;

@RestController
@RequestMapping("/admissions")
public class AdmissionDocumentController {
    private final AutomatedAdmissionReview review;
    private final StudentAccountRepo accounts;
    public AdmissionDocumentController(AutomatedAdmissionReview review, StudentAccountRepo accounts) {
        this.review = review; this.accounts = accounts;
    }
    @PostMapping(path = "/{applicationId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@PathVariable Long applicationId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "CLASS_10_MARKS_MEMO") String documentType,
            Authentication authentication) {
        return process(applicationId, file, documentType, authentication, false);
    }
    @PostMapping(path = "/{applicationId}/documents/replace", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> replace(@PathVariable Long applicationId, @RequestParam("file") MultipartFile file,
            @RequestParam String documentType, Authentication authentication) {
        return process(applicationId, file, documentType, authentication, true);
    }
    private ResponseEntity<?> process(Long id, MultipartFile file, String type, Authentication auth, boolean replace) {
        if (auth == null || !auth.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        Long accountId = accounts.findByEmail(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)).getId();
        var app = review.owned(id, accountId);
        if (!app.isEditable()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Application is already decided");
        if (!Set.of("CLASS_10_MARKS_MEMO", "QUALIFYING_MARKS_MEMO").contains(type))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a supported memo category");
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a nonempty file");
        if (file.getSize() > 5L * 1024 * 1024) throw new ResponseStatusException(HttpStatus.valueOf(413), "File must be at most 5 MB");
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).strip();
        if (filename.isEmpty() || filename.length() > 255 || filename.contains(":") || filename.codePoints().anyMatch(Character::isISOControl))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filename");
        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read file"); }
        String contentType = detectContentType(bytes);
        var assessment = review.inspect(app, type, bytes, contentType);
        var outcome = review.store(id, accountId, type, filename, contentType, bytes, assessment, replace);
        if (!outcome.accepted()) {
            String message = String.join(" ", outcome.assessment().reasons());
            return ResponseEntity.status("UNAVAILABLE".equals(outcome.assessment().verdict()) ? 503 : 422)
                    .body(new UploadFailure(message, outcome.assessment().verdict(), outcome.review()));
        }
        return ResponseEntity.status(replace ? 200 : 201).body(outcome);
    }
    public record UploadFailure(String message, String code, AutomatedAdmissionReview.Report review) {}
    static String detectContentType(byte[] bytes) {
        if (startsWith(bytes, '%', 'P', 'D', 'F', '-')) return MediaType.APPLICATION_PDF_VALUE;
        if (startsWith(bytes, 0xff, 0xd8, 0xff)) return MediaType.IMAGE_JPEG_VALUE;
        if (startsWith(bytes, 0x89, 'P', 'N', 'G', 13, 10, 26, 10)) return MediaType.IMAGE_PNG_VALUE;
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Upload a PDF, JPEG, or PNG");
    }
    private static boolean startsWith(byte[] bytes, int... signature) {
        if (bytes.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++) if (Byte.toUnsignedInt(bytes[i]) != signature[i]) return false;
        return true;
    }
}
