package com.example.studentmanagement.student;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "monolith_students")
@Schema(description = "Student record managed by the Student module (links to Department and Course by ID)")
public class StudentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Unique student ID", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank(message = "Student name cannot be empty")
    @Column(nullable = false)
    @Schema(description = "Full name of the student", example = "Aarav Sharma")
    private String name;

    @NotBlank(message = "Email cannot be empty")
    @Email(message = "Email must be valid")
    @Column(nullable = false, unique = true)
    @Schema(description = "Unique student email", example = "aarav.sharma@example.com")
    private String email;

    @Schema(description = "ID of the student's department (Department module reference)", example = "1")
    private Long departmentId;

    @ElementCollection
    @CollectionTable(name = "monolith_student_courses", joinColumns = @JoinColumn(name = "student_id"))
    @Column(name = "course_id")
    @Schema(description = "Set of enrolled course IDs (Course module references)", example = "[1, 2]")
    private Set<Long> enrolledCourseIds = new HashSet<>();

    public StudentRecord() {
    }

    public StudentRecord(String name, String email, Long departmentId, Set<Long> enrolledCourseIds) {
        this.name = name;
        this.email = email;
        this.departmentId = departmentId;
        this.enrolledCourseIds = enrolledCourseIds != null ? enrolledCourseIds : new HashSet<>();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public Set<Long> getEnrolledCourseIds() {
        return enrolledCourseIds;
    }

    public void setEnrolledCourseIds(Set<Long> enrolledCourseIds) {
        this.enrolledCourseIds = enrolledCourseIds != null ? enrolledCourseIds : new HashSet<>();
    }
}
