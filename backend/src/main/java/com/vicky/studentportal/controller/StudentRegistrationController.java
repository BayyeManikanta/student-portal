package com.vicky.studentportal.controller;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.vicky.studentportal.model.StudentAccount;
import com.vicky.studentportal.repo.StudentAccountRepo;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:3000")
public class StudentRegistrationController {

    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final StudentAccountRepo accounts;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public StudentRegistrationController(StudentAccountRepo accounts) {
        this.accounts = accounts;
    }

    public record RegisterRequest(String email, String password) {}
    public record RegisterResponse(Long accountId) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@RequestBody RegisterRequest request) {
        String email = request.email() == null
            ? ""
            : request.email().trim().toLowerCase(Locale.ROOT);
        String password = request.password();

        if (email.length() > 255 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a valid email"
            );
        }

        if (password == null || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Use at least 12 characters and at most 72 UTF-8 bytes"
            );
        }

        if (accounts.existsByEmail(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Email already registered"
            );
        }

        StudentAccount account = new StudentAccount(
            email, passwordEncoder.encode(password)
        );

        try {
            return new RegisterResponse(accounts.saveAndFlush(account).getId());
        } catch (DataIntegrityViolationException exception) {
            if (accounts.existsByEmail(email)) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already registered"
                );
            }
            throw exception;
        }
    }
}