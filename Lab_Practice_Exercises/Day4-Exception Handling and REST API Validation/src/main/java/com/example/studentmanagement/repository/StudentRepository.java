package com.example.studentmanagement.repository;

import com.example.studentmanagement.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    // Email lookup & uniqueness check
    boolean existsByEmail(String email);

    Optional<Student> findByEmail(String email);

    // Day 2 derived query methods
    List<Student> findByDepartment(String department);

    List<Student> findByStudentName(String studentName);

    List<Student> findByMarksGreaterThan(Double marks);

    // Day 3 pagination & sorting
    Page<Student> findByDepartment(String department, Pageable pageable);

    // Day 3 custom JPQL queries
    @Query("SELECT s FROM Student s WHERE s.department = :dept AND s.marks >= :minMarks")
    List<Student> findByDepartmentAndMinMarks(@Param("dept") String dept,
                                              @Param("minMarks") Double minMarks);

    @Query("SELECT s FROM Student s WHERE s.marks BETWEEN :min AND :max")
    List<Student> findByMarksRange(@Param("min") Double min,
                                   @Param("max") Double max);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("UPDATE Student s SET s.marks = :marks WHERE s.studentId = :id")
    int updateMarksById(@Param("id") Long id, @Param("marks") Double marks);
}
