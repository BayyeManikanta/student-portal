package com.vicky.studentportal.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vicky.studentportal.model.Student;
import com.vicky.studentportal.service.StudentService;
//http://localhost:3304/student
@RestController
@RequestMapping("/student") 
@CrossOrigin(origins = "http://localhost:3000")
public class StudentController {
	
	@Autowired
	StudentService StudentService ;
	@GetMapping("/Wel")
	String welcome()
	{
		return "welcome to the most easy concept of the springboot";	
	}
	
	@DeleteMapping("/delete/{sid}")
	String deleteStudent (@PathVariable Long sid){
		StudentService.deleteStudentById(sid);
		return "Deleted" + sid +"Sucessfully.";
	}
	
	
	
	//http://localhost:3304/student/update/6
	@PutMapping("update/{sid}")
	Student updateStudent(@RequestBody Student s,@PathVariable Long sid){
		return StudentService.updateStudent(s, sid);
	}
	
	
	
	//http://localhost:3304/student/getAllStudents
	@GetMapping("/getAllStudents")
	List<Student> getAllStudents()
	{
		return StudentService.getAllStudents();
	}
	
	//http://localhost:3304/student/getStudent/6
		@GetMapping("/getStudent/{sid}")
		Student getStudent(@PathVariable Long sid){
			return StudentService.getStudentId(sid);
			
		}
		//http://localhost:3304/student/getStudent/fname/Manikanta
		@GetMapping("/getStudent/fname/{fname}")
		Student getStudent(@PathVariable String fname) {
			return StudentService.getStudentByFname(fname);
			
		}
		
	
	
	@PostMapping
	 Student createStudent(@RequestBody Student s){
		return StudentService.createStudent(s);	
	}
}
