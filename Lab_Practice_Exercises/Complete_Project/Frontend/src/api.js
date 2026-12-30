let token = "";
export function session(value) {
  token = value;
}
export async function api(path, method = "GET", body) {
  const res = await fetch("/api/" + path, {
    method,
    headers: {
      ...(body ? { "Content-Type": "application/json" } : {}),
      ...(token ? { Authorization: "Bearer " + token } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    if (res.status === 401 && token) {
      session("");
      window.dispatchEvent(new Event("expired"));
    }
    throw Error(
      res.status === 401
        ? "Check your email and password."
        : res.status === 403
          ? "You do not have access to this record."
          : res.status >= 500
            ? "Service temporarily unavailable. Please try again."
            : data?.message || data?.detail || "Please check your input.",
    );
  }
  return data;
}
export const day = (v) =>
  new Date(v).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
export const initials = (s) =>
  s
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((s) => s[0])
    .join("")
    .toUpperCase();
export const go = (s) => (location.hash = s);
export const mean = (arr) =>
  arr.length ? Math.round(arr.reduce((s, x) => s + x.score, 0) / arr.length) : null;
