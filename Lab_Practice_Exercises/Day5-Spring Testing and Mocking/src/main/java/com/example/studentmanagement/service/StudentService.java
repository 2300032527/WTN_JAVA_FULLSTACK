package com.example.studentmanagement.service;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class StudentService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("studentName", "marks");

    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;

    public StudentService(StudentRepository studentRepository,
                          DepartmentRepository departmentRepository,
                          CourseRepository courseRepository) {
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
    }

    // ---- Basic CRUD (Day 1 & Day 4) ----

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with id: " + id));
    }

    public Student createStudent(Student student) {
        validateMarks(student.getMarks());
        if (studentRepository.existsByEmail(student.getEmail())) {
            throw new DuplicateStudentException("Student already exists with email: " + student.getEmail());
        }
        resolveRelations(student);
        return studentRepository.save(student);
    }

    public Student updateStudent(Long id, Student updated) {
        validateMarks(updated.getMarks());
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

        return studentRepository.save(existing);
    }

    public void deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new StudentNotFoundException("Student not found with id: " + id);
        }
        studentRepository.deleteById(id);
    }

    // ---- Day 2 Custom Finders ----

    public List<Student> getStudentsByDepartment(String dept) {
        return studentRepository.findByDepartment(dept);
    }

    public List<Student> getStudentsByName(String name) {
        return studentRepository.findByStudentName(name);
    }

    public List<Student> getStudentsWithMarksGreaterThan(Double marks) {
        return studentRepository.findByMarksGreaterThan(marks);
    }

    // ---- Day 3 Pagination & Sorting ----

    public Page<Student> getStudentsPage(int page, int size, String sortBy, String direction) {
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

    public Page<Student> getStudentsPageByDepartment(String dept, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return studentRepository.findByDepartment(dept, pageable);
    }

    // ---- Day 3 JPQL ----

    public List<Student> filterStudentsByDepartmentAndMinMarks(String dept, Double minMarks) {
        return studentRepository.findByDepartmentAndMinMarks(dept, minMarks);
    }

    public List<Student> getStudentsByMarksRange(Double min, Double max) {
        return studentRepository.findByMarksRange(min, max);
    }

    public Student updateStudentMarks(Long id, Double marks) {
        validateMarks(marks);
        int updatedRows = studentRepository.updateMarksById(id, marks);
        if (updatedRows == 0) {
            throw new StudentNotFoundException("Student not found with id: " + id);
        }
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with id: " + id));
    }

    // ---- Helpers ----

    private void validateMarks(Double marks) {
        if (marks == null || Double.isNaN(marks) || marks < 0 || marks > 100) {
            throw new InvalidMarksException("Marks must be between 0 and 100");
        }
    }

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
