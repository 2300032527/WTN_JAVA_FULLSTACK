package com.example.studentmanagement.course;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRecordRepository extends JpaRepository<CourseRecord, Long> {

    boolean existsByTitle(String title);

    boolean existsByCode(String code);

    List<CourseRecord> findByDepartmentId(Long departmentId);
}
