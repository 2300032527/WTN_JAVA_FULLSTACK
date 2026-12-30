# Student Management Microservices

Three independent Spring Boot 3.4.1 (Java 21) Maven microservices using the **database-per-service** pattern and **loose ID-only coupling** (the original monolith remains intact in `../student-management`).

| Service | Port | MySQL Database | Swagger UI |
| --- | --- | --- | --- |
| `student-service` | `8081` | `student_service_db` | `http://localhost:8081/swagger-ui.html` |
| `course-service` | `8082` | `course_service_db` | `http://localhost:8082/swagger-ui.html` |
| `marks-service` | `8083` | `marks_service_db` | `http://localhost:8083/swagger-ui.html` |

> **Database setup:** Ensure MySQL is running on `localhost:3306`. Each database is auto-created via `createDatabaseIfNotExist=true`. Update `spring.datasource.password` in each service's `src/main/resources/application.properties` if your local MySQL password is not `root`.

---

## Run Each Service

Open three separate PowerShell terminals and run:

```powershell
# Terminal 1 — student-service (8081)
cd c:\day3\microservices\student-service
mvn spring-boot:run

# Terminal 2 — course-service (8082)
cd c:\day3\microservices\course-service
mvn spring-boot:run

# Terminal 3 — marks-service (8083)
cd c:\day3\microservices\marks-service
mvn spring-boot:run
```

### Importing into Eclipse / IntelliJ
- **Eclipse:** `File → Import → Maven → Existing Maven Projects`, select `c:\day3\microservices`, check all three `pom.xml` projects (`student-service`, `course-service`, `marks-service`), and click **Finish**. Run each `*ServiceApplication.java` as a Spring Boot App.
- **IntelliJ IDEA:** Open each folder's `pom.xml` or attach all three as Maven modules.

---

## Loose Coupling & Future Orchestration

- Services store **scalar IDs only** (`departmentId`, `studentId`, `courseId`) with zero cross-service JPA joins.
- Each service starts and operates independently even when peer services are offline.
- For future synchronous orchestration (e.g., validating `studentId` / `courseId` from `marks-service`), `services.student.url` and `services.course.url` are already defined in `marks-service/src/main/resources/application.properties` for use with Spring's `RestClient` or `WebClient`.

---

## Sample `curl` / Postman Requests

### 1. `student-service` (`http://localhost:8081`)
```bash
# Create student
curl -X POST http://localhost:8081/students \
  -H "Content-Type: application/json" \
  -d '{"studentName":"Priya Nair","email":"priya@example.com","departmentId":1}'

# Get all / by ID / update / delete
curl http://localhost:8081/students
curl http://localhost:8081/students/1
curl -X PUT http://localhost:8081/students/1 \
  -H "Content-Type: application/json" \
  -d '{"studentName":"Priya N.","email":"priya@example.com","departmentId":1}'
curl -X DELETE http://localhost:8081/students/1
```

### 2. `course-service` (`http://localhost:8082`)
```bash
# Create course
curl -X POST http://localhost:8082/courses \
  -H "Content-Type: application/json" \
  -d '{"title":"Database Management Systems","credits":4,"departmentId":1}'

# Get all / by ID / update / delete
curl http://localhost:8082/courses
curl http://localhost:8082/courses/1
curl -X PUT http://localhost:8082/courses/1 \
  -H "Content-Type: application/json" \
  -d '{"title":"DBMS","credits":4,"departmentId":1}'
curl -X DELETE http://localhost:8082/courses/1
```

### 3. `marks-service` (`http://localhost:8083`)
```bash
# Create marks (auto-calculates grade: A+, A, B, C, D, F)
curl -X POST http://localhost:8083/marks \
  -H "Content-Type: application/json" \
  -d '{"studentId":1,"courseId":1,"marks":87.5}'

# Get all / by ID / by studentId / update / delete
curl http://localhost:8083/marks
curl http://localhost:8083/marks/1
curl http://localhost:8083/marks/student/1
curl -X PUT http://localhost:8083/marks/1 \
  -H "Content-Type: application/json" \
  -d '{"studentId":1,"courseId":1,"marks":93.0}'
curl -X DELETE http://localhost:8083/marks/1
```
