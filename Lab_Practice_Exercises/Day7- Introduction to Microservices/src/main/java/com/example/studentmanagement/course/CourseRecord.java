package com.example.studentmanagement.course;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "monolith_courses")
@Schema(description = "Course record managed by the Course module (references Department by ID)")
public class CourseRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Unique course ID", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank(message = "Course title cannot be empty")
    @Column(nullable = false, unique = true)
    @Schema(description = "Unique course title", example = "Database Management Systems")
    private String title;

    @NotBlank(message = "Course code cannot be empty")
    @Column(nullable = false, unique = true)
    @Schema(description = "Unique course code", example = "CS301")
    private String code;

    @NotNull(message = "Credits cannot be null")
    @Min(value = 1, message = "Credits must be at least 1")
    @Schema(description = "Course credit weight", example = "4")
    private Integer credits;

    @Schema(description = "ID of the owning department (Department module reference)", example = "1")
    private Long departmentId;

    public CourseRecord() {
    }

    public CourseRecord(String title, String code, Integer credits, Long departmentId) {
        this.title = title;
        this.code = code;
        this.credits = credits;
        this.departmentId = departmentId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getCredits() {
        return credits;
    }

    public void setCredits(Integer credits) {
        this.credits = credits;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }
}
