package com.example.StudentManagement.repository;

import com.example.StudentManagement.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    // Find students by department
    List<Student> findByDepartment(String department);

    // Find students by name
    List<Student> findByStudentName(String studentName);

    // Find students whose marks are greater than given marks
    List<Student> findByMarksGreaterThan(double marks);
}