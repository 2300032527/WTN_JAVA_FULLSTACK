# Modular Monolith Architecture — `student-management`

This document covers **Exercise 2 (Module Dependencies)**, **Exercise 3 (Architecture Diagram)**, and **Exercise 4 (Monolithic vs. Microservices Comparison)** for the `student-management` Spring Boot 3.4.1 (Java 21) application.

---

## 1. Module Overview (Exercise 1)

All four domain modules live inside a **single deployable Spring Boot JAR** and share a **single MySQL database (`studentdb`)**:

| Module | Package | Base URL | Owned Table(s) |
| --- | --- | --- | --- |
| **Department** | `com.example.studentmanagement.department` | `/api/monolith/departments` | `monolith_departments` |
| **Course** | `com.example.studentmanagement.course` | `/api/monolith/courses` | `monolith_courses` |
| **Student** | `com.example.studentmanagement.student` | `/api/monolith/students` | `monolith_students`, `monolith_student_courses` |
| **Marks** | `com.example.studentmanagement.marks` | `/api/monolith/marks` | `monolith_marks` |

> Existing Day 1–6 endpoints (`/students`, `/departments`), entities (`students`, `addresses`, `departments`, `courses`, `student_courses`), validation, exception handlers, OpenAPI docs, and tests remain intact and unbroken.

---

## 2. Module Dependencies (Exercise 2)

### Direct Compile-Time & Runtime Dependencies

| Module | Depends On (Domain Modules) | Reason |
| --- | --- | --- |
| **Department** | *(None)* | Leaf module; no dependency on other domain modules. |
| **Course** | `DepartmentModuleService` | Validates `departmentId` exists before creating a course. |
| **Student** | `DepartmentModuleService`, `CourseModuleService` | Validates `departmentId` and every ID in `enrolledCourseIds` before creating/updating a student. |
| **Marks** | `StudentModuleService`, `CourseModuleService` | Validates `studentId` and `courseId` exist before recording marks; enforces score range (`0–100`) and calculates letter grades. |

### Shared Infrastructure Dependencies

All four modules share:
- **Spring Data JPA / Hibernate** (`spring-boot-starter-data-jpa`) for persistence and query generation.
- **Single MySQL database (`studentdb`)** with one `HikariCP` connection pool.
- **Global Exception Handling** (`GlobalExceptionHandler` + `ErrorResponse`, `StudentNotFoundException`, `DuplicateStudentException`, `InvalidMarksException`).
- **Jakarta Bean Validation** (`spring-boot-starter-validation`) for DTO/entity request checks.
- **API Documentation** (`springdoc-openapi-starter-webmvc-ui` + `OpenApiConfig`).
- **Shared Transaction Boundary**: `@Transactional` operates over the single JDBC DataSource, allowing atomic ACID commits/rollbacks across modules within one method call.

### How Circular Dependencies Are Avoided

1. **ID-Based References Instead of Bidirectional Entity Graphs**:
   - `CourseRecord` stores `Long departmentId` instead of a `@ManyToOne DepartmentRecord` object with a reverse `@OneToMany` list.
   - `StudentRecord` stores `Long departmentId` and `Set<Long> enrolledCourseIds` instead of circular `@ManyToMany` entity references.
   - `StudentMarks` stores `Long studentId` and `Long courseId` with a composite unique constraint (`student_id`, `course_id`).
2. **Strict Acyclic Dependency Graph (DAG)**:
   - `Marks -> Student -> Course -> Department` (all arrows point downward; no reverse imports).
3. **Service-Layer Boundaries**:
   - Cross-module checks call the target module's `@Service` (e.g., `departmentService.existsById(id)`) rather than injecting another module's `JpaRepository` directly.
4. **DTO / Record Contracts When Extracting Later**:
   - Because modules already communicate by ID and service interface, any module can later be extracted into a separate service by replacing the in-process service call with an HTTP/REST or message client.

---

## 3. Monolithic Architecture Diagram (Exercise 3)

### Mermaid Diagram

