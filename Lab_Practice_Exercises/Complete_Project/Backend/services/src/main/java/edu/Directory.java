package edu;

import static edu.App.*;

import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

record Person(
  @NotBlank @Size(max = 80) String name,
  @NotBlank @Email @Size(max = 160) String email,
  @Size(min = 8, max = 64) String password,
  @NotNull Long departmentId,
  @Size(max = 240) String address
) {}

record Activity(Long recipient, String message) {}

@Service
class Directory {

  @Autowired
  Accounts accounts;

  @Autowired
  Departments departments;

  @Autowired
  Courses courses;

  @Autowired
  Enrollments enrollments;

  @Autowired
  Results results;

  @Autowired
  ApplicationEventPublisher bus;

  Accounts accounts() {
    return accounts;
  }

  Departments departments() {
    return departments;
  }

  Courses courses() {
    return courses;
  }

  Enrollments enrollments() {
    return enrollments;
  }

  Results results() {
    return results;
  }

  ApplicationEventPublisher bus() {
    return bus;
  }

  Account user(long id) {
    return accounts.findById(id).orElseThrow();
  }

  Account person(long id, String role) {
    var a = user(id);
    require(role.equals(a.role), "Incorrect account type");
    return a;
  }

  @Transactional
  public Account save(Person f, String role, Long id) {
    var a = id == null ? new Account() : person(id, role);
    require(departments.existsById(f.departmentId()), "Choose a valid department");
    if (id == null) require(f.password() != null && !f.password().isBlank(), "Enter a password");
    if (f.password() != null) {
      require(
        !f.password().isBlank() &&
          f.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
        "Invalid password length"
      );
      a.password = hash.encode(f.password());
    }
    a.name = f.name().trim();
    a.email = f.email().trim().toLowerCase(Locale.ROOT);
    a.role = role;
    a.departmentId = f.departmentId();
    a.address = f.address();
    accounts.saveAndFlush(a);
    if (id == null && role.equals("STUDENT")) {
      bus.publishEvent(
        new Activity(a.id, "Welcome, " + a.name + "! Your student registration is complete.")
      );
      for (var admin : accounts.findByRole("ADMIN"))
        bus.publishEvent(new Activity(admin.id, "New student registered: " + a.name));
    }
    return a;
  }

  List<Enrollment> visible(Account a) {
    return switch (a.role) {
      case "ADMIN" -> enrollments.findAll();
      case "FACULTY" -> enrollments.findByCourseIdIn(
        courses
          .findByFacultyId(a.id)
          .stream()
          .map(c -> c.id)
          .toList()
      );
      default -> enrollments.findByStudentId(a.id);
    };
  }

  void manage(Account a, Long course) {
    allow(
      a.role.equals("ADMIN") ||
        (a.role.equals("FACULTY") && courses.findById(course).orElseThrow().facultyId.equals(a.id))
    );
  }
}

@RestController
@RequestMapping("/api/faculty")
@ConditionalOnProperty(name = "unit", havingValue = "faculty")
class FacultyController {

  @Autowired
  Directory db;

  @GetMapping
  List<Account> list() {
    return db.accounts().findByRole("FACULTY");
  }

  @GetMapping("/{id}")
  Account get(@PathVariable Long id) {
    return db.person(id, "FACULTY");
  }

  @PostMapping
  Account add(@Valid @RequestBody Person f) {
    return db.save(f, "FACULTY", null);
  }

  @PutMapping("/{id}")
  Account edit(@Valid @RequestBody Person f, @PathVariable Long id) {
    return db.save(f, "FACULTY", id);
  }

  @DeleteMapping("/{id}")
  void delete(@PathVariable Long id) {
    db.accounts().delete(get(id));
  }
}

@RestController
@RequestMapping("/api/students")
@ConditionalOnProperty(name = "unit", havingValue = "students")
class Students {

  @Autowired
  Directory db;

  @Autowired
  CourseSummary summary;

  @GetMapping
  List<Account> list(Principal p) {
    var a = db.user(uid(p));
    if (admin()) return db.accounts().findByRole("STUDENT");
    if (a.role.equals("STUDENT")) return List.of(a);
    return db.accounts().findAllById(
      db
        .visible(a)
        .stream()
        .map(e -> e.studentId)
        .distinct()
        .toList()
    );
  }

  @GetMapping("/{id}")
  Account get(@PathVariable Long id, Principal p) {
    var a = db.user(uid(p));
    allow(
      admin() ||
        a.id.equals(id) ||
        (a.role.equals("FACULTY") &&
          db
            .visible(a)
            .stream()
            .anyMatch(e -> e.studentId.equals(id)))
    );
    return db.person(id, "STUDENT");
  }

  @GetMapping("/{id}/summary")
  Map<String, Object> overview(
    @PathVariable Long id,
    Principal p,
    @RequestHeader("Authorization") String token
  ) {
    return summary.load(get(id, p), token);
  }

  @PostMapping
  Account create(@Valid @RequestBody Person f) {
    allow(admin());
    return db.save(f, "STUDENT", null);
  }

  @PutMapping("/{id}")
  Account edit(@PathVariable Long id, @Valid @RequestBody Person f) {
    allow(admin());
    return db.save(f, "STUDENT", id);
  }

  @DeleteMapping("/{id}")
  @Transactional
  void remove(@PathVariable Long id) {
    allow(admin());
    var a = db.person(id, "STUDENT");
    require(db.enrollments().findByStudentId(id).isEmpty(), "Remove enrollments first");
    notices.deleteAll(
      notices
        .findAll()
        .stream()
        .filter(n -> n.recipient.equals(id))
        .toList()
    );
    db.accounts().delete(a);
  }

  @Autowired
  Notices notices;

  @PostMapping("/departments")
  Department createDept(@RequestParam String name) {
    return save(new Department(), name);
  }

  @PutMapping("/departments/{id}")
  Department editDept(@PathVariable Long id, @RequestParam String name) {
    return save(db.departments().findById(id).orElseThrow(), name);
  }

  Department save(Department d, String name) {
    require(!name.isBlank() && name.length() <= 80, "Invalid department");
    d.name = name.trim();
    return db.departments().save(d);
  }

  @DeleteMapping("/departments/{id}")
  void removeDept(@PathVariable Long id) {
    db.departments().deleteById(id);
  }
}
