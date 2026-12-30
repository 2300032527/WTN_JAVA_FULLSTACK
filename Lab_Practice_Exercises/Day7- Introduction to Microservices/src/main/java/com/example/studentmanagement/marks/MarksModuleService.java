package com.example.studentmanagement.marks;

import com.example.studentmanagement.course.CourseModuleService;
import com.example.studentmanagement.exception.InvalidMarksException;
import com.example.studentmanagement.exception.StudentNotFoundException;
import com.example.studentmanagement.student.StudentModuleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MarksModuleService {

    private final StudentMarksRepository repository;
    private final StudentModuleService studentService;
    private final CourseModuleService courseService;

    public MarksModuleService(StudentMarksRepository repository,
                              StudentModuleService studentService,
                              CourseModuleService courseService) {
        this.repository = repository;
        this.studentService = studentService;
        this.courseService = courseService;
    }

    public List<StudentMarks> lookupMarks(Long studentId, Long courseId) {
        if (studentId != null && courseId != null) {
            return repository.findByStudentIdAndCourseId(studentId, courseId)
                    .map(List::of)
                    .orElse(List.of());
        }
        if (studentId != null) {
            return repository.findByStudentId(studentId);
        }
        if (courseId != null) {
            return repository.findByCourseId(courseId);
        }
        return repository.findAll();
    }

    @Transactional
    public StudentMarks recordMarks(StudentMarks marks) {
        validateScore(marks.getScore());
        if (!studentService.existsById(marks.getStudentId())) {
            throw new StudentNotFoundException("Student not found with id: " + marks.getStudentId());
        }
        if (!courseService.existsById(marks.getCourseId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found with id: " + marks.getCourseId()
            );
        }
        repository.findByStudentIdAndCourseId(marks.getStudentId(), marks.getCourseId())
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Marks already exist for student " + marks.getStudentId()
                                    + " in course " + marks.getCourseId()
                    );
                });

        marks.setGrade(calculateGrade(marks.getScore()));
        return repository.save(marks);
    }

    @Transactional
    public StudentMarks updateMarks(Long id, Double score) {
        validateScore(score);
        StudentMarks existing = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Marks record not found with id: " + id
                ));
        existing.setScore(score);
        existing.setGrade(calculateGrade(score));
        return repository.save(existing);
    }

    public void validateScore(Double score) {
        if (score == null || Double.isNaN(score) || score < 0 || score > 100) {
            throw new InvalidMarksException("Marks must be between 0 and 100");
        }
    }

    public String calculateGrade(double score) {
        if (score >= 90) {
            return "A+";
        }
        if (score >= 80) {
            return "A";
        }
        if (score >= 70) {
            return "B";
        }
        if (score >= 60) {
            return "C";
        }
        if (score >= 50) {
            return "D";
        }
        return "F";
    }
}
