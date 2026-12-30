import React, { useState, useEffect, useRef } from "react";
import { createRoot } from "react-dom/client";
import {
  GraduationCap,
  LayoutDashboard,
  Users,
  BookOpen,
  ClipboardList,
  BarChart3,
  Building2,
  Contact,
  Bell,
  LogOut,
  Sun,
  Moon,
  ArrowRight,
  Menu,
  X,
  RefreshCw,
  UserRound,
} from "lucide-react";
import { api, session, day, go, initials } from "./api";
import Campus from "./Campus";
import { Workspace, PersonFields } from "./Workspace";
import "./style.css";

function Brand() {
  return (
    <div className="brand">
      <span>
        <GraduationCap size={26} />
      </span>
      EduSphere
    </div>
  );
}
function SignIn({ register, depts, onLogin }) {
  const [error, E] = useState(""),
    [busy, B] = useState(false);
  async function submit(e) {
    e.preventDefault();
    E("");
    B(true);
    const f = Object.fromEntries(new FormData(e.currentTarget));
    try {
      if (register) await api("auth/register", "POST", f);
      const data = await api("auth/login", "POST", { email: f.email, password: f.password });
      session(data.token);
      onLogin(data.user);
      go("overview");
    } catch (e) {
      E(e.message);
    } finally {
      B(false);
    }
  }
  return (
    <div className="login">
      <section className="welcome">
        <Brand />
        <div>
          <small>ACADEMIC PORTAL</small>
          <h1>
            Your campus,
            <br />
            in one place.
          </h1>
          <p>Stay connected to your courses, grades and academic progress.</p>
        </div>
        <Campus />
      </section>
      <section className="access">
        <form onSubmit={submit} key={String(register)}>
          <div className="mobile">
            <Brand />
          </div>
          <h1>{register ? "Student registration" : "Welcome back"}</h1>
          <p>{register ? "Set up your student account." : "Sign in to your EduSphere account."}</p>
          {register ? (
            <PersonFields depts={depts} row={{}} />
          ) : (
            <>
              <label>
                Email address
                <input
                  type="email"
                  name="email"
                  placeholder="name@university.edu"
                  required
                  autoComplete="username"
                />
              </label>
              <label>
                Password
                <input
                  name="password"
                  type="password"
                  required
                  placeholder="Enter your password"
                  autoComplete="current-password"
                />
              </label>
            </>
          )}
          {error && <div role="alert">{error}</div>}
          <button disabled={busy}>
            {busy ? "Please wait…" : register ? "Create account" : "Sign in"} <ArrowRight />
          </button>
          <p>
            {register ? "Already registered? " : "New student? "}
            <a href={register ? "#login" : "#register"}>{register ? "Sign in" : "Create an account"}</a>
          </p>
          {!register && (
            <div className="demo">
              <small>DEMO ACCOUNTS</small>
              <div className="row">
                {["Admin", "Faculty", "Student"].map((role) => (
                  <button
                    key={role}
                    type="button"
                    className="secondary"
                    onClick={(e) => {
                      const f = e.currentTarget.form;
                      f.elements.email.value = role.toLowerCase() + "@edu.test";
                      f.elements.password.value = "EduSphere@2026";
                    }}
                  >
                    {role}
                  </button>
                ))}
              </div>
            </div>
          )}
        </form>
      </section>
    </div>
  );
}
const pages = {
  overview: ["Overview", LayoutDashboard],
  students: ["Students", Users],
  faculty: ["Faculty", Contact],
  departments: ["Departments", Building2],
  courses: ["Courses", BookOpen],
  marks: ["Marks", ClipboardList],
  reports: ["Reports", BarChart3],
  notifications: ["Notifications", Bell],
  profile: ["My profile", UserRound],
};
function App() {
  const [page, P] = useState(location.hash.slice(1)),
    [user, U] = useState(null),
    [data, D] = useState({ departments: [] }),
    [open, O] = useState(false),
    [dark, T] = useState(localStorage.theme === "night"),
    [msg, M] = useState(""),
    [loading, L] = useState(false),
    [failed, F] = useState(false);
  const turns = useRef(0),
    timer = useRef();
  const admin = user?.role === "ADMIN",
    student = user?.role === "STUDENT";
  const routes = Object.keys(pages).filter(
    (k) => admin || !["faculty", "departments", ...(student ? ["students"] : [])].includes(k),
  );
  const section = routes.includes(page) ? page : "overview";
  function tell(s) {
    M(s);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => M(""), 5000);
  }
  function logout() {
    session("");
    U(null);
    D({ departments: [] });
    go("login");
    O(false);
  }
  async function refresh() {
    const turn = ++turns.current;
    L(true);
    const paths = {
      departments: "auth/departments",
      ...(user
        ? {
            students: "students",
            courses: "courses",
            enrollments: "courses/enrollments",
            marks: "marks",
            notifications: "notifications",
            ...(admin ? { faculty: "faculty" } : {}),
            ...(student ? { summary: "students/" + user.id + "/summary" } : {}),
          }
        : {}),
    };
    const errors = [],
      result = {};
    await Promise.all(
      Object.entries(paths).map(async ([key, url]) => {
        try {
          result[key] = await api(url);
        } catch (e) {
          errors.push(key);
          result[key] = key === "summary" ? null : [];
        }
      }),
    );
    if (turn === turns.current) {
      D(result);
      L(false);
      F(errors.length ? errors.join(", ") : "");
    }
  }
  useEffect(() => {
    window.onhashchange = () => {
      P(location.hash.slice(1));
      O(false);
      window.scrollTo(0, 0);
    };
    window.addEventListener("expired", logout);
  }, []);
  useEffect(() => {
    refresh();
  }, [user, page]);
  useEffect(() => {
    document.documentElement.dataset.theme = dark ? "night" : "day";
    localStorage.theme = dark ? "night" : "day";
  }, [dark]);
  if (!user)
    return (
      <>
        <SignIn register={page === "register"} depts={data.departments} onLogin={U} />
        {failed && (
          <button className="toast" onClick={refresh}>
            Connection failed · Retry
          </button>
        )}
      </>
    );
  return (
    <div className="shell">
      {open && <div className="shade" onClick={() => O(false)} />}
      <aside className={open ? "open" : ""}>
        <Brand />
        <small>WORKSPACE</small>
        <nav>
          {routes.map((k) => {
            const [label, Icon] = pages[k];
            return (
              <a
                key={k}
                className={section === k ? "selected" : ""}
                href={"#" + k}
                onClick={() => O(false)}
              >
                <Icon />
                {label}
              </a>
            );
          })}
        </nav>
        <button className="plain" onClick={logout}>
          <LogOut /> Sign out
        </button>
      </aside>
      <div className="content">
        <header>
          <button className="mobile plain" aria-label="Menu" onClick={() => O(true)}>
            <Menu />
          </button>
          <b>{pages[section][0]}</b>
          <div className="row">
            <button className="plain" title="Refresh" onClick={refresh}>
              <RefreshCw />
            </button>
            <button className="plain" title="Change theme" onClick={() => T(!dark)}>
              {dark ? <Sun /> : <Moon />}
            </button>
            <a href="#notifications" aria-label="Notifications">
              <Bell />
            </a>
            <a href="#profile" className="row">
              <span className="avatar">{initials(user.name)}</span>
              <div>
                {user.name}
                <small>{user.role}</small>
              </div>
            </a>
          </div>
        </header>
        <main>
          {failed && (
            <div role="alert">
              Unavailable data · {failed}.{" "}
              <button className="plain" onClick={refresh}>
                Retry
              </button>
            </div>
          )}
          {data.students ? (
            <Workspace key={section} {...{ section, data, user, admin, student, refresh, tell }} />
          ) : (
            <p>Loading your workspace…</p>
          )}
          {loading && <div className="progress" />}
        </main>
      </div>
      {msg && (
        <button className="toast" role="status" onClick={() => M("")}>
          {msg}
          <X />
        </button>
      )}
    </div>
  );
}
createRoot(document.getElementById("root")).render(<App />);
