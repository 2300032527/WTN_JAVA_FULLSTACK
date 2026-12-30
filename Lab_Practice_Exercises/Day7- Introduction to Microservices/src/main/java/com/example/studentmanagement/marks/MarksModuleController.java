package com.example.studentmanagement.marks;

import com.example.studentmanagement.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/monolith/marks")
@Tag(name = "Monolith - Marks Module", description = "Marks validation (0-100), grade calculation, and student-course lookup")
public class MarksModuleController {

    private final MarksModuleService marksService;

    public MarksModuleController(MarksModuleService marksService) {
        this.marksService = marksService;
    }

    @Operation(summary = "Lookup student-course marks (monolith)",
            description = "Returns all marks records, or filters by optional studentId and/or courseId.")
    @ApiResponse(responseCode = "200", description = "Marks retrieved",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = StudentMarks.class))))
    @GetMapping
    public List<StudentMarks> getMarks(
            @Parameter(description = "Optional student ID filter", example = "1")
            @RequestParam(required = false) Long studentId,
            @Parameter(description = "Optional course ID filter", example = "1")
            @RequestParam(required = false) Long courseId) {
        return marksService.lookupMarks(studentId, courseId);
    }

    @Operation(summary = "Record student marks for a course (monolith)",
            description = "Validates score (0-100), verifies student and course exist, and calculates the letter grade.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Marks recorded",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = StudentMarks.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed or score out of range",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Student or course not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Marks already recorded for student-course pair",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<StudentMarks> recordMarks(@Valid @RequestBody StudentMarks marks) {
        return ResponseEntity.status(HttpStatus.CREATED).body(marksService.recordMarks(marks));
    }

    @Operation(summary = "Update score and recalculate grade (monolith)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Marks updated",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = StudentMarks.class))),
            @ApiResponse(responseCode = "400", description = "Score must be between 0 and 100",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Marks record not found",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PatchMapping("/{id}")
    public ResponseEntity<StudentMarks> updateMarks(
            @Parameter(description = "Unique marks record ID", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Updated score between 0 and 100", example = "94.0")
            @RequestParam Double score) {
        return ResponseEntity.ok(marksService.updateMarks(id, score));
    }
}
