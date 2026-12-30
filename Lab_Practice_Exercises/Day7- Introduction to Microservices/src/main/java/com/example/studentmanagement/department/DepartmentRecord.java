package com.example.studentmanagement.department;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "monolith_departments")
@Schema(description = "Department record managed by the Department module")
public class DepartmentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Unique department ID", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank(message = "Department name cannot be empty")
    @Column(nullable = false, unique = true)
    @Schema(description = "Unique department name", example = "Computer Science")
    private String name;

    @NotBlank(message = "Department code cannot be empty")
    @Column(nullable = false, unique = true)
    @Schema(description = "Short unique department code", example = "CSE")
    private String code;

    public DepartmentRecord() {
    }

    public DepartmentRecord(String name, String code) {
        this.name = name;
        this.code = code;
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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
