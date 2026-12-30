package com.example.marksservice.repository;

import com.example.marksservice.entity.MarksRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MarksRecordRepository extends JpaRepository<MarksRecord, Long> {

    List<MarksRecord> findByStudentId(Long studentId);

    Optional<MarksRecord> findByStudentIdAndCourseId(Long studentId, Long courseId);
}