```mermaid
flowchart TB
    Client["Clients: Browser / Swagger UI / Postman"]

    subgraph Monolith["Single Spring Boot Monolith JAR (port 8080)"]
        direction TB
        Shared["Shared Layer: GlobalExceptionHandler | Validation | OpenApiConfig"]

        subgraph DeptMod["Department Module"]
            DC["DepartmentModuleController"] --> DS["DepartmentModuleService"] --> DR["DepartmentRecordRepository"]
        end

        subgraph CourseMod["Course Module"]
            CC["CourseModuleController"] --> CS["CourseModuleService"] --> CR["CourseRecordRepository"]
        end

        subgraph StudentMod["Student Module"]
            SC["StudentModuleController"] --> SS["StudentModuleService"] --> SR["StudentRecordRepository"]
        end

        subgraph MarksMod["Marks Module"]
            MC["MarksModuleController"] --> MS["MarksModuleService"] --> MR["StudentMarksRepository"]
        end

        CS -.->|"existsById(departmentId)"| DS
        SS -.->|"existsById(departmentId)"| DS
        SS -.->|"existsById(courseId)"| CS
        MS -.->|"existsById(studentId)"| SS
        MS -.->|"existsById(courseId)"| CS
    end

    DB[("Single MySQL Database: studentdb")]

    Client -->|"HTTP / REST / JSON"| DC
    Client -->|"HTTP / REST / JSON"| CC
    Client -->|"HTTP / REST / JSON"| SC
    Client -->|"HTTP / REST / JSON"| MC

    DR --> DB
    CR --> DB
    SR --> DB
    MR --> DB
```

### ASCII Diagram

```text
  +---------------------------------------------------------------+
  |              Clients: Browser / Swagger UI / Postman          |
  +------------------------------+--------------------------------+
                                 | HTTP / REST / JSON
                                 v
  +---------------------------------------------------------------+
  |         Single Spring Boot Monolith JAR (Port 8080)           |
  |  [Shared: GlobalExceptionHandler | Validation | Springdoc]    |
  |                                                               |
  |  +-------------+ +-------------+ +-------------+ +----------+ |
  |  | Department  | |   Course    | |   Student   | |  Marks   | |
  |  | Controller  | | Controller  | | Controller  | |Controller| |
  |  |      |      | |      |      | |      |      | |    |     | |
  |  |      v      | |      v      | |      v      | |    v     | |
  |  |   Service   | |   Service   | |   Service   | | Service  | |
  |  |      |      | |      |      | |      |      | |    |     | |
  |  |      v      | |      v      | |      v      | |    v     | |
  |  | Repository  | | Repository  | | Repository  | |Repository| |
  |  +------+------+ +------+------+ +------+------+ +----+-----+ |
  |         |               |               |             |       |
  |   Deps: Marks -> Student -> Course -> Department (ID-based)   |
  +---------+---------------+---------------+-------------+-------+
            |               |               |             |
            +---------------+-------+-------+-------------+
                                    | JDBC (HikariCP)
                                    v
                  +-----------------------------------+
                  |   Single MySQL DB: studentdb      |
                  |  monolith_departments             |
                  |  monolith_courses                 |
                  |  monolith_students                |
                  |  monolith_student_courses         |
                  |  monolith_marks                   |
                  +-----------------------------------+
```

---

## 4. Monolithic vs. Microservices Comparison (Exercise 4)

| Dimension | Modular Monolith (`student-management`) | Microservices (e.g., Capstone Event/Ticket System) |
| --- | --- | --- |
| **Deployment unit & scaling** | Single JAR deployed and scaled as one unit (must scale the whole app even if only `marks` or `search` is busy). | Independent services/containers (e.g., `event-service`, `ticket-booking-service`, `payment-service`, `notification-service`) deployed and scaled individually. |
| **Database coupling & transactions** | Shared `studentdb` database; simple local ACID `@Transactional` commits and joins across tables. | Database-per-service; no direct cross-service SQL joins. Distributed workflows require Sagas, Outbox pattern, or eventual consistency. |
| **Fault isolation** | Lower — an unhandled memory leak, GC pause, or heavy query in one module can degrade or crash the entire JVM. | Higher — a failure in `notification-service` does not bring down `event-service` (with timeouts, retries, and circuit breakers). |
| **Development & debugging complexity** | Low — single repo, single process, easy end-to-end IDE debugging, zero network serialization between modules. | High — requires API Gateway, service discovery, distributed tracing, contract testing, CI/CD per service, and network failure handling. |
| **Communication overhead** | In-process method calls (nanoseconds). | Network calls over HTTP/gRPC/message brokers (milliseconds + latency/retry overhead). |

### When to Choose Each
- **Choose a Modular Monolith** for small-to-medium teams, early-stage products, academic/CRUD systems like `student-management`, and domains where strong ACID transactions and fast iteration matter more than independent scaling.
- **Split into Microservices** when distinct bounded contexts have very different traffic/scaling profiles, compliance boundaries, or independent team ownership — for example, in a **capstone event/ticket booking platform**, where ticket inventory locking and flash-sale traffic spike independently from event catalog browsing, email/SMS notifications, and payment reconciliation.
