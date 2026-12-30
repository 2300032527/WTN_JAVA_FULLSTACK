package edu;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AcademicTest {

  @Test
  void boundaries() {
    assertEquals("A+", Result.grade(100));
    assertEquals("A", Result.grade(80));
    assertEquals("D", Result.grade(50));
    assertEquals("F", Result.grade(49));
    assertThrows(IllegalArgumentException.class, () -> Result.grade(101));
  }

  @Test
  void failingCourseService() {
    var client = mock(CourseClient.class);
    var a = new Account();
    a.id = 3L;
    when(client.lookup(3L, "token")).thenThrow(new IllegalStateException("offline"));
    var summary = new CourseSummary(client);
    for (int i = 0; i < 4; i++) assertEquals(false, summary.load(a, "token").get("available"));
    assertEquals("OPEN", summary.breaker.getState().name());
    verify(client, times(3)).lookup(3L, "token");
  }

  @Test
  void registrationValidation() throws Exception {
    var controller = new Authentication();
    controller.db = mock(Directory.class);
    var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new Errors()).build();
    mvc
      .perform(
        post("/api/auth/register")
          .contentType("application/json")
          .content("{\"name\":\" \",\"email\":\"bad\"}")
      )
      .andExpect(status().isBadRequest());
    verifyNoInteractions(controller.db);
  }

  @Test
  void studentVisibility() {
    var db = new Directory();
    db.enrollments = mock(Enrollments.class);
    var student = new Account();
    student.role = "STUDENT";
    student.id = 4L;
    db.visible(student);
    verify(db.enrollments).findByStudentId(4L);
    verifyNoMoreInteractions(db.enrollments);
  }

  @Test
  void invalidMark() throws Exception {
    var mvc = MockMvcBuilders.standaloneSetup(new Marks()).setControllerAdvice(new Errors()).build();
    mvc
      .perform(
        put("/api/marks/1")
          .principal(() -> "5")
          .contentType("application/json")
          .content("{\"score\":101}")
      )
      .andExpect(status().isBadRequest());
  }
}
