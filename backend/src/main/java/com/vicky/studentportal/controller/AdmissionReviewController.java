package com.vicky.studentportal.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.repo.AdmissionApplicationRepo;
import com.vicky.studentportal.repo.AdmissionDocumentRepo;

@RestController
@RequestMapping("/admissions/review")
public class AdmissionReviewController {

    private final AdmissionApplicationRepo applications;
    private final AdmissionDocumentRepo documents;

    public AdmissionReviewController(
            AdmissionApplicationRepo applications,
            AdmissionDocumentRepo documents) {
        this.applications = applications;
        this.documents = documents;
    }

    @GetMapping("/{applicationId}/documents")
    public List<AdmissionDocumentRepo.DocumentSummary> listDocuments(
            @PathVariable("applicationId") Long applicationId) {
        if (!applications.existsById(applicationId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Application not found"
            );
        }

        return documents.findByApplicationIdOrderByIdAsc(applicationId);
    }

    @GetMapping("/{applicationId}/documents/{documentId}")
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable("applicationId") Long applicationId,
            @PathVariable("documentId") Long documentId) {
        AdmissionDocumentRepo.DocumentDownload document = documents
            .findByIdAndApplicationId(documentId, applicationId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Document not found for this application"
            ));

        ContentDisposition disposition = ContentDisposition.attachment()
            .filename(document.getOriginalFilename(), StandardCharsets.UTF_8)
            .build();

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType(document.getContentType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .body(document.getFileData());
    }
}