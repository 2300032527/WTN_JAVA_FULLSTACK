package com.example.marksservice.controller;

import com.example.marksservice.entity.MarksRecord;
import com.example.marksservice.exception.ErrorResponse;
import com.example.marksservice.service.MarksService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/marks")
@Tag(name = "Marks Service", description = "Independent Marks microservice endpoints (port 8083)")
public class MarksController {

    private final MarksService marksService;

    public MarksController(MarksService marksService) {
        this.marksService = marksService;
    }

    @Operation(summary = "Get all marks records")
    @GetMapping
    public List<MarksRecord> getAllMarks() {
        return marksService.getAllMarks();
    }

    @Operation(summary = "Get marks record by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Marks record found"),
            @ApiResponse(responseCode = "404", description = "Marks record not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<MarksRecord> getMarksById(@PathVariable Long id) {
        return ResponseEntity.ok(marksService.getMarksById(id));
    }

    @Operation(summary = "Get marks records for a student ID")
    @GetMapping("/student/{studentId}")
    public List<MarksRecord> getMarksByStudentId(@PathVariable Long studentId) {
        return marksService.getMarksByStudentId(studentId);
    }

    @Operation(summary = "Create a marks record (auto-calculates grade)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Marks record created"),
            @ApiResponse(responseCode = "400", description = "Validation error or marks out of range",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Marks already exist for student and course",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<MarksRecord> createMarks(@Valid @RequestBody MarksRecord record) {
        return ResponseEntity.status(HttpStatus.CREATED).body(marksService.createMarks(record));
    }

    @Operation(summary = "Update a marks record (recalculates grade)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Marks record updated"),
            @ApiResponse(responseCode = "400", description = "Validation error or marks out of range",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Marks record not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Duplicate student/course marks record",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<MarksRecord> updateMarks(@PathVariable Long id,
                                                   @Valid @RequestBody MarksRecord record) {
        return ResponseEntity.ok(marksService.updateMarks(id, record));
    }

    @Operation(summary = "Delete a marks record")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Marks record deleted"),
            @ApiResponse(responseCode = "404", description = "Marks record not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMarks(@PathVariable Long id) {
        marksService.deleteMarks(id);
        return ResponseEntity.noContent().build();
    }
}
