import assert from "node:assert/strict";
const root = "http://127.0.0.1:8180/api/";
const password = process.env.DEMO_PASS || "EduSphere@2026";
async function call(path, token = "", method = "GET", body, status = 200) {
  const r = await fetch(root + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: "Bearer " + token } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const txt = await r.text();
  assert.equal(
    r.status,
    status,
    method + " " + path + " returned " + r.status + ": " + txt.slice(0, 200),
  );
  return txt && JSON.parse(txt);
}
const login = async (email) => (await call("auth/login", "", "POST", { email, password })).token;
const admin = await login("admin@edu.test"),
  teacher = await login("faculty@edu.test"),
  student = await login("student@edu.test");
const depts = await call("auth/departments"),
  stamp = Date.now();
await call("students", "", "GET", null, 401);
await call("faculty", student, "GET", null, 403);
const me = await call("auth/me", student);
const self = await call("students/" + me.id + "/summary", student);
assert.equal(self.available, true);
assert.equal(self.courses.length, (await call("courses", student)).length);
console.log("PASS login, role boundaries, Eureka gateway and Feign lookup");
const temp = {
  name: "Verification Student",
  email: "test" + stamp + "@edu.test",
  departmentId: depts[0].id,
  password,
};
let record, assigned;
try {
  record = await call("auth/register", "", "POST", temp);
  await call("auth/register", "", "POST", temp, 409);
  const test = await login(temp.email);
  const courses = await call("courses", teacher);
  assigned = await call("courses/" + courses[0].id + "/enrollments?student=" + record.id, admin, "POST");
  await call("marks/" + assigned.id, teacher, "PUT", { score: 102 }, 400);
  await call("marks/" + assigned.id, test, "PUT", { score: 70 }, 403);
  const other = (await call("courses", admin)).find((c) => c.facultyId !== courses[0].facultyId);
  const foreign = (await call("courses/enrollments", admin)).find((e) => e.courseId === other.id);
  await call("marks/" + foreign.id, teacher, "PUT", { score: 60 }, 403);
  await call("marks/" + assigned.id, teacher, "PUT", { score: 88 });
  assert.equal((await call("marks", test))[0].grade, "A");
  assert.equal((await call("students", test)).length, 1);
  console.log("PASS registration, duplicates, enrollment, marks validation, grade and access checks");
  let msgs = [];
  for (let i = 0; i < 30; i++) {
    msgs = await call("notifications", test);
    if (msgs.length >= 3) break;
    await new Promise((resolve) => setTimeout(resolve, 1000));
  }
  assert.ok(msgs.some((m) => m.message.includes("registration")));
  assert.ok(msgs.some((m) => m.message.includes("88/100")));
  console.log("PASS Kafka notification delivery");
} finally {
  if (assigned) {
    if ((await call("marks", admin)).some((m) => m.enrollmentId === assigned.id))
      await call("marks/" + assigned.id, teacher, "DELETE");
    await call("courses/enrollments/" + assigned.id, admin, "DELETE");
  }
  if (record) await call("students/" + record.id, admin, "DELETE");
}
console.log("PASS removed temporary academic records");
