package com.example.studentmanagement.marks;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentMarksRepository extends JpaRepository<StudentMarks, Long> {

    List<StudentMarks> findByStudentId(Long studentId);

    List<StudentMarks> findByCourseId(Long courseId);

    Optional<StudentMarks> findByStudentIdAndCourseId(Long studentId, Long courseId);
}
