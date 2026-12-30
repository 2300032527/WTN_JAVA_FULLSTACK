package edu;

import static edu.App.*;

import io.github.resilience4j.circuitbreaker.*;
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.openfeign.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Configuration
@ConditionalOnProperty(name = "unit", havingValue = "students")
@EnableFeignClients(clients = CourseClient.class)
class StudentClients {}

@FeignClient(name = "courses-service")
interface CourseClient {
  @GetMapping("/api/courses/student/{id}")
  List<Course> lookup(@PathVariable("id") Long id, @RequestHeader("Authorization") String token);
}

@Service
@ConditionalOnProperty(name = "unit", havingValue = "students")
class CourseSummary {

  private final CourseClient client;
  final CircuitBreaker breaker = CircuitBreaker.of(
    "courseLookup",
    CircuitBreakerConfig.custom()
      .minimumNumberOfCalls(3)
      .slidingWindowSize(5)
      .failureRateThreshold(50)
      .waitDurationInOpenState(Duration.ofSeconds(15))
      .build()
  );

  CourseSummary(CourseClient client) {
    this.client = client;
  }

  Map<String, Object> load(Account a, String token) {
    try {
      var items = breaker.executeSupplier(() -> client.lookup(a.id, token));
      return Map.of("student", a, "courses", items, "available", true, "circuit", breaker.getState());
    } catch (RuntimeException e) {
      return Map.of(
        "student",
        a,
        "courses",
        List.of(),
        "available",
        false,
        "circuit",
        breaker.getState(),
        "message",
        "Course details temporarily unavailable"
      );
    }
  }
}

@RestController
@ConditionalOnProperty(name = "unit", havingValue = "courses")
@RequestMapping("/api/courses")
class Catalog {

  @Autowired
  Directory db;

  record Details(
    @NotBlank @Size(max = 100) String title,
    @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{2,16}") String code,
    @Min(1) @Max(12) int credits,
    @NotNull Long departmentId,
    @NotNull Long facultyId
  ) {}

  @GetMapping
  List<Course> courses(Principal p) {
    var a = db.user(uid(p));
    return switch (a.role) {
      case "ADMIN" -> db.courses().findAll();
      case "FACULTY" -> db.courses().findByFacultyId(a.id);
      default -> student(a.id, p);
    };
  }

  @GetMapping("/student/{id}")
  List<Course> student(@PathVariable Long id, Principal p) {
    var a = db.user(uid(p));
    allow(admin() || a.id.equals(id) || a.role.equals("FACULTY"));
    return db.courses().findAllById(
      db
        .visible(a)
        .stream()
        .filter(e -> e.studentId.equals(id))
        .map(e -> e.courseId)
        .toList()
    );
  }

  @GetMapping("/{id}")
  Course one(@PathVariable Long id, Principal p) {
    return courses(p)
      .stream()
      .filter(c -> c.id.equals(id))
      .findFirst()
      .orElseThrow();
  }

  @PostMapping
  Course create(@Valid @RequestBody Details f) {
    allow(admin());
    return save(new Course(), f);
  }

  @PutMapping("/{id}")
  Course edit(@Valid @RequestBody Details f, @PathVariable Long id) {
    allow(admin());
    return save(db.courses().findById(id).orElseThrow(), f);
  }

  Course save(Course c, Details f) {
    db.person(f.facultyId, "FACULTY");
    require(db.departments().existsById(f.departmentId), "Invalid department");
    c.title = f.title.strip();
    c.code = f.code.toUpperCase(Locale.ROOT);
    c.credits = f.credits;
    c.departmentId = f.departmentId;
    c.facultyId = f.facultyId;
    return db.courses().save(c);
  }

  @DeleteMapping("/{id}")
  void remove(@PathVariable Long id) {
    allow(admin());
    db.courses().deleteById(id);
  }

  @GetMapping("/enrollments")
  List<Enrollment> all(Principal p) {
    return db.visible(db.user(uid(p)));
  }

  @PostMapping("/{id}/enrollments")
  @Transactional
  Enrollment enroll(@PathVariable Long id, @RequestParam Long student) {
    allow(admin());
    db.person(student, "STUDENT");
    Course c = db.courses().findById(id).orElseThrow();
    var e = new Enrollment();
    e.studentId = student;
    e.courseId = id;
    db.enrollments().saveAndFlush(e);
    db.bus().publishEvent(new Activity(student, "Enrolled in " + c.title + " (" + c.code + ")"));
    return e;
  }

  @DeleteMapping("/enrollments/{id}")
  @Transactional
  void drop(@PathVariable Long id) {
    allow(admin());
    require(
      db.results().findByEnrollmentId(id).isEmpty(),
      "Remove the mark before withdrawing this student"
    );
    db.enrollments().deleteById(id);
  }
}

@RestController
@ConditionalOnProperty(name = "unit", havingValue = "marks")
@RequestMapping("/api/marks")
class Marks {

  @Autowired
  Directory db;

  @GetMapping
  List<Result> list(Principal p) {
    return db.results().findByEnrollmentIdIn(
      db
        .visible(db.user(uid(p)))
        .stream()
        .map(e -> e.id)
        .toList()
    );
  }

  record Score(@NotNull @Min(0) @Max(100) Integer score) {}

  Enrollment editable(Long id, Principal p) {
    var e = db.enrollments().findLockedById(id).orElseThrow();
    db.manage(db.user(uid(p)), e.courseId);
    return e;
  }

  @PutMapping("/{id}")
  @Transactional
  Result set(@PathVariable Long id, Principal p, @Valid @RequestBody Score f) {
    var e = editable(id, p);
    var m = db.results().findByEnrollmentId(id).orElseGet(Result::new);
    m.score = f.score;
    m.enrollmentId = id;
    m.updated = Instant.now();
    db.bus().publishEvent(
      new Activity(
        e.studentId,
        "Result updated for " +
          db.courses().findById(e.courseId).orElseThrow().code +
          ": " +
          m.score +
          "/100"
      )
    );
    return db.results().save(m);
  }

  @DeleteMapping("/{id}")
  @Transactional
  void remove(@PathVariable Long id, Principal p) {
    editable(id, p);
    db.results().delete(db.results().findByEnrollmentId(id).orElseThrow());
  }
}
