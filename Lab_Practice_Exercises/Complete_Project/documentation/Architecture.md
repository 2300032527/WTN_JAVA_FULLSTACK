# EduSphere architecture

The portal replaces separate rosters, enrollment lists and mark sheets with one role-aware academic record. The React client calls one gateway. Each service verifies the bearer token and reads the current role from MySQL.

```mermaid
flowchart TB
 Browser[React portal] --> G[Spring Cloud Gateway 8180]
 G <-->|service registry| E[Eureka 8762]
 G --> A[Authentication 8181]
 G --> S[Students 8182]
 G --> F[Faculty 8183]
 G --> C[Courses 8184]
 G --> M[Marks 8185]
 G --> N[Notifications 8186]
 S -->|OpenFeign and Resilience4j| C
 A & S & C & M -->|after commit| K[Kafka student-events]
 K --> N
 A & S & F & C & M & N --> DB[(MySQL edu 3327)]
```

The shared service module selects one controller group with the unit property. The default launcher runs six independent HTTP contexts inside one Java process for lower memory usage. The separate mode runs the same services as individual processes. Each registers with Eureka. The gateway uses discovery-based routing and Spring Cloud LoadBalancer. This teaching setup shares one schema for referential integrity and one JWT signing secret. Separate processes still share a database.

## Data model

```mermaid
erDiagram
 DEPARTMENT ||--o{ ACCOUNT : contains
 DEPARTMENT ||--o{ COURSE : offers
 ACCOUNT ||--o{ COURSE : teaches
 ACCOUNT ||--o{ ENROLLMENT : joins
 COURSE ||--o{ ENROLLMENT : has
 ENROLLMENT ||--o| RESULT : receives
 ACCOUNT ||--o{ NOTICE : receives
 DEPARTMENT {
  bigint id PK
  varchar name UK
 }
 ACCOUNT {
  bigint id PK
  varchar email UK
  varchar role
  bigint department_id FK
  varchar address
 }
 COURSE {
  bigint id PK
  varchar code UK
  bigint faculty_id FK
  bigint department_id FK
  int credits
 }
 ENROLLMENT {
  bigint id PK
  bigint course_id FK
  bigint student_id FK
 }
 RESULT {
  bigint id PK
  bigint enrollment_id FK,UK
  int score
  datetime updated
 }
 NOTICE {
  bigint id PK
  bigint recipient FK
  varchar event_key UK
  varchar message
 }
```

The account role distinguishes administrators, faculty and students. A single optional address is stored with each account. A student can enroll once per course. A unique enrollment ID links each mark to its student and course. Pending marks have no result row. Unweighted averages use published marks only. Course and department deletion is blocked while other records reference them.

## Service flow

1. Registration validates the public form, fixes the role to STUDENT, hashes the password with BCrypt and inserts the account.
2. A Spring after-commit listener sends welcome and administrator messages to Kafka. The notification consumer persists a message per recipient with a unique event key. Enrollment and marks follow the same path. The local KRaft broker is temporary. Already persisted notices survive restarts. If Kafka fails immediately after a database commit, delivery is best effort.
3. Sign-in issues a four-hour JWT. React keeps it in memory, so refreshing the browser requires signing in again. Server-side role and ownership checks apply even to direct HTTP calls.
4. The student summary delegates to the courses service through OpenFeign. The circuit opens at a 50% failure rate in a five-call window after at least three calls. After 15 seconds it permits trial calls. During outages the summary returns the student plus available=false and a warning. The automated test supplies a failing course client.
5. An administrator assigns a course instructor and enrolls students. The marks service locks the enrollment, checks the instructor or admin role and accepts integer scores of 0 to 100. Reports use the visible roster and can be downloaded as CSV.

## API reference

Prefix every route with `http://127.0.0.1:8180/api/`. Use `Authorization: Bearer <token>` except for login, registration and public department lookup. POST and PUT accept JSON unless a query parameter is shown.

| Route | Methods | Scope |
| --- | --- | --- |
| auth/login, auth/register | POST | Public |
| auth/departments, auth/me | GET | Public directory, signed-in profile |
| students, faculty | GET, POST | Student list scoped by role. Faculty directory and creation require admin. |
| students/{id}, faculty/{id} | GET, PUT, DELETE | Scoped reads, admin changes |
| students/{id}/summary | GET | Student, assigned faculty or admin |
| students/departments?name=... | POST | Admin |
| students/departments/{id} | PUT with name query, DELETE | Admin |
| courses, courses/{id} | GET collection or item, POST collection, PUT or DELETE item | Scoped reads, admin changes |
| courses/student/{id} | GET | Scoped course list |
| courses/enrollments | GET | Scoped roster |
| courses/{id}/enrollments?student=... | POST | Admin |
| courses/enrollments/{id} | DELETE | Admin |
| marks, marks/{enrollmentId} | GET collection, PUT or DELETE item | Scoped reads, instructor or admin changes |
| notifications | GET | Current account |

Invalid input returns 400, missing or invalid credentials 401, denied access 403, missing records 404 and constraint conflicts 409. OpenAPI JSON and Swagger UI are hosted directly on ports 8181–8186 at /v3/api-docs and /swagger-ui/index.html.