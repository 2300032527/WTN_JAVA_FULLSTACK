import assert from "node:assert/strict";
const base = "http://127.0.0.1:8180/api/";
const password = process.env.DEMO_PASS || "EduSphere@2026";
let token = "";
async function request(method, path, body, status = 200) {
  const response = await fetch(base + path, {
    method,
    headers: { "Content-Type": "application/json", Authorization: token ? "Bearer " + token : "" },
    body: body && JSON.stringify(body)
  });
  const text = await response.text();
  assert.equal(response.status, status, method + " " + path + " " + text.slice(0,180));
  return text && JSON.parse(text);
}
const login = async role => (await request("POST","auth/login",{email:role+"@edu.test",password})).token;
token = await login("admin");
const suffix = String(Date.now());
const students = await request("GET","students");
const staff = await request("GET","faculty");
const student = students.find(s=>s.email==="student@edu.test");
const other = students.find(s=>s.id!==student.id);
const admin = token;
token = await login("student");
await request("GET","students/"+other.id,null,403);
await request("GET","courses/student/"+other.id,null,403);
await request("POST","students/departments?name=Forbidden",null,403);
console.log("PASS student isolation");
token = admin;
const dept = await request("POST","students/departments?name=QA"+suffix);
const person = {name:"QA Instructor",email:"instructor"+suffix+"@edu.test",departmentId:dept.id,password};
let faculty, course;
try {
  await request("PUT","students/departments/"+dept.id+"?name=Engineering"+suffix);
  faculty = await request("POST","faculty",person);
  assert.equal((await request("GET","faculty/"+faculty.id)).email,person.email);
  await request("PUT","faculty/"+faculty.id,{...person,name:"Updated instructor"});
  const details = {title:"Test course",code:"QA"+suffix,credits:3,facultyId:faculty.id,departmentId:dept.id};
  course = await request("POST","courses",details);
  await request("PUT","courses/"+course.id,{...details,credits:4});
  assert.equal((await request("GET","courses/"+course.id)).credits,4);
  const created = await request("POST","students",{...person,email:"student"+suffix+"@edu.test",name:"QA Student"});
  try {
    const updated = await request("PUT","students/"+created.id,{name:"Edited student",email:created.email,departmentId:dept.id});
    assert.equal(updated.name,"Edited student");
    assert.equal((await request("GET","students/"+created.id)).name,updated.name);
  } finally {await request("DELETE","students/"+created.id)}
  console.log("PASS department, faculty, course and student CRUD");
} finally {
  if(course)await request("DELETE","courses/"+course.id);
  if(faculty)await request("DELETE","faculty/"+faculty.id);
  await request("DELETE","students/departments/"+dept.id);
}
for(let port=8181;port<=8186;port++){
 const res=await fetch("http://127.0.0.1:"+port+"/v3/api-docs");
 assert.equal(res.status,200);
 console.log(port, Object.keys((await res.json()).paths).length,"documented routes");
}