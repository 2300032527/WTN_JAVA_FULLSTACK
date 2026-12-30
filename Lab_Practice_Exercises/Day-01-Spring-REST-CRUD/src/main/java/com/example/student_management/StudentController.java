package com.example.student_management;

import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/students")
public class StudentController {

    private List<Student> students = new ArrayList<>();

    // Constructor lo 2 dummy students add cheddam (testing ki easy ga untundi)
    public StudentController() {
        students.add(new Student(1, "srilekha", "CSE", "srilekha@example.com", 85.5));
        students.add(new Student(2, "padhu", "ECE", "padhu@example.com", 90.0));
    }

    // 1. GET /students - Andaru students ni teeskodaniki
    @GetMapping
    public List<Student> getAllStudents() {
        return students;
    }

    // 2. GET /students/{id} - Oka specific student ni ID batti teeskodaniki
    @GetMapping("/{id}")
    public Student getStudentById(@PathVariable int id) {
        for (Student s : students) {
            if (s.getStudentId() == id) {
                return s;
            }
        }
        return null; // Student dorakakapothe null return avthundi
    }

    // 3. POST /students - Kotha student ni add cheyadaniki
    @PostMapping
    public String addStudent(@RequestBody Student student) {
        students.add(student);
        return "Student added successfully!";
    }

    // 4. PUT /students/{id} - Existing student details update cheyadaniki
    @PutMapping("/{id}")
    public String updateStudent(@PathVariable int id, @RequestBody Student updatedStudent) {
        for (Student s : students) {
            if (s.getStudentId() == id) {
                s.setStudentName(updatedStudent.getStudentName());
                s.setDepartment(updatedStudent.getDepartment());
                s.setEmail(updatedStudent.getEmail());
                s.setMarks(updatedStudent.getMarks());
                return "Student updated successfully!";
            }
        }
        return "Student not found!";
    }

    // 5. DELETE /students/{id} - Student ni delete cheyadaniki
    @DeleteMapping("/{id}")
    public String deleteStudent(@PathVariable int id) {
        boolean removed = students.removeIf(s -> s.getStudentId() == id);
        if (removed) {
            return "Student deleted successfully!";
        }
        return "Student not found!";
    }
}