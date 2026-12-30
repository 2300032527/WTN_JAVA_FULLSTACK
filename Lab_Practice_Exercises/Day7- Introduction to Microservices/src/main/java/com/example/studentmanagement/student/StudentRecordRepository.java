package com.example.studentmanagement.student;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRecordRepository extends JpaRepository<StudentRecord, Long> {

    boolean existsByEmail(String email);

    Optional<StudentRecord> findByEmail(String email);

    List<StudentRecord> findByDepartmentId(Long departmentId);
}
