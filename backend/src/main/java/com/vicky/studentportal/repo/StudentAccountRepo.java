package com.vicky.studentportal.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vicky.studentportal.model.StudentAccount;

public interface StudentAccountRepo extends JpaRepository<StudentAccount, Long> {
    boolean existsByEmail(String email);

    Optional<StudentAccount> findByEmail(String email);
    
    
    
}