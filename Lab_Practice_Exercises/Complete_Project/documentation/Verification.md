# Local verification

The following checks were performed against the local demo configuration. The application was launched with the batch file in default compact mode using the no-browser flag. The separate JVM option was not exercised. Browser tests used Chrome with both desktop and mobile viewport sizes.

| Check | Result |
| --- | --- |
| React production build | Passed |
| Maven package with tests | Passed |
| Grade thresholds, registration validation, marks validation, enrollment visibility and a simulated course-service outage | Five JUnit tests passed |
| Login, unauthenticated requests, role restrictions and student isolation | Passed |
| Registration, duplicate email rejection, enrollment, marks publication, score validation and grade calculation | Passed |
| Administrator changes to departments, faculty, course and student records | Passed |
| Instructor attempts to change marks outside assigned courses | Rejected as expected |
| Eureka routing and Feign student summary | Passed |
| Kafka registration and marks notifications | Delivered to the test account |
| OpenAPI documents for six services | All returned HTTP 200 |
| Login, all three dashboards, registration validation, student search, marks validation and student report | Chrome test passed |

## Reproduce

Use the default accounts on a development database with the supplied sample courses. Run the backend test commands from the project root.

```bat
mvn.cmd -f Backend/pom.xml test
node Backend/scripts/verify.mjs
node Backend/scripts/records.mjs
cd Frontend
npm.cmd exec -- playwright test
```

The Node scripts require the running application. They remove their own temporary records when successful. A registration notification can remain in the admin inbox, and generated IDs advance. The duplicate-email test deliberately produces a MySQL unique constraint message in the service log. The script expects HTTP 409. The browser check writes its screenshots to documentation/screenshots.

The circuit breaker test uses a mocked failing client. It checks that the fallback retains the student object and that calls stop after the breaker opens. The test does not shut down a live service. The checked-in Postman collection is provided for interactive use. The automated API checks use Node's fetch client.