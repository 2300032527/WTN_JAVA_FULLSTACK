package edu;

import static edu.App.*;

import io.jsonwebtoken.Jwts;
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@ConditionalOnProperty(name = "unit", havingValue = "auth")
@RequestMapping("/api/auth")
class Authentication implements CommandLineRunner {

  @Autowired
  Directory db;

  record Login(@NotBlank @Email String email, @NotBlank @Size(max = 64) String password) {}

  @PostMapping("/login")
  Map<String, Object> login(@Valid @RequestBody Login f) {
    var a = db.accounts().findByEmail(f.email.toLowerCase(Locale.ROOT)).orElse(null);
    if (
      a == null || !a.enabled || !hash.matches(f.password, a.password)
    ) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    return Map.of(
      "user",
      a,
      "token",
      Jwts.builder()
        .subject(a.id.toString())
        .claim("role", a.role)
        .expiration(Date.from(Instant.now().plusSeconds(14400)))
        .signWith(key())
        .compact()
    );
  }

  @GetMapping("/me")
  Account me(Principal p) {
    return db.user(uid(p));
  }

  @GetMapping("/departments")
  List<Department> departments() {
    return db.departments().findAll();
  }

  @PostMapping("/register")
  Account register(@Valid @RequestBody Person f) {
    return db.save(f, "STUDENT", null);
  }

  @Transactional
  public void run(String... args) {
    if (db.accounts().count() > 0) return;
    var deps = new ArrayList<Department>();
    for (String name : List.of("Computer Science", "Electronics", "Mathematics", "Business")) {
      var d = new Department();
      d.name = name;
      deps.add(db.departments().save(d));
    }
    String pw = hash.encode(System.getenv("DEMO_PASS"));
    var people = new ArrayList<Account>();
    int i = 0;
    for (String name : List.of(
      "Anika Rao",
      "Vikram Shah",
      "Meera Iyer",
      "Rohan Das",
      "Nisha Patel",
      "Arjun Nair",
      "Priya Rao",
      "Kabir Khan",
      "Zoya Ali",
      "Anjali Bose",
      "Kiran Gupta",
      "Sana Kapoor",
      "Aditi Sen",
      "Dev Joshi",
      "Neha Reddy",
      "Maya Roy",
      "Ravi Kumar",
      "Isha Jain"
    )) {
      Account a = new Account();
      a.name = name;
      a.password = pw;
      a.role = i == 0 ? "ADMIN" : i < 4 ? "FACULTY" : "STUDENT";
      a.email =
        (i == 0
          ? "admin"
          : i == 1
            ? "faculty"
            : i == 4
              ? "student"
              : name.split(" ")[0].toLowerCase(Locale.ROOT)) + "@edu.test";
      a.departmentId = deps.get(i == 4 || i < 2 ? 0 : i % 4).id;
      a.joined = Instant.now().minusSeconds(86400L * (24 - i));
      people.add(db.accounts().save(a));
      i++;
    }
    int j = 0;
    for (String title : List.of(
      "Data Structures",
      "Database Systems",
      "Computer Networks",
      "Linear Algebra",
      "Digital Electronics",
      "Software Engineering"
    )) {
      var c = new Course();
      c.code = List.of("CS201", "CS204", "CS302", "MA201", "EC202", "CS305").get(j);
      c.title = title;
      c.credits = (j % 2) + 3;
      c.facultyId = people.get(1 + (j % 3)).id;
      c.departmentId = deps.get(j == 3 ? 2 : j == 4 ? 1 : 0).id;
      db.courses().save(c);
      for (int k = 4; k < people.size(); k++) {
        if (k > 4 && (k + j) % 4 == 0) continue;
        var e = new Enrollment();
        e.courseId = c.id;
        e.studentId = people.get(k).id;
        db.enrollments().save(e);
        if ((k + j) % 6 != 3) {
          var m = new Result();
          m.enrollmentId = e.id;
          m.score = k == 4 ? new int[] { 94, 78, 85, 91, 73, 0 }[j] : 42 + ((k * 7 + j * 13) % 57);
          m.updated = Instant.now().minusSeconds(3600L * (k + j));
          db.results().save(m);
        }
      }
      j++;
    }
  }
}
