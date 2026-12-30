package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // ---- Basic CRUD (Day 1) ----

    @GetMapping
    public List<Student> getAllStudents() {
        return studentService.getAllStudents();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @PostMapping
    public ResponseEntity<Student> createStudent(@Valid @RequestBody Student student) {
        Student saved = studentService.createStudent(student);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(@PathVariable Long id,
                                                 @Valid @RequestBody Student updated) {
        return ResponseEntity.ok(studentService.updateStudent(id, updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Day 2 Custom Finder Endpoints ----

    @GetMapping("/department/{dept}")
    public List<Student> getStudentsByDepartment(@PathVariable String dept) {
        return studentService.getStudentsByDepartment(dept);
    }

    @GetMapping("/name/{name}")
    public List<Student> getStudentsByName(@PathVariable String name) {
        return studentService.getStudentsByName(name);
    }

    @GetMapping("/marks-greater-than/{marks}")
    public List<Student> getStudentsWithMarksGreaterThan(@PathVariable Double marks) {
        return studentService.getStudentsWithMarksGreaterThan(marks);
    }

    // ---- Day 3 Pagination & Sorting Endpoints ----

    @GetMapping("/page")
    public Page<Student> getStudentsPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "studentName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        return studentService.getStudentsPage(page, size, sortBy, direction);
    }

    @GetMapping("/page/department/{dept}")
    public Page<Student> getStudentsPageByDepartment(
            @PathVariable String dept,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return studentService.getStudentsPageByDepartment(dept, page, size);
    }

    // ---- Day 3 JPQL Endpoints ----

    @GetMapping("/jpql/filter")
    public List<Student> filterStudentsByDepartmentAndMinMarks(
            @RequestParam String dept,
            @RequestParam Double minMarks) {
        return studentService.filterStudentsByDepartmentAndMinMarks(dept, minMarks);
    }

    @GetMapping("/jpql/marks-range")
    public List<Student> getStudentsByMarksRange(
            @RequestParam Double min,
            @RequestParam Double max) {
        return studentService.getStudentsByMarksRange(min, max);
    }

    @PatchMapping("/jpql/{id}/marks")
    public ResponseEntity<Student> updateStudentMarks(
            @PathVariable Long id,
            @RequestParam Double marks) {
        return ResponseEntity.ok(studentService.updateStudentMarks(id, marks));
    }
}
