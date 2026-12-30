package com.example.marksservice.service;

import com.example.marksservice.entity.MarksRecord;
import com.example.marksservice.exception.DuplicateResourceException;
import com.example.marksservice.exception.InvalidMarksException;
import com.example.marksservice.exception.ResourceNotFoundException;
import com.example.marksservice.repository.MarksRecordRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MarksService {

    private final MarksRecordRepository marksRepository;

    public MarksService(MarksRecordRepository marksRepository) {
        this.marksRepository = marksRepository;
    }

    public List<MarksRecord> getAllMarks() {
        return marksRepository.findAll();
    }

    public MarksRecord getMarksById(Long id) {
        return marksRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Marks record not found with id: " + id));
    }

    public List<MarksRecord> getMarksByStudentId(Long studentId) {
        return marksRepository.findByStudentId(studentId);
    }

    public MarksRecord createMarks(MarksRecord record) {
        validateMarks(record.getMarks());
        marksRepository.findByStudentIdAndCourseId(record.getStudentId(), record.getCourseId())
                .ifPresent(existing -> {
                    throw new DuplicateResourceException(
                            "Marks already exist for student " + record.getStudentId()
                                    + " and course " + record.getCourseId());
                });
        record.setGrade(calculateGrade(record.getMarks()));
        return marksRepository.save(record);
    }

    public MarksRecord updateMarks(Long id, MarksRecord updated) {
        validateMarks(updated.getMarks());
        MarksRecord existing = getMarksById(id);

        marksRepository.findByStudentIdAndCourseId(updated.getStudentId(), updated.getCourseId())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException(
                            "Marks already exist for student " + updated.getStudentId()
                                    + " and course " + updated.getCourseId());
                });

        existing.setStudentId(updated.getStudentId());
        existing.setCourseId(updated.getCourseId());
        existing.setMarks(updated.getMarks());
        existing.setGrade(calculateGrade(updated.getMarks()));
        return marksRepository.save(existing);
    }

    public void deleteMarks(Long id) {
        if (!marksRepository.existsById(id)) {
            throw new ResourceNotFoundException("Marks record not found with id: " + id);
        }
        marksRepository.deleteById(id);
    }

    public void validateMarks(Double marks) {
        if (marks == null || Double.isNaN(marks) || marks < 0 || marks > 100) {
            throw new InvalidMarksException("Marks must be between 0 and 100");
        }
    }

    public String calculateGrade(double marks) {
        if (marks >= 90) {
            return "A+";
        }
        if (marks >= 80) {
            return "A";
        }
        if (marks >= 70) {
            return "B";
        }
        if (marks >= 60) {
            return "C";
        }
        if (marks >= 50) {
            return "D";
        }
        return "F";
    }
}
