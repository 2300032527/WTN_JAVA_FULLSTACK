package com.example.courseservice.service;

import com.example.courseservice.entity.Course;
import com.example.courseservice.exception.DuplicateResourceException;
import com.example.courseservice.exception.ResourceNotFoundException;
import com.example.courseservice.repository.CourseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
    }

    public Course createCourse(Course course) {
        if (courseRepository.existsByTitle(course.getTitle())) {
            throw new DuplicateResourceException("Course already exists with title: " + course.getTitle());
        }
        return courseRepository.save(course);
    }

    public Course updateCourse(Long id, Course updated) {
        Course existing = getCourseById(id);

        courseRepository.findByTitle(updated.getTitle())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException(
                            "Course already exists with title: " + updated.getTitle());
                });

        existing.setTitle(updated.getTitle());
        existing.setCredits(updated.getCredits());
        existing.setDepartmentId(updated.getDepartmentId());
        return courseRepository.save(existing);
    }

    public void deleteCourse(Long id) {
        if (!courseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Course not found with id: " + id);
        }
        courseRepository.deleteById(id);
    }
}
