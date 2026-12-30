# Gather · Event management and ticket booking

Double-click **platform_run.bat** from D:\Capstone_Project. Keep the window open until it prints "Gather is ready". Visit http://127.0.0.1:8080/ if the browser does not open automatically. Use **platform_stop.bat** before restarting. The first run can take several minutes.

## Project files

| File or folder | Purpose |
| --- | --- |
| `frontend/` | React pages, styling and npm dependencies. |
| `backend/` | Spring Boot services, gateway, discovery, Kafka and tests. |
| `runtime/` | Local MySQL data, keys, process IDs and service logs. Keep this folder private and intact. |
| `platform_run.bat` | Builds and starts the application and opens the browser. |
| `platform_stop.bat` | Stops the services launched for this project. |
| `.gitignore` | Excludes local credentials, database files, logs and generated builds from Git. |
| `README.md` | Setup, demo accounts, service ports and testing instructions. |

Both batch files call `backend/scripts/platform.ps1`. Keep it in place. The optional integration test is in `backend/scripts/smoke.mjs`.

## Requirements

Windows PowerShell 5.1, JDK 21, Maven 3.9, Node 22 with npm and MySQL Server 8.0. Put java, mvn.cmd, npm.cmd and mysql.exe on PATH. mysqld.exe and mysqladmin.exe must be alongside mysql.exe. Allow Maven Central and the npm registry for dependency downloads. Kafka is provisioned by Maven. Docker is optional and unused.

- The launcher builds React, runs the JUnit tests and packages the Maven modules. An unchanged build can be started with `platform_run.bat -SkipBuild`. Use `-NoBrowser` for terminal use.
- By default the eight business applications share JVM class memory. Each has its own Spring application context, Tomcat port, JDBC pool, REST controller and Eureka registration. To start each application in its own JVM use `platform_run.bat -Separate` on a machine with sufficient available RAM.
- Local MySQL runs on loopback port 3317 with a separate data directory. Existing MySQL on 3306 is untouched. The first auth startup creates tables and seeds an empty database. Keep the entire runtime folder private. It contains generated credentials, signing key, logs and persistent data. Do not commit or share it.
- The launcher records process IDs and start times. Stop only targets matching processes. On partial startup failure use platform_stop.bat, inspect runtime/<name>.log and .err, resolve any port conflict and restart.
- The gateway serves the built SPA. For frontend work, run npm.cmd run build from frontend and refresh. Routes use URL fragments.

## Demo accounts

The initial password for all three accounts is `Gather@2026`. Set DEMO_PASS before the very first launch to customize it. Changing this variable later does not change saved accounts.

| Sign in | Demo |
| --- | --- |
| organizer@gather.test | Dashboard → Create event. Add a future date, venue, price in whole INR, capacity, description and optional JPEG/PNG. |
| admin@gather.test | Dashboard → review details and approve. Admin → maintain categories and account roles. |
| user@gather.test | Explore → select event → reserve → confirm. My tickets → download the QR image. Notifications lists confirmations. |

Open separate browser sessions to demonstrate the roles. Organizer → Dashboard → Attendance & report → allow camera access and show the QR on a second screen, or paste the UUID printed beside the QR. Repeated check-ins are rejected. Export CSV for the attendee list. The entry desk can open before the scheduled start for demonstrations.

One ticket per account and event. A 15-minute hold counts against availability. An expired hold automatically stops counting. A held reservation can be resumed from My tickets. Published events with current reservations or confirmed passes are locked against edits. Events with booking history are kept for reporting. Changes to an editable event require fresh approval.

## Service map

| Port | Application | Gateway prefix |
| --- | --- | --- |
| 8080 | Spring Cloud Gateway MVC and React | / |
| 8081 | AuthService | /api/auth |
| 8082 | UserService | /api/users |
| 8083 | EventService | /api/events |
| 8084 | OrganizerService | /api/organizers |
| 8085 | TicketService | /api/tickets |
| 8086 | PaymentService | /api/payments |
| 8087 | CheckInService | /api/checkin |
| 8088 | NotificationService | /api/notifications |
| 8761 | Eureka registry | http://127.0.0.1:8761/ |

Swagger UI on each business port at /swagger-ui/index.html and JSON at /v3/api-docs. For example http://127.0.0.1:8083/swagger-ui/index.html. POST /api/auth/login with email and password as JSON, then send Authorization: Bearer <token>. JWT sessions last eight hours. Roles are rechecked on each request. The gateway uses fixed local destinations. Eureka provides registration and visibility.

The business applications use one shared Maven module under backend/services. The unit property selects which controller is active. All applications use the same gather schema to coordinate event and ticket row locks via Spring Data JPA. The auth application runs Hibernate schema updates before other applications validate the schema. The separate discovery, gateway and broker modules are standalone executables.

Payment and check-in publish activity messages after commit. NotificationService consumes them using Spring Kafka and stores per-user messages. The local single-node Apache Kafka KRaft broker uses Spring Kafka's embedded test harness on a dynamic port recorded in runtime/broker.txt. Its queue is temporary. Database rows persist across restarts. Delivery during outages is best effort. No external email or SMS is sent.

## Payments and testing

Without credentials, checkout explicitly simulates payment. Free tickets require no gateway. To use Razorpay test checkout, set RAZORPAY_KEY_ID (rzp_test_...) and RAZORPAY_KEY_SECRET in the process environment before starting the launcher. Enable automatic capture on the test account. The server creates orders in paise, checks the returned signature and verifies captured amount, currency and order ID. Never enter live keys. See [Razorpay test integration](https://razorpay.com/docs/payments/payment-gateway/web-integration/standard/integration-steps/).

Run `mvn.cmd -f backend/pom.xml test` for JUnit and Mockito. With simulation enabled and initial demo accounts available, `node backend/scripts/smoke.mjs` exercises the gateway through registration, review, purchase, QR, attendance and Kafka. It adds a test account, one sold-out workshop and one pass to the local database per run.

This is a local capstone environment. Before production use, replace seeded credentials, secure deployment secrets, isolate data ownership, use a durable broker and transactional outbox, and implement webhook reconciliation for delayed or interrupted payments and refunds.

