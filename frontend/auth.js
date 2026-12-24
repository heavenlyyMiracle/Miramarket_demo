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
let refreshing;
function saveSession(next) {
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

export async function login(credentials) {
  saveSession(await send("/auth/login", credentials));
}

export async function register({ avatar, ...user }) {
  const form = new FormData();
  form.append("user", new Blob([JSON.stringify(user)], { type: "application/json" }));
  if (avatar?.size) form.append("avatar", avatar);
  saveSession(await send("/auth/register", form));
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
    if (tokens !== current) throw new Error("expired");
    saveSession(next);
    return next;
  } catch (error) {
    if (![400, 401, 403].includes(error.status)) throw error;
    if (tokens === current) clear();
    throw new Error("expired");
  }
}

export async function authorized(path, data, method, image, headers) {
  const current = tokens;
  if (!current) throw new Error("expired");
  try {
    return await send(path, data, current.accessToken, method, image, headers);
  } catch (e) {
    if (e.status !== 401) throw e;
    if (tokens === current) {
      refreshing ??= refreshSession(current).finally(() => (refreshing = null));
      await refreshing;
    }
    if (!tokens) throw new Error("expired");
    return send(path, data, tokens.accessToken, method, image, headers);
  }
}
