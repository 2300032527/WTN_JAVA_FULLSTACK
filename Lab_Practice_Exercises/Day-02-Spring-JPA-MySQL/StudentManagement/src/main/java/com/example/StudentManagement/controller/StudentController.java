package com.example.StudentManagement.controller;

import com.example.StudentManagement.entity.Student;
import com.example.StudentManagement.repository.StudentRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/students")
public class StudentController {

    @Autowired
    private StudentRepository studentRepository;

    // GET - Retrieve all students
    @GetMapping
    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    // GET - Retrieve student by ID
    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(@PathVariable Long id) {

        return studentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // POST - Add new student
    @PostMapping
    public Student addStudent(@RequestBody Student student) {
        return studentRepository.save(student);
    }

    // PUT - Update student details
    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(
            @PathVariable Long id,
            @RequestBody Student student) {

        return studentRepository.findById(id)
                .map(existingStudent -> {

                    existingStudent.setStudentName(student.getStudentName());
                    existingStudent.setDepartment(student.getDepartment());
                    existingStudent.setEmail(student.getEmail());
                    existingStudent.setMarks(student.getMarks());

                    Student updatedStudent =
                            studentRepository.save(existingStudent);

                    return ResponseEntity.ok(updatedStudent);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE - Delete student
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {

        if (!studentRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        studentRepository.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    // Custom search - Department
    @GetMapping("/department/{department}")
    public List<Student> getByDepartment(
            @PathVariable String department) {

        return studentRepository.findByDepartment(department);
    }

    // Custom search - Student Name
    @GetMapping("/name/{studentName}")
    public List<Student> getByStudentName(
            @PathVariable String studentName) {

        return studentRepository.findByStudentName(studentName);
    }

    // Custom search - Marks greater than
    @GetMapping("/marks-greater-than/{marks}")
    public List<Student> getByMarksGreaterThan(
            @PathVariable double marks) {

        return studentRepository.findByMarksGreaterThan(marks);
    }
}