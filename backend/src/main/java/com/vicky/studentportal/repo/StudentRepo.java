package com.vicky.studentportal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.vicky.studentportal.model.Student;

@Repository
public interface StudentRepo extends JpaRepository<Student,Long>{
	
	Student findByfname(String fname);
	
}
