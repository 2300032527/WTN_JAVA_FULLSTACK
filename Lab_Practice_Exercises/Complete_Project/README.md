# EduSphere

EduSphere is a student management portal built with React, Spring Boot, Spring Security, MySQL and Kafka. Administrators maintain academic records, faculty publish marks, and students review their courses, results and notifications.

## Run on Windows

1. Install **JDK 21**, **Maven 3.9**, **Node.js 22 with npm** and **MySQL Server 8.0**. Git is needed only to clone the repository. Put the JDK, Maven, Node and MySQL bin folders on PATH. MySQL Workbench alone is insufficient.
2. Open a fresh Command Prompt. Check `java -version`, `mvn -version`, `node -v`, `npm -v`, `mysql --version`, `mysqld --version` and `mysqladmin --version`. Maven should report Java 21.
3. Double-click **platform_run.bat** in this folder. Keep the console open during setup. The first build downloads packages from npm and Maven Central, runs tests and initializes MySQL. Allow several minutes. No local MySQL password or separate Kafka installation is required.
4. When the console reports that EduSphere is ready, open [the academic portal](http://127.0.0.1:8180/). The launcher opens it automatically by default.
5. Double-click **platform_stop.bat** to shut down this project's processes before moving the folder or restarting. The database and generated keys stay in runtime.

For a quicker restart after a successful build, run `platform_run.bat -SkipBuild`. Use the normal command after source changes. Add `-NoBrowser` to suppress automatic browser launch. Use `platform_run.bat -Separate` to launch the six business services in separate JVMs on a machine with enough RAM. The default uses six Spring contexts and ports in one JVM. The gateway, registry, Kafka and MySQL are separate processes in both modes.

## Demo accounts

| Role | Email | Try this |
| --- | --- | --- |
| Admin | admin@edu.test | Add a student, create a course and open Courses → Enrollments to assign a student. |
| Faculty | faculty@edu.test | Under Marks, click the pencil next to a student in an assigned course and save a score. |
| Student | student@edu.test | Review grades in Marks, download a CSV under Reports and read Notifications. |

Initial password for all three demo accounts is **EduSphere@2026**. The role buttons on the login page fill in these local demo credentials. Click Sign in to authenticate. Set DEMO_PASS before first launch to choose a different initial password and enter it manually. Existing passwords do not change on restart. Public sign-up creates a student only.

Use separate browser tabs to demonstrate different roles. Reloading clears the in-memory access token. Use the circular refresh button in the portal to fetch changes without signing out. The moon button changes the theme.

## Project layout

| Path | Contents |
| --- | --- |
| Frontend | Vite and React application, dependency lock and Playwright checks |
| Backend/services | Auth, student, faculty, course, marks and notification applications, shared entities and tests |
| Backend/discovery, Backend/gateway, Backend/broker | Eureka registry, gateway and local Kafka KRaft broker |
| Backend/database/schema.sql | Idempotent MySQL table creation script used by the launcher |
| Backend/scripts | Launch helper and API verification script |
| documentation | [Architecture, ER diagram and API guide](documentation/Architecture.md), [Postman collection](documentation/EduSphere.postman_collection.json), screenshots and demonstration instructions |
| runtime | Generated local database, keys, process IDs and logs. Never upload this folder. |

## Local ports and troubleshooting

The portal and API gateway use 8180. The six services use 8181–8186. The [Eureka registry](http://127.0.0.1:8762/) uses 8762. The project runs a separate MySQL server on 3327 and uses a dynamically chosen local Kafka port recorded in runtime/broker.txt. The ordinary MySQL service on 3306 can stay running.

If startup fails, read the console and runtime logs, then use platform_stop.bat before retrying. Look for services.log in compact mode, each unit's log in separate mode, and mysql.err, gateway.log or broker.log for infrastructure errors. Keep the runtime directory and its keys together. Never delete runtime to resolve a startup error, as it contains the database. If the database already exists and the demo password was changed, use the current credentials. After switching branches or changing npm dependencies, run `npm.cmd ci` inside Frontend before starting.

## Tests and demonstration

From the project root, run `mvn.cmd -f Backend/pom.xml test` for JUnit, Mockito and MockMvc. With the default demo data and services running, run `node Backend/scripts/verify.mjs` for the integration test. It creates and removes its own academic records. A registration notice remains for the demo administrator. Use a development database.

For the browser test, install Chrome and run `npm.cmd exec -- playwright test` from Frontend. It uses default demo accounts, checks invalid inputs and saves screenshots in documentation/screenshots. Import the Postman collection and execute the sign-in request before other requests. See [the demo walkthrough](documentation/Demo.md).

## Sharing

Commit the source folders, documentation, both batch files, README and .gitignore. The runtime folder is generated on first launch. Never upload private keys, the local database, real student records, node_modules, dist or target folders. A fresh clone starts with demonstration data. This project is designed for local teaching and evaluation. Public deployment would require replacing demo credentials, configuring TLS and production secrets, and adding durable event delivery and backups.