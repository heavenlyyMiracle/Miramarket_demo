import { send } from "./http.js";

const sessionKey = "miramarket.session";

function readSession() {
  try {
    const saved = JSON.parse(sessionStorage.getItem(sessionKey));
    if (typeof saved?.accessToken === "string" && typeof saved.refreshToken === "string")
      return saved;
  } catch {
    // Storage can be disabled by browser privacy settings.
  }
  return null;
}

let tokens = readSession();
// Token rotation keeps the same login. Signing out or in starts a new one.
let login = {};
function saveSession(next, rotation = false) {
  if (!rotation) login = {};
  tokens = next;
  try {
    if (next) sessionStorage.setItem(sessionKey, JSON.stringify(next));
    else sessionStorage.removeItem(sessionKey);
  } catch {
    // Keep the current tab usable even if storage is unavailable.
  }
}

export function hasSession() {
  return !!tokens;
}

function registrationForm({ avatar, ...user }) {
  const form = new FormData();
  form.append("user", new Blob([JSON.stringify(user)], { type: "application/json" }));
  if (avatar?.size) form.append("avatar", avatar);
  return form;
}

export function sendEmailCode(email) {
  return send("/auth/email/send", { email });
}

export async function verifyEmailCode(email, code) {
  const result = await send("/auth/email/verify", { email, code });
  if (result?.status === "REGISTRATION_REQUIRED") return result.status;
  if (result?.status !== "LOGIN" || !result.tokens?.accessToken || !result.tokens?.refreshToken)
    throw new Error("Invalid email verification response");
  saveSession(result.tokens);
  return result.status;
}

async function exchangeCookie(path, body) {
  const next = await send("/auth/oauth2/" + path, body, null, "POST", false, {
    "X-OAuth-Request": "true",
  });
  saveSession(next);
}

export function googleLogin() {
  return exchangeCookie("login");
}

export function completeRegistration(data) {
  return exchangeCookie("complete-registration", registrationForm(data));
}

export function logout() {
  if (!tokens) throw new Error("expired");
  return send("/auth/logout", { refreshToken: tokens.refreshToken });
}

export function clear() {
  saveSession(null);
}

async function refreshSession(current) {
  try {
    const next = await send("/auth/refresh", { refreshToken: current.refreshToken });
    if (tokens !== current) throw new Error("session changed");
    saveSession(next, true);
    return next;
  } catch (error) {
    if (![400, 401, 403].includes(error.status)) throw error;
    if (tokens !== current) throw new Error("session changed");
    clear();
    throw new Error("expired");
  }
}

export async function authorized(path, data, method, image, headers) {
  const current = tokens;
  const started = login;
  if (!current) throw new Error("expired");
  try {
    return await send(path, data, current.accessToken, method, image, headers);
  } catch (e) {
    if (e.status !== 401) throw e;
    if (started === login && tokens === current) {
      started.refreshing ??= refreshSession(current).finally(() => { started.refreshing = null; });
      await started.refreshing;
    }
    if (!tokens) throw new Error("expired");
    if (started !== login) throw new Error("session changed");
    return send(path, data, tokens.accessToken, method, image, headers);
  }
}
