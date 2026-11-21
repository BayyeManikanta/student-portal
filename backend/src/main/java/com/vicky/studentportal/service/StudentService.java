package com.vicky.studentportal.service;

import java.util.List;

import com.vicky.studentportal.model.Student;

public interface StudentService {
	
public abstract Student createStudent(Student s);

 List<Student> getAllStudents();
 

 Student updateStudent(Student student,Long id);
 
 void deleteStudentById(Long id);

 Student getStudentId(Long sid);
 Student getStudentByFname(String name);





}
