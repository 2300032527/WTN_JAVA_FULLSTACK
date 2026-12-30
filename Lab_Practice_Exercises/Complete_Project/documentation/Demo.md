# Capstone demonstration

## A five-minute walkthrough

1. Start the platform. Show the six applications and gateway on [Eureka](http://127.0.0.1:8762/). Open the [architecture and database diagrams](Architecture.md).
2. Register a new student with a unique email. The account starts with no courses. Show the welcome notification after Kafka processes registration.
3. In another tab, sign in as admin. Filter Students by department. Under Courses → Enrollments, choose Add enrollment and assign the new student to Data Structures. The seeded instructor for that course is Vikram Shah.
4. Sign in as faculty. Search for the student on Marks. Try 101 to demonstrate validation. Save 88 and show the A grade.
5. Use the portal refresh button in the student tab. Check the course, grade and notifications. Download the report as a CSV. Show that this account has no faculty or administrator controls.
6. Show the [student API documentation](http://127.0.0.1:8182/swagger-ui/index.html) and the authorization checks in Backend/scripts/verify.mjs. Run the circuit breaker test with `mvn.cmd -f Backend/services/pom.xml "-Dtest=AcademicTest#failingCourseService" test`. The mock client fails, the fourth lookup skips the client and the summary degrades gracefully.

## Screens

[Sign in](screenshots/login.png) · [Admin](screenshots/admin.png) · [Faculty](screenshots/faculty.png) · [Student](screenshots/student.png) · [Grade report](screenshots/report.png) · [Mobile](screenshots/mobile.png)

## Grading and permissions

The score is an integer from 0 to 100. A+ starts at 90, A at 80, B at 70, C at 60 and D at 50. Lower scores receive F. The dashboard includes only published scores in the mean. Pending grades remain blank in the report until published.

An administrator can manage all records. Faculty can update and delete marks for their own courses. Students can only read their own enrollments and marks. Removing a student requires removing dependent marks and enrollments first. Avoid deleting any records needed for another demonstration.