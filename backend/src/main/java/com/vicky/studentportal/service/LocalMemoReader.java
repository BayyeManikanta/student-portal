package com.vicky.studentportal.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class LocalMemoReader {
    private static final Logger LOG = LoggerFactory.getLogger(LocalMemoReader.class);
    private static final Pattern SAFE_FAILURE = Pattern.compile(
            "MEMO_FAILURE:(OCR_TIMEOUT|OCR_EXECUTABLE_MISSING|OCR_DEPENDENCY_MISSING|OCR_PROCESS_FAILED|OCR_PROCESS_KILLED|OCR_IO_FAILURE|OCR_INTERNAL_ERROR)");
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
        if (!capacity.tryAcquire()) return unavailable("WORKER_BUSY");
        Process process = null;
        try {
            process = new ProcessBuilder(python, script).start();
            byte[] payload = json.writeValueAsBytes(Map.of("data", Base64.getEncoder().encodeToString(bytes),
                    "contentType", contentType, "expected", expected));
            try (var input = process.getOutputStream()) { input.write(payload); }
            if (!process.waitFor(80, TimeUnit.SECONDS)) return unavailable("WORKER_TIMEOUT");
            byte[] output = process.getInputStream().readNBytes(32769);
            if (process.exitValue() != 0) return unavailable("WORKER_EXIT_" + process.exitValue());
            if (output.length > 32768) return unavailable("WORKER_OUTPUT_LIMIT");
            MemoAssessment result = json.readValue(new String(output, StandardCharsets.UTF_8), MemoAssessment.class);
            if (result == null || result.authenticityVerified() || result.reasons() == null
                    || result.reasons().size() > 15 || result.reasons().stream().anyMatch(s -> s == null || s.length() > 1000)
                    || !Set.of("VALID", "UNCERTAIN", "UNRELATED", "WRONG_TYPE", "UNAVAILABLE").contains(result.verdict())) {
                return unavailable("WORKER_OUTPUT_INVALID");
            }
            if ("UNAVAILABLE".equals(result.verdict())) {
                // Inspect bounded stderr but log only a whitelisted fixed code.
                String diagnostics = new String(process.getErrorStream().readNBytes(8192), StandardCharsets.UTF_8);
                var match = SAFE_FAILURE.matcher(diagnostics);
                return unavailable(match.find() ? match.group(1) : "WORKER_UNAVAILABLE");
            }
            return result;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return unavailable("WORKER_INTERRUPTED");
        } catch (Exception failure) {
            // Never log raw OCR, bytes, subprocess output, or credentials.
            if (process == null && failure instanceof java.io.IOException && failure.getMessage() != null) {
                var osCode = Pattern.compile("error=(\\d+)").matcher(failure.getMessage());
                return unavailable(osCode.find() ? "WORKER_START_FAILURE_OS_" + osCode.group(1) : "WORKER_START_FAILURE");
            }
            return unavailable(process == null ? "WORKER_START_FAILURE" : "WORKER_IO_OR_OUTPUT_FAILURE");
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            capacity.release();
        }
    }
    private static MemoAssessment unavailable(String code) {
        LOG.warn("Memo reader unavailable: {}", code);
        return MemoAssessment.unavailable();
    }
}
