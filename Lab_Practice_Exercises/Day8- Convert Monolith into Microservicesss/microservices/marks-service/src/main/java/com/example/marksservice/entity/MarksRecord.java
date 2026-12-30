package com.example.marksservice.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(
        name = "marks_records",
        uniqueConstraints = @UniqueConstraint(name = "uk_student_course", columnNames = {"student_id", "course_id"})
)
@Schema(description = "Marks record owned by marks-service (scalar studentId and courseId only)")
public class MarksRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Unique marks record ID", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotNull(message = "Student ID cannot be null")
    @Column(name = "student_id", nullable = false)
    @Schema(description = "Scalar student ID reference", example = "1")
    private Long studentId;

    @NotNull(message = "Course ID cannot be null")
    @Column(name = "course_id", nullable = false)
    @Schema(description = "Scalar course ID reference", example = "1")
    private Long courseId;

    @NotNull(message = "Marks cannot be null")
    @Min(value = 0, message = "Marks must be between 0 and 100")
    @Max(value = 100, message = "Marks must be between 0 and 100")
    @Column(nullable = false)
    @Schema(description = "Marks value between 0 and 100", example = "87.5")
    private Double marks;

    @Column(nullable = false, length = 4)
    @Schema(description = "Auto-calculated letter grade (A+, A, B, C, D, F)", example = "A", accessMode = Schema.AccessMode.READ_ONLY)
    private String grade;

    public MarksRecord() {
    }

    public MarksRecord(Long studentId, Long courseId, Double marks, String grade) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.marks = marks;
        this.grade = grade;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public Double getMarks() {
        return marks;
    }

    public void setMarks(Double marks) {
        this.marks = marks;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }
}
