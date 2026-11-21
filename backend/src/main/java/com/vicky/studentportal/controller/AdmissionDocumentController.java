package com.vicky.studentportal.controller;

import java.io.IOException;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.AdmissionDocument;
import com.vicky.studentportal.model.StudentAccount;
import com.vicky.studentportal.repo.AdmissionApplicationRepo;
import com.vicky.studentportal.repo.AdmissionDocumentRepo;
import com.vicky.studentportal.repo.StudentAccountRepo;

@RestController
@RequestMapping("/admissions")
public class AdmissionDocumentController {

    private static final Set<String> DOCUMENT_TYPES = Set.of(
        "CLASS_10_MARKS_MEMO", "QUALIFYING_MARKS_MEMO"
    );
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private final AdmissionApplicationRepo applications;
    private final AdmissionDocumentRepo documents;
    private final StudentAccountRepo accounts;

    public AdmissionDocumentController(
            AdmissionApplicationRepo applications,
            AdmissionDocumentRepo documents,
            StudentAccountRepo accounts) {
        this.applications = applications;
        this.documents = documents;
        this.accounts = accounts;
    }

    @PostMapping(
        path = "/{applicationId}/documents",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public UploadResponse upload(
            @PathVariable("applicationId") Long applicationId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "documentType", defaultValue = "CLASS_10_MARKS_MEMO")
            String documentType,
            Authentication authentication) {

        if (authentication == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Sign in as a student"
            );
        }

        StudentAccount account = accounts.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Student account not found"
            ));

        if (!applications.existsByIdAndAccountId(applicationId, account.getId())) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Application not found"
            );
        }

        if (!DOCUMENT_TYPES.contains(documentType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Select a supported document type"
            );
        }

        if (file.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Select a file to upload"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                HttpStatus.PAYLOAD_TOO_LARGE, "File must be 5 MB or smaller"
            );
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Could not read the uploaded file", exception
            );
        }

        String originalFilename = file.getOriginalFilename();
        String filename = originalFilename == null
            ? "" : originalFilename.replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).strip();

        if (filename.isEmpty() || filename.length() > 255
                || filename.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Use a valid filename"
            );
        }

        AdmissionDocument document = new AdmissionDocument(
            applicationId, documentType, filename, detectContentType(data), data
        );

        try {
            AdmissionDocument saved = documents.saveAndFlush(document);
            return new UploadResponse(saved.getId(), applicationId, documentType);
        } catch (DataIntegrityViolationException exception) {
            if (documents.existsByApplicationIdAndDocumentType(
                    applicationId, documentType)) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A document of this type is already uploaded for this application"
                );
            }
            throw exception;
        }
    }
    @PostMapping(
    	    path = "/{applicationId}/documents/replace",
    	    consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    	)
    	@ResponseStatus(HttpStatus.NO_CONTENT)
    	public void replaceDocument(
    	        @PathVariable("applicationId") Long applicationId,
    	        @RequestParam("file") MultipartFile file,
    	        @RequestParam("documentType") String documentType,
    	        Authentication authentication) {

    	    if (authentication == null || !authentication.isAuthenticated()) {
    	        throw new ResponseStatusException(
    	            HttpStatus.UNAUTHORIZED, "Sign in as a student"
    	        );
    	    }

    	    StudentAccount account = accounts
    	        .findByEmail(authentication.getName())
    	        .orElseThrow(() -> new ResponseStatusException(
    	            HttpStatus.UNAUTHORIZED, "Student account not found"
    	        ));

    	    if (!applications.existsByIdAndAccountId(
    	            applicationId, account.getId())) {
    	        throw new ResponseStatusException(
    	            HttpStatus.NOT_FOUND, "Application not found"
    	        );
    	    }

    	    if (!DOCUMENT_TYPES.contains(documentType)) {
    	        throw new ResponseStatusException(
    	            HttpStatus.BAD_REQUEST, "Select a supported document type"
    	        );
    	    }

    	    if (file.isEmpty()) {
    	        throw new ResponseStatusException(
    	            HttpStatus.BAD_REQUEST, "Select a file to upload"
    	        );
    	    }

    	    if (file.getSize() > MAX_FILE_SIZE) {
    	        throw new ResponseStatusException(
    	            HttpStatus.PAYLOAD_TOO_LARGE,
    	            "File must be 5 MB or smaller"
    	        );
    	    }

    	    byte[] data;

    	    try {
    	        data = file.getBytes();
    	    } catch (IOException exception) {
    	        throw new ResponseStatusException(
    	            HttpStatus.BAD_REQUEST,
    	            "Could not read the uploaded file",
    	            exception
    	        );
    	    }

    	    String originalFilename = file.getOriginalFilename();

    	    String filename = originalFilename == null
    	        ? ""
    	        : originalFilename.replace('\\', '/');

    	    filename = filename
    	        .substring(filename.lastIndexOf('/') + 1)
    	        .strip();

    	    if (filename.isEmpty()
    	            || filename.length() > 255
    	            || filename.codePoints().anyMatch(Character::isISOControl)) {
    	        throw new ResponseStatusException(
    	            HttpStatus.BAD_REQUEST, "Use a valid filename"
    	        );
    	    }

    	    String contentType = detectContentType(data);

    	    int updated = documents.replaceSubmittedDocument(
    	        applicationId,
    	        documentType,
    	        account.getId(),
    	        filename,
    	        contentType,
    	        data.length,
    	        data
    	    );

    	    if (updated == 0) {
    	        throw new ResponseStatusException(
    	            HttpStatus.CONFLICT,
    	            "The application must be pending and the document must already exist"
    	        );
    	    }
    	}
    private String detectContentType(byte[] data) {
        if (startsWith(data, '%', 'P', 'D', 'F', '-')) {
            return MediaType.APPLICATION_PDF_VALUE;
        }
        if (startsWith(data, 0xFF, 0xD8, 0xFF)) {
            return MediaType.IMAGE_JPEG_VALUE;
        }
        if (startsWith(data, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        throw new ResponseStatusException(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Upload a PDF, JPEG, or PNG file"
        );
    }

    private boolean startsWith(byte[] data, int... signature) {
        if (data.length < signature.length) {
            return false;
        }

        for (int index = 0; index < signature.length; index++) {
            if (Byte.toUnsignedInt(data[index]) != signature[index]) {
                return false;
            }
        }

        return true;
    }

    public record UploadResponse(
        Long documentId,
        Long applicationId,
        String documentType
    ) {}
}