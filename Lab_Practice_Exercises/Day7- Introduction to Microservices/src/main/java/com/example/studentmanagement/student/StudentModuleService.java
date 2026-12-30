package com.example.studentmanagement.student;

import com.example.studentmanagement.course.CourseModuleService;
import com.example.studentmanagement.department.DepartmentModuleService;
import com.example.studentmanagement.exception.DuplicateStudentException;
import com.example.studentmanagement.exception.StudentNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class StudentModuleService {

    private final StudentRecordRepository repository;
    private final DepartmentModuleService departmentService;
    private final CourseModuleService courseService;

    public StudentModuleService(StudentRecordRepository repository,
                                DepartmentModuleService departmentService,
                                CourseModuleService courseService) {
        this.repository = repository;
        this.departmentService = departmentService;
        this.courseService = courseService;
    }

    public List<StudentRecord> getAllStudents() {
        return repository.findAll();
    }

    public StudentRecord getStudentById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException("Student not found with id: " + id));
    }

    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    public StudentRecord createStudent(StudentRecord student) {
        if (repository.existsByEmail(student.getEmail())) {
            throw new DuplicateStudentException("Student already exists with email: " + student.getEmail());
        }
        validateReferences(student.getDepartmentId(), student.getEnrolledCourseIds());
        return repository.save(student);
    }

    public StudentRecord updateStudent(Long id, StudentRecord updated) {
        StudentRecord existing = getStudentById(id);

        repository.findByEmail(updated.getEmail())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateStudentException(
                            "Student already exists with email: " + updated.getEmail());
                });

        validateReferences(updated.getDepartmentId(), updated.getEnrolledCourseIds());

        existing.setName(updated.getName());
        existing.setEmail(updated.getEmail());
        existing.setDepartmentId(updated.getDepartmentId());
        existing.setEnrolledCourseIds(updated.getEnrolledCourseIds());
        return repository.save(existing);
    }

    public void deleteStudent(Long id) {
        if (!repository.existsById(id)) {
            throw new StudentNotFoundException("Student not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private void validateReferences(Long departmentId, Set<Long> courseIds) {
        if (departmentId != null && !departmentService.existsById(departmentId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Department not found with id: " + departmentId
            );
        }
        if (courseIds != null) {
            for (Long courseId : courseIds) {
                if (courseId == null || !courseService.existsById(courseId)) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Course not found with id: " + courseId
                    );
                }
            }
        }
    }
}
