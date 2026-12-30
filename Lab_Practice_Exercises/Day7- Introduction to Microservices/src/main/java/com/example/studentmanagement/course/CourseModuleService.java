package com.example.studentmanagement.course;

import com.example.studentmanagement.department.DepartmentModuleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CourseModuleService {

    private final CourseRecordRepository repository;
    private final DepartmentModuleService departmentService;

    public CourseModuleService(CourseRecordRepository repository,
                               DepartmentModuleService departmentService) {
        this.repository = repository;
        this.departmentService = departmentService;
    }

    public List<CourseRecord> getAllCourses() {
        return repository.findAll();
    }

    public CourseRecord getCourseById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Course not found with id: " + id
                ));
    }

    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    public CourseRecord createCourse(CourseRecord course) {
        if (repository.existsByTitle(course.getTitle())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Course already exists with title: " + course.getTitle()
            );
        }
        if (repository.existsByCode(course.getCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Course already exists with code: " + course.getCode()
            );
        }
        if (course.getDepartmentId() != null && !departmentService.existsById(course.getDepartmentId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Department not found with id: " + course.getDepartmentId()
            );
        }
        return repository.save(course);
    }
}
