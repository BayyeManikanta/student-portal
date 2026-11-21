package com.vicky.studentportal.model;

import jakarta.persistence.*;

@Entity
@Table(name = "student_accounts")
public class StudentAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role = "STUDENT";

    protected StudentAccount() {
        // Required by JPA.
    }

    public StudentAccount(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public Long getId() {
        return id;
    }

  public String getEmail() {
    return email;
}

public String getPasswordHash() {
    return passwordHash;
}

public String getRole() {
    return role;
}
}