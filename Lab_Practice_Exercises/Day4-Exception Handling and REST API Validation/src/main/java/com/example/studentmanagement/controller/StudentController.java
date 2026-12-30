package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Address;
import com.example.studentmanagement.entity.Course;
import com.example.studentmanagement.entity.Department;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.exception.DuplicateStudentException;
import com.example.studentmanagement.exception.InvalidMarksException;
import com.example.studentmanagement.exception.StudentNotFoundException;
import com.example.studentmanagement.repository.CourseRepository;
import com.example.studentmanagement.repository.DepartmentRepository;
import com.example.studentmanagement.repository.StudentRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/students")
public class StudentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("studentName", "marks");

    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;

    public StudentController(StudentRepository studentRepository,
                             DepartmentRepository departmentRepository,
                             CourseRepository courseRepository) {
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
    }

    // ---- Basic CRUD (Day 1) ----

    @GetMapping
    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(@PathVariable Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with id: " + id));
        return ResponseEntity.ok(student);
    }

    @PostMapping
    public ResponseEntity<Student> createStudent(@Valid @RequestBody Student student) {
        if (studentRepository.existsByEmail(student.getEmail())) {
            throw new DuplicateStudentException("Student already exists with email: " + student.getEmail());
        }
        resolveRelations(student);
        Student saved = studentRepository.save(student);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(@PathVariable Long id,
                                                 @Valid @RequestBody Student updated) {
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with id: " + id));

        studentRepository.findByEmail(updated.getEmail())
                .filter(other -> !other.getStudentId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateStudentException(
                            "Student already exists with email: " + updated.getEmail());
                });

        existing.setStudentName(updated.getStudentName());
        existing.setDepartment(updated.getDepartment());
        existing.setEmail(updated.getEmail());
        existing.setMarks(updated.getMarks());

        if (updated.getAddress() != null) {
            Address target = existing.getAddress();
            if (target == null) {
                target = new Address();
                existing.setAddress(target);
            }
            target.setCity(updated.getAddress().getCity());
            target.setState(updated.getAddress().getState());
            target.setPincode(updated.getAddress().getPincode());
        } else {
            existing.setAddress(null);
        }

        existing.setDepartmentEntity(resolveDepartment(updated.getDepartmentEntity()));
        existing.setCourses(resolveCourses(updated.getCourses()));

        return ResponseEntity.ok(studentRepository.save(existing));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        if (!studentRepository.existsById(id)) {
            throw new StudentNotFoundException("Student not found with id: " + id);
        }
        studentRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Day 2 Custom Finder Endpoints ----

    @GetMapping("/department/{dept}")
    public List<Student> getStudentsByDepartment(@PathVariable String dept) {
        return studentRepository.findByDepartment(dept);
    }

    @GetMapping("/name/{name}")
    public List<Student> getStudentsByName(@PathVariable String name) {
        return studentRepository.findByStudentName(name);
    }

    @GetMapping("/marks-greater-than/{marks}")
    public List<Student> getStudentsWithMarksGreaterThan(@PathVariable Double marks) {
        return studentRepository.findByMarksGreaterThan(marks);
    }

    // ---- Day 3 Pagination & Sorting Endpoints ----

    @GetMapping("/page")
    public Page<Student> getStudentsPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "studentName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sortBy field. Allowed values: studentName, marks"
            );
        }

        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        return studentRepository.findAll(pageable);
    }

    @GetMapping("/page/department/{dept}")
    public Page<Student> getStudentsPageByDepartment(
            @PathVariable String dept,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return studentRepository.findByDepartment(dept, pageable);
    }

    // ---- Day 3 JPQL Endpoints ----

    @GetMapping("/jpql/filter")
    public List<Student> filterStudentsByDepartmentAndMinMarks(
            @RequestParam String dept,
            @RequestParam Double minMarks) {
        return studentRepository.findByDepartmentAndMinMarks(dept, minMarks);
    }

    @GetMapping("/jpql/marks-range")
    public List<Student> getStudentsByMarksRange(
            @RequestParam Double min,
            @RequestParam Double max) {
        return studentRepository.findByMarksRange(min, max);
    }

    @PatchMapping("/jpql/{id}/marks")
    public ResponseEntity<Student> updateStudentMarks(
            @PathVariable Long id,
            @RequestParam Double marks) {
        if (marks == null || Double.isNaN(marks) || marks < 0 || marks > 100) {
            throw new InvalidMarksException("Marks must be between 0 and 100");
        }
        int updatedRows = studentRepository.updateMarksById(id, marks);
        if (updatedRows == 0) {
            throw new StudentNotFoundException("Student not found with id: " + id);
        }
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with id: " + id));
        return ResponseEntity.ok(student);
    }

    // ---- Helper methods for managing entity relationships ----

    private void resolveRelations(Student student) {
        student.setDepartmentEntity(resolveDepartment(student.getDepartmentEntity()));
        student.setCourses(resolveCourses(student.getCourses()));
    }

    private Department resolveDepartment(Department deptRef) {
        if (deptRef == null) {
            return null;
        }
        if (deptRef.getId() != null) {
            return departmentRepository.findById(deptRef.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Department not found with id: " + deptRef.getId()
                    ));
        }
        return departmentRepository.save(deptRef);
    }

    private Set<Course> resolveCourses(Set<Course> courseRefs) {
        Set<Course> managedCourses = new HashSet<>();
        if (courseRefs == null) {
            return managedCourses;
        }
        for (Course courseRef : courseRefs) {
            if (courseRef.getId() != null) {
                Course managed = courseRepository.findById(courseRef.getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Course not found with id: " + courseRef.getId()
                        ));
                managedCourses.add(managed);
            } else {
                managedCourses.add(courseRepository.save(courseRef));
            }
        }
        return managedCourses;
    }
}
