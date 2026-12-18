package com.vicky.studentportal.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class LocalMemoReader {
    private final JsonMapper json = JsonMapper.builder().build();
    private final Semaphore capacity = new Semaphore(1);
    private final String python;
    private final String script;

    public LocalMemoReader(@Value("${admission.review.python:python}") String python,
            @Value("${admission.review.script:../ocr/reviewer.py}") String script) {
        this.python = python;
        this.script = script;
    }

    public MemoAssessment assess(byte[] bytes, String contentType, String expected) {
        if (!capacity.tryAcquire()) return MemoAssessment.unavailable();
        Process process = null;
        try {
            process = new ProcessBuilder(python, script)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            byte[] payload = json.writeValueAsBytes(Map.of("data", Base64.getEncoder().encodeToString(bytes),
                    "contentType", contentType, "expected", expected));
            try (var input = process.getOutputStream()) { input.write(payload); }
            if (!process.waitFor(80, TimeUnit.SECONDS)) return MemoAssessment.unavailable();
            byte[] output = process.getInputStream().readNBytes(32769);
            if (process.exitValue() != 0 || output.length > 32768) return MemoAssessment.unavailable();
            MemoAssessment result = json.readValue(new String(output, StandardCharsets.UTF_8), MemoAssessment.class);
            if (result == null || result.authenticityVerified() || result.reasons() == null
                    || result.reasons().size() > 15 || result.reasons().stream().anyMatch(s -> s == null || s.length() > 1000)
                    || !Set.of("VALID", "UNCERTAIN", "UNRELATED", "WRONG_TYPE", "UNAVAILABLE").contains(result.verdict())) {
                return MemoAssessment.unavailable();
            }
            return result;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return MemoAssessment.unavailable();
        } catch (Exception failure) {
            // Never log raw OCR, bytes, subprocess output, or credentials.
            return MemoAssessment.unavailable();
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            capacity.release();
        }
    }
}
