package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.exception.ErrorResponse;
import com.example.studentmanagement.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/students")
@Tag(name = "Student Management", description = "Operations for managing students, filtering, pagination, and marks")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // ---- Basic CRUD (Day 1) ----

    @Operation(summary = "Get all students", description = "Retrieves a list of all student records.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved list of students",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Student.class))))
    })
    @GetMapping
    public List<Student> getAllStudents() {
        return studentService.getAllStudents();
    }

    @Operation(summary = "Get student by ID", description = "Retrieves a single student record by its unique ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Student.class))),
            @ApiResponse(responseCode = "404", description = "Student not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudentById(
            @Parameter(description = "Unique ID of the student", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @Operation(summary = "Create a new student", description = "Creates a new student record with optional address, department, and enrolled courses.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Student created successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Student.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or invalid marks",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Referenced department or course not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "A student with the given email already exists",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<Student> createStudent(@Valid @RequestBody Student student) {
        Student saved = studentService.createStudent(student);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @Operation(summary = "Update an existing student", description = "Updates details, address, department, and courses for the specified student ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student updated successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Student.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or invalid marks",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Student, referenced department, or course not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Another student with the given email already exists",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(
            @Parameter(description = "Unique ID of the student to update", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody Student updated) {
        return ResponseEntity.ok(studentService.updateStudent(id, updated));
    }

    @Operation(summary = "Delete a student", description = "Deletes the student record matching the given ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Student deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Student not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(
            @Parameter(description = "Unique ID of the student to delete", example = "1")
            @PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Day 2 Custom Finder Endpoints ----

    @Operation(summary = "Get students by department", description = "Finds all students belonging to the specified department name.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved students for the department",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Student.class))))
    })
    @GetMapping("/department/{dept}")
    public List<Student> getStudentsByDepartment(
            @Parameter(description = "Department name to filter by", example = "CSE")
            @PathVariable String dept) {
        return studentService.getStudentsByDepartment(dept);
    }

    @Operation(summary = "Get students by name", description = "Finds all students matching the given student name.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved matching students",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Student.class))))
    })
    @GetMapping("/name/{name}")
    public List<Student> getStudentsByName(
            @Parameter(description = "Exact student name to search for", example = "Priya Nair")
            @PathVariable String name) {
        return studentService.getStudentsByName(name);
    }

    @Operation(summary = "Get students with marks greater than threshold", description = "Finds all students whose marks exceed the specified value.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved matching students",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Student.class))))
    })
    @GetMapping("/marks-greater-than/{marks}")
    public List<Student> getStudentsWithMarksGreaterThan(
            @Parameter(description = "Minimum exclusive marks threshold", example = "75.0")
            @PathVariable Double marks) {
        return studentService.getStudentsWithMarksGreaterThan(marks);
    }

    // ---- Day 3 Pagination & Sorting Endpoints ----

    @Operation(summary = "Get paginated and sorted students", description = "Returns a page of students sorted by studentName or marks in ascending or descending order.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved paginated students"),
            @ApiResponse(responseCode = "400", description = "Invalid sortBy field (allowed: studentName, marks)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/page")
    public Page<Student> getStudentsPage(
            @Parameter(description = "Zero-based page index", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "5")
            @RequestParam(defaultValue = "5") int size,
            @Parameter(description = "Field to sort by (allowed: studentName, marks)", example = "studentName")
            @RequestParam(defaultValue = "studentName") String sortBy,
            @Parameter(description = "Sort direction (asc or desc)", example = "asc")
            @RequestParam(defaultValue = "asc") String direction) {
        return studentService.getStudentsPage(page, size, sortBy, direction);
    }

    @Operation(summary = "Get paginated students by department", description = "Returns a page of students filtered by department name.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved paginated students for the department")
    })
    @GetMapping("/page/department/{dept}")
    public Page<Student> getStudentsPageByDepartment(
            @Parameter(description = "Department name to filter by", example = "CSE")
            @PathVariable String dept,
            @Parameter(description = "Zero-based page index", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "5")
            @RequestParam(defaultValue = "5") int size) {
        return studentService.getStudentsPageByDepartment(dept, page, size);
    }

    // ---- Day 3 JPQL Endpoints ----

    @Operation(summary = "Filter students by department and minimum marks (JPQL)", description = "Uses a custom JPQL query to find students in a department with marks greater than or equal to minMarks.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved filtered students",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Student.class))))
    })
    @GetMapping("/jpql/filter")
    public List<Student> filterStudentsByDepartmentAndMinMarks(
            @Parameter(description = "Department name to filter by", example = "CSE")
            @RequestParam String dept,
            @Parameter(description = "Minimum inclusive marks", example = "75")
            @RequestParam Double minMarks) {
        return studentService.filterStudentsByDepartmentAndMinMarks(dept, minMarks);
    }

    @Operation(summary = "Get students within marks range (JPQL)", description = "Uses a custom JPQL BETWEEN query to find students with marks between min and max (inclusive).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved students within the marks range",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Student.class))))
    })
    @GetMapping("/jpql/marks-range")
    public List<Student> getStudentsByMarksRange(
            @Parameter(description = "Lower bound of marks range", example = "60")
            @RequestParam Double min,
            @Parameter(description = "Upper bound of marks range", example = "90")
            @RequestParam Double max) {
        return studentService.getStudentsByMarksRange(min, max);
    }

    @Operation(summary = "Update student marks by ID (JPQL)", description = "Updates a student's marks using a custom modifying JPQL query and returns the updated student.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student marks updated successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Student.class))),
            @ApiResponse(responseCode = "400", description = "Invalid marks (must be between 0 and 100)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Student not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PatchMapping("/jpql/{id}/marks")
    public ResponseEntity<Student> updateStudentMarks(
            @Parameter(description = "Unique ID of the student", example = "1")
            @PathVariable Long id,
            @Parameter(description = "New marks value between 0 and 100", example = "95")
            @RequestParam Double marks) {
        return ResponseEntity.ok(studentService.updateStudentMarks(id, marks));
    }
}
