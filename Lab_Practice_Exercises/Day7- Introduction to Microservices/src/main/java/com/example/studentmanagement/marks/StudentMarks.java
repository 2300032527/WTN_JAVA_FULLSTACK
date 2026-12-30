package com.example.studentmanagement.marks;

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
        name = "monolith_marks",
        uniqueConstraints = @UniqueConstraint(name = "uk_student_course_marks", columnNames = {"student_id", "course_id"})
)
@Schema(description = "Marks record linking a student ID and course ID with score and calculated grade")
public class StudentMarks {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Unique marks record ID", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotNull(message = "Student ID cannot be null")
    @Column(name = "student_id", nullable = false)
    @Schema(description = "ID of the student (Student module reference)", example = "1")
    private Long studentId;

    @NotNull(message = "Course ID cannot be null")
    @Column(name = "course_id", nullable = false)
    @Schema(description = "ID of the course (Course module reference)", example = "1")
    private Long courseId;

    @NotNull(message = "Score cannot be null")
    @Min(value = 0, message = "Score must be between 0 and 100")
    @Max(value = 100, message = "Score must be between 0 and 100")
    @Column(nullable = false)
    @Schema(description = "Numeric score between 0 and 100", example = "91.5")
    private Double score;

    @Column(nullable = false, length = 4)
    @Schema(description = "Auto-calculated letter grade (A+, A, B, C, D, F)", example = "A+", accessMode = Schema.AccessMode.READ_ONLY)
    private String grade;

    public StudentMarks() {
    }

    public StudentMarks(Long studentId, Long courseId, Double score, String grade) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.score = score;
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

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }
}
