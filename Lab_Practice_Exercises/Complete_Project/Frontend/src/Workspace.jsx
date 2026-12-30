import React, { useState } from "react";
import {
  Plus,
  Trash2,
  Pencil,
  ChevronRight,
  ChevronLeft,
  Search,
  Download,
  BookOpen,
  Users,
  GraduationCap,
  ClipboardList,
  Contact,
  Activity,
  ArrowUpRight,
  Bell,
  X,
  CalendarDays,
  UserPlus,
} from "lucide-react";
import { api, day, initials, mean, go } from "./api";

function Select({ label, name, options, value }) {
  return (
    <label>
      {label}
      <select name={name} required defaultValue={value ?? ""}>
        <option disabled value="">
          Select {label.toLowerCase()}
        </option>
        {options.map((x) => (
          <option key={x.id} value={x.id}>
            {x.name || x.title} {x.email ? "· " + x.email : ""}
          </option>
        ))}
      </select>
    </label>
  );
}
export function PersonFields({ row: r, depts }) {
  return (
    <>
      <label>
        Full name
        <input name="name" required maxLength={80} defaultValue={r.name} />
      </label>
      <label>
        Email address
        <input type="email" required name="email" maxLength={160} defaultValue={r.email} />
      </label>
      <Select name="departmentId" label="Department" options={depts} value={r.departmentId} />
      <label>
        Address (optional)
        <input name="address" maxLength={240} defaultValue={r.address} />
      </label>
      <label>
        {r.id ? "New password (leave empty to keep)" : "Password"}
        <input
          name="password"
          type="password"
          minLength={8}
          maxLength={64}
          required={!r.id}
          placeholder="At least 8 characters"
          autoComplete="new-password"
        />
      </label>
    </>
  );
}
const labels = {
  students: "student",
  faculty: "faculty member",
  departments: "department",
  courses: "course",
  enrollments: "enrollment",
  marks: "mark",
};
function Dialog({ box, close, done, data }) {
  const [err, E] = useState(""),
    [busy, B] = useState(false);
  const { kind: k, row: r = {}, remove } = box;
  const title = (remove ? "Delete " : k === "marks" ? "Record " : r.id ? "Edit " : "Add ") + labels[k];
  async function submit(e) {
    e.preventDefault();
    B(true);
    E("");
    let f = Object.fromEntries(new FormData(e.currentTarget));
    let method = remove ? "DELETE" : r.id ? "PUT" : "POST",
      path = k + (r.id ? "/" + r.id : "");
    if (!f.password) delete f.password;
    if (k === "departments" && !remove) {
      path += "?name=" + encodeURIComponent(f.name);
      f = null;
    }
    if (k === "enrollments") {
      path = remove
        ? "courses/enrollments/" + r.id
        : "courses/" + f.courseId + "/enrollments?student=" + f.studentId;
      f = null;
    }
    try {
      await api(path, method, remove ? null : f);
      await done(remove ? "Record removed" : "Changes saved");
    } catch (e) {
      E(e.message);
    } finally {
      B(false);
    }
  }
  return (
    <div className="shade center" onKeyDown={(e) => e.key === "Escape" && close()}>
      <form className="dialog panel" role="dialog" aria-label={title} onSubmit={submit}>
        <div className="spread">
          <h2>{title}</h2>
          <button type="button" aria-label="Close" className="plain" onClick={close}>
            <X />
          </button>
        </div>
        {remove ? (
          <p>Remove {r.name || r.title || r.label || "this record"}? This action cannot be undone.</p>
        ) : k === "courses" ? (
          <>
            <label>
              Course title
              <input name="title" defaultValue={r.title} maxLength={100} required />
            </label>
            <div className="pair">
              <label>
                Course code
                <input name="code" pattern="[A-Za-z0-9\-]{2,16}" defaultValue={r.code} required />
              </label>
              <label>
                Credits
                <input
                  type="number"
                  name="credits"
                  min="1"
                  max="12"
                  defaultValue={r.credits || 3}
                  required
                />
              </label>
            </div>
            <Select
              name="departmentId"
              label="Department"
              options={data.departments}
              value={r.departmentId}
            />
            <Select name="facultyId" label="Faculty" options={data.faculty} value={r.facultyId} />
          </>
        ) : k === "departments" ? (
          <label>
            Department name
            <input required name="name" maxLength={80} defaultValue={r.name} />
          </label>
        ) : k === "marks" ? (
          <>
            <p>{r.label}</p>
            <label>
              Score out of 100
              <input name="score" type="number" required min="0" max="100" defaultValue={r.score} />
            </label>
          </>
        ) : k === "enrollments" ? (
          <>
            <Select label="Course" name="courseId" options={data.courses} value={r.courseId} />
            <Select name="studentId" label="Student" options={data.students} value={r.studentId} />
          </>
        ) : (
          <PersonFields row={r} depts={data.departments} />
        )}
        {err && <div role="alert">{err}</div>}
        <div className="row end">
          <button type="button" className="secondary" onClick={close}>
            Cancel
          </button>
          <button disabled={busy} className={remove ? "danger" : ""}>
            {remove ? "Delete" : "Save"}
          </button>
        </div>
      </form>
    </div>
  );
}
function Table({ columns, rows, render, filter, criteria, exportable = false }) {
  const [search, Q] = useState(""),
    [page, P] = useState(0),
    [sort, S] = useState("new"),
    [select, V] = useState("");
  const list = rows.filter(
    (r) =>
      (!select || String(r[criteria]) === select) &&
      Object.values(r).join(" ").toLowerCase().includes(search.toLowerCase()),
  );
  if (sort === "new") list.sort((a, b) => b.id - a.id);
  if (sort === "name")
    list.sort((a, b) => (a.name || a.title || "").localeCompare(b.name || b.title || ""));
  if (sort === "score") list.sort((a, b) => (b.score ?? -1) - (a.score ?? -1));
  const curr = Math.min(page, Math.max(0, Math.ceil(list.length / 8) - 1)),
    start = curr * 8;
  const csv = () =>
    [
      columns,
      ...list.map((r) => [
        r.name,
        r.title,
        r.score ?? "Pending",
        r.grade || "",
        r.updated ? day(r.updated) : "",
      ]),
    ]
      .map((line) =>
        line
          .map(
            (x) =>
              '"' +
              String(x)
                .replace(/^[=+@\-\t\r]/, (m) => "'" + m)
                .replaceAll('"', '""') +
              '"',
          )
          .join(","),
      )
      .join("\r\n");
  return (
    <div className="panel table">
      <div className="tools row">
        <div className="search">
          <Search />
          <input
            type="search"
            placeholder="Search records"
            value={search}
            onChange={(e) => {
              Q(e.target.value);
              P(0);
            }}
          />
        </div>
        {filter && (
          <select
            aria-label="Filter"
            value={select}
            onChange={(e) => {
              V(e.target.value);
              P(0);
            }}
          >
            <option value="">{criteria === "departmentId" ? "All departments" : "All courses"}</option>
            {filter.map((x) => (
              <option key={x.id} value={x.id}>
                {x.name || x.title}
              </option>
            ))}
          </select>
        )}
        <select
          aria-label="Sort"
          value={sort}
          onChange={(e) => {
            S(e.target.value);
            P(0);
          }}
        >
          <option value="new">Newest first</option>
          <option value="name">Name A–Z</option>
          {criteria === "courseId" && <option value="score">Highest marks</option>}
        </select>
        {exportable && (
          <a
            className="btn"
            download="academic-report.csv"
            href={"data:text/csv;charset=utf-8," + encodeURIComponent(csv())}
          >
            <Download /> CSV
          </a>
        )}
      </div>
      <div className="scroll">
        <table>
          <thead>
            <tr>
              {columns.map((c) => (
                <th key={c}>{c}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {list.slice(start, start + 8).map((r) => (
              <tr key={r.id}>
                {render(r).map((v, i) => (
                  <td key={i}>{v}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {!list.length && <p className="empty">No matching records</p>}
      <div className="spread tools">
        <span>
          {list.length ? start + 1 : 0}–{Math.min(start + 8, list.length)} of {list.length}
        </span>
        <div className="row">
          <button
            aria-label="Previous page"
            className="secondary"
            disabled={!curr}
            onClick={() => P(curr - 1)}
          >
            <ChevronLeft />
          </button>
          <button
            aria-label="Next page"
            className="secondary"
            disabled={start + 8 >= list.length}
            onClick={() => P(curr + 1)}
          >
            <ChevronRight />
          </button>
        </div>
      </div>
    </div>
  );
}
function Metrics({ items }) {
  return (
    <div className="metrics">
      {items.map(([label, n, Icon, link], i) => (
        <a key={label} href={"#" + link} className={"panel metric c" + i}>
          <span className="tile">
            <Icon />
          </span>
          <div>
            <p>{label}</p>
            <strong>{n}</strong>
          </div>
          <ArrowUpRight />
        </a>
      ))}
    </div>
  );
}
function Performance({ courses, records }) {
  const [selected, S] = useState("");
  const items = records.filter((r) => r.grade && (!selected || r.courseId == selected));
  const grades = ["A+", "A", "B", "C", "D", "F"];
  const values = grades.map((g) => items.filter((r) => r.grade === g).length);
  const max = Math.max(...values, 1);
  return (
    <section className="panel">
      <div className="spread">
        <h2>Grade distribution</h2>
        <select aria-label="Course chart filter" onChange={(e) => S(e.target.value)}>
          <option value="">All courses</option>
          {courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.code}
            </option>
          ))}
        </select>
      </div>
      <p>{items.length} results published</p>
      <div className="chart">
        {grades.map((g, i) => (
          <div key={g}>
            <b>{values[i]}</b>
            <div
              style={{
                height: (values[i] / max) * 78 + "%",
                background: i === 5 ? "#eb8668" : i % 2 ? "#8e91f8" : "#5857dd",
              }}
            />
            <span>{g}</span>
          </div>
        ))}
      </div>
    </section>
  );
}
function Badge({ r }) {
  return (
    <span className={"pill " + (!r.grade ? "pending" : r.grade === "F" ? "low" : "")}>
      {r.grade || "Pending"}
    </span>
  );
}
export function Workspace({ section: k, data: d, user: u, admin, student, refresh, tell }) {
  const [box, B] = useState(null),
    [tab, T] = useState(false);
  const lookup = (key, id) => d[key]?.find((a) => a.id === id);
  const dep = (r) => lookup("departments", r.departmentId)?.name;
  const records = d.enrollments.map((e) => {
    const mark = d.marks.find((m) => m.enrollmentId === e.id),
      person = lookup("students", e.studentId),
      course = lookup("courses", e.courseId);
    return {
      ...mark,
      ...e,
      name: person?.name || "Student #" + e.studentId,
      title: course?.title || "Course #" + e.courseId,
      code: course?.code,
      label: (person?.name || "Student") + " · " + (course?.title || "Course"),
    };
  });
  const completed = records.filter((r) => r.grade),
    avg = mean(completed),
    pending = records.length - completed.length;
  const edit = (kind, row = {}, remove = false) => B({ kind, row, remove });
  const actions = (r, kind = k) => (
    <div className="row">
      {kind !== "enrollments" && (
        <button title="Edit" className="plain" onClick={() => edit(kind, r)}>
          <Pencil />
        </button>
      )}
      {(kind !== "marks" || r.grade) && (
        <button title="Delete" className="plain red" onClick={() => edit(kind, r, true)}>
          <Trash2 />
        </button>
      )}
    </div>
  );
  const title = (s, t, extra) => (
    <div className="spread title">
      <div>
        <h1>{s}</h1>
        <p>{t}</p>
      </div>
      {extra}
    </div>
  );
  const add = (kind) => (
    <button onClick={() => edit(kind)}>
      <Plus />
      Add {labels[kind]}
    </button>
  );
  const score = (r) => (r.grade ? r.score + "/100" : "—");
  const report = (
    <Table
      criteria="courseId"
      filter={d.courses}
      columns={[
        "Student",
        "Course",
        "Marks",
        "Grade",
        "Updated",
        ...(k === "marks" && !student ? ["Actions"] : []),
      ]}
      rows={records}
      exportable={k === "reports"}
      render={(r) => [
        r.name,
        r.title,
        score(r),
        <Badge r={r} />,
        r.updated ? day(r.updated) : "—",
        ...(k === "marks" && !student ? [actions(r)] : []),
      ]}
    />
  );
  const chart = <Performance courses={d.courses} records={records} />;
  function page() {
    if (k === "overview")
      return (
        <>
          {title(
            "Hello, " + u.name.split(" ")[0],
            admin
              ? "Here’s an overview of your campus."
              : student
                ? "Track your courses and academic progress."
                : "Manage your classes and review student performance.",
            admin ? (
              add("students")
            ) : (
              <span className="row date">
                <CalendarDays />
                {day(Date.now())}
              </span>
            ),
          )}
          {student && d.summary?.available === false && <div role="alert">{d.summary.message}</div>}
          <Metrics
            items={[
              ...(student ? [] : [["Students", d.students.length, Users, "students"]]),
              ...(admin ? [["Faculty", d.faculty.length, Contact, "faculty"]] : []),
              ["Courses", d.courses.length, BookOpen, "courses"],
              ["Average score", avg === null ? "—" : avg + "%", Activity, "reports"],
              ...(!admin ? [["Pending marks", pending, ClipboardList, "marks"]] : []),
              ...(student
                ? [
                    [
                      "Credits enrolled",
                      d.courses.reduce((a, b) => a + b.credits, 0),
                      GraduationCap,
                      "courses",
                    ],
                  ]
                : []),
            ]}
          />
          <div className="pair charts">
            {chart}
            <section className="panel">
              <div className="spread">
                <h2>Mark entry</h2>
                <a href="#marks">
                  View marks <ChevronRight />
                </a>
              </div>
              <div
                className="ring"
                style={{ "--pct": (completed.length / (records.length || 1)) * 100 + "%" }}
              >
                <div>
                  <strong>{Math.round((100 * completed.length) / (records.length || 1))}%</strong>
                  <p>Published</p>
                </div>
              </div>
              <div className="spread legend">
                <span>
                  ● Published <b>{completed.length}</b>
                </span>
                <span>
                  ○ Pending <b>{pending}</b>
                </span>
              </div>
            </section>
          </div>
          <section className="panel">
            <div className="spread">
              <h2>{student ? "My courses" : "Course overview"}</h2>
              <a href="#courses">
                View all <ChevronRight />
              </a>
            </div>
            <div className="scroll">
              <table>
                <thead>
                  <tr>
                    <th>Course</th>
                    <th>Code</th>
                    <th>Credits</th>
                    <th>{student ? "Marks" : "Enrolled"}</th>
                    <th>{student ? "Grade" : "Average"}</th>
                  </tr>
                </thead>
                <tbody>
                  {d.courses.slice(0, 5).map((c, i) => {
                    const list = records.filter((e) => e.courseId === c.id),
                      m = mean(list.filter((e) => e.grade));
                    return (
                      <tr key={c.id}>
                        <td>
                          <b className={"row c" + (i % 4)}>
                            <span className="tile">
                              <BookOpen />
                            </span>
                            {c.title}
                          </b>
                        </td>
                        <td>{c.code}</td>
                        <td>{c.credits}</td>
                        <td>{student ? score(list[0] || {}) : list.length}</td>
                        <td>{student ? <Badge r={list[0] || {}} /> : m === null ? "—" : m + "%"}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
            {!d.courses.length && <p>No assigned courses yet.</p>}
          </section>
        </>
      );
    if (k === "students" || k === "faculty")
      return (
        <>
          {title(
            k === "students" ? "Students" : "Faculty",
            d[k].length + " people in your directory",
            admin && add(k),
          )}
          <Table
            columns={["Name", "Email", "Department", "Joined", ...(admin ? ["Actions"] : [])]}
            rows={d[k]}
            filter={d.departments}
            criteria="departmentId"
            render={(r) => [
              <b className="row">
                <span className="avatar">{initials(r.name)}</span>
                {r.name}
              </b>,
              r.email,
              dep(r),
              day(r.joined),
              ...(admin ? [actions(r)] : []),
            ]}
          />
        </>
      );
    if (k === "departments")
      return (
        <>
          {title("Departments", "Organize students and courses by department.", add(k))}
          <Table
            columns={["Name", "Students", "Faculty", "Courses", "Actions"]}
            rows={d.departments}
            render={(r) => [
              r.name,
              ...["students", "faculty", "courses"].map(
                (key) => d[key].filter((a) => a.departmentId === r.id).length,
              ),
              actions(r),
            ]}
          />
        </>
      );
    if (k === "courses")
      return (
        <>
          {title(
            "Courses",
            student ? "Your enrolled courses." : "View course details and student rosters.",
            admin && add(tab ? "enrollments" : k),
          )}
          {!student && (
            <div className="row tabs">
              <button className={tab ? "secondary" : ""} onClick={() => T(false)}>
                Courses
              </button>
              <button className={!tab ? "secondary" : ""} onClick={() => T(true)}>
                Enrollments
              </button>
            </div>
          )}
          {tab ? (
            <Table
              key="e"
              columns={["Student", "Course", "Code", ...(admin ? ["Actions"] : [])]}
              rows={records}
              filter={d.courses}
              criteria="courseId"
              render={(r) => [r.name, r.title, r.code, ...(admin ? [actions(r, "enrollments")] : [])]}
            />
          ) : (
            <Table
              key="c"
              rows={d.courses}
              filter={d.departments}
              criteria="departmentId"
              columns={[
                "Course",
                "Code",
                "Department",
                "Credits",
                ...(admin ? ["Faculty", "Actions"] : []),
              ]}
              render={(r) => [
                r.title,
                r.code,
                dep(r),
                r.credits,
                ...(admin ? [lookup("faculty", r.facultyId)?.name, actions(r)] : []),
              ]}
            />
          )}
        </>
      );
    if (k === "marks")
      return (
        <>
          {title(
            "Marks",
            student
              ? "Your published marks and pending results."
              : "Select the pencil to record or update a mark out of 100.",
          )}
          {report}
        </>
      );
    if (k === "reports")
      return (
        <>
          {title(
            "Academic reports",
            "Grades: A+ 90–100, A 80–89, B 70–79, C 60–69, D 50–59, F below 50.",
          )}
          {chart}
          {report}
        </>
      );
    if (k === "notifications")
      return (
        <>
          {title(
            "Notifications",
            "Recent updates to your account.",
            <button onClick={refresh}>Refresh</button>,
          )}
          <section className="panel">
            {!d.notifications.length && <p>No notifications yet.</p>}
            {d.notifications.map((n) => (
              <div className="notice row" key={n.id}>
                <Bell />
                <div>
                  {n.message}
                  <p>{new Date(n.created).toLocaleString()}</p>
                </div>
              </div>
            ))}
          </section>
        </>
      );
    return (
      <>
        {title("My profile", "Account information")}
        <section className="panel">
          <h2>{u.name}</h2>
          <p>
            {u.role} · #{u.id}
          </p>
          <p>{u.email}</p>
          <p>{dep(u)}</p>
          <p>{u.address}</p>
          <p>Joined {day(u.joined)}</p>
        </section>
      </>
    );
  }
  return (
    <>
      {page()}
      {box && (
        <Dialog
          data={d}
          box={box}
          close={() => B(null)}
          done={async (m) => {
            B(null);
            tell(m);
            await refresh();
          }}
        />
      )}
    </>
  );
}
