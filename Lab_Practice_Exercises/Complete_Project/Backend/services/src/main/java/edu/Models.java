package edu;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;

@MappedSuperclass
abstract class Row {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;
}

@Entity
class Department extends Row {

  public String name;
}

@Entity
class Account extends Row {

  public String name, email, role, address;
  public Long departmentId;

  @JsonIgnore
  public String password;

  public boolean enabled = true;
  public Instant joined = Instant.now();
}

@Entity
class Course extends Row {

  public String title, code;
  public int credits;
  public Long facultyId, departmentId;
}

@Entity
class Enrollment extends Row {

  public Long studentId, courseId;
}

@Entity
class Result extends Row {

  public Long enrollmentId;
  public int score;
  public Instant updated;

  public String getGrade() {
    return grade(score);
  }

  static String grade(int n) {
    if (n < 0 || n > 100) throw new IllegalArgumentException("Score must be between 0 and 100");
    return n >= 90 ? "A+" : n >= 80 ? "A" : n >= 70 ? "B" : n >= 60 ? "C" : n >= 50 ? "D" : "F";
  }
}

@Entity
class Notice extends Row {

  public Long recipient;
  public String eventKey, message;
  public Instant created;
}

interface Departments extends JpaRepository<Department, Long> {}

interface Accounts extends JpaRepository<Account, Long> {
  Optional<Account> findByEmail(String email);
  List<Account> findByRole(String role);
}

interface Courses extends JpaRepository<Course, Long> {
  List<Course> findByFacultyId(Long id);
}

interface Enrollments extends JpaRepository<Enrollment, Long> {
  List<Enrollment> findByCourseIdIn(Collection<Long> ids);
  List<Enrollment> findByStudentId(Long student);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Enrollment> findLockedById(Long id);
}

interface Results extends JpaRepository<Result, Long> {
  Optional<Result> findByEnrollmentId(Long id);
  List<Result> findByEnrollmentIdIn(Collection<Long> ids);
}

interface Notices extends JpaRepository<Notice, Long> {
  List<Notice> findTop50ByRecipientOrderByIdDesc(Long id);
  boolean existsByEventKey(String key);
}
