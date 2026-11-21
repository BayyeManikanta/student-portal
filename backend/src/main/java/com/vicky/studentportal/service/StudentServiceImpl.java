package com.vicky.studentportal.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vicky.studentportal.model.Student;
import com.vicky.studentportal.repo.StudentRepo;


@Service
public class StudentServiceImpl implements StudentService {
	
	@Autowired
	StudentRepo studentRepo;

	@Override
	public Student createStudent(Student s) {
		return studentRepo.save(s);
	}

	@Override
	public List<Student> getAllStudents() {
		// TODO Auto-generated method stub
		return studentRepo.findAll();
	}

	@Override
	public Student getStudentId(Long sid) {
		return studentRepo.findById(sid).get();
	}

	@Override
	public Student updateStudent(Student s ,Long id) {
		// TODO Auto-generated method stub
		
		Student studentInfofromDb = getStudentId(id);
		studentInfofromDb.setSid(s.getSid());
		 studentInfofromDb.setAge(s.getAge());
		 studentInfofromDb.setFname(s.getFname());
		 studentInfofromDb.setLname(s.getLname());
		 studentInfofromDb.setTotal_marks(s.getTotal_marks());
		 
		 
		 
          return studentRepo.save(studentInfofromDb);

	}

	@Override
	public void deleteStudentById(Long id) {
		studentRepo.deleteById(id);
	}
	@Override
	public Student getStudentByFname(String name) {
		return studentRepo.findByfname(name);
		
	}

	 
	

}
