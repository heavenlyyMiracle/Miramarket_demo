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

const security = "/user/security/";
async function send(path, body, access, method, image) {
  const multipart = body instanceof FormData;
  const response = await fetch("/api" + path, {
    method: method || (path === "/avatars/avatar" ? "DELETE" : !body
      ? "GET"
      : path.startsWith(security + "change")
        ? "PATCH"
        : "POST"),
    headers: {
      ...(body && !multipart && { "Content-Type": "application/json" }),
      ...(access && { Authorization: "Bearer " + access }),
    },
    body: multipart ? body : body && JSON.stringify(body),
  });
  if (!response.ok) {
    const avatarFailed = response.status === 500 &&
      (path === "/auth/register" || path === "/avatars/upload-avatar") &&
      (await response.text()) === "Failed to save avatar";
    throw Object.assign(new Error("HTTP " + response.status), {
      status: response.status, avatarFailed,
    });
  }
  if (image) return response.blob();
  return response.status === 204
    ? null
    : JSON.parse((await response.text()) || "null");
}
export async function login(mode, data) {
  if (mode === "register") {
    const { avatar, ...user } = data;
    const form = new FormData();
    form.append("user", new Blob([JSON.stringify(user)], { type: "application/json" }));
    if (avatar?.size) form.append("avatar", avatar);
    data = form;
  }
  saveSession(await send("/auth/" + mode, data));
}
export function clear() {
  saveSession(null);
}
export async function account(action, data) {
  if (action === "logout")
    return send("/auth/logout", { refreshToken: tokens.refreshToken });
  const paths = {
    profile: "/user/me",
    upload: "/avatars/upload-avatar",
    remove: "/avatars/avatar",
  };
  const path = paths[action] ?? security + action;
  return authorized(path, data);
}

export function catalog(path) {
  return send("/games" + path);
}

export function admin(path, data) {
  return authorized("/admin/" + path, data);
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

async function authorized(path, data, method, image) {
  const current = tokens;
  if (!current) throw new Error("expired");
  try {
    return await send(path, data, current.accessToken, method, image);
  } catch (e) {
    if (e.status !== 401) throw e;
    if (tokens === current) {
      refreshing ??= refreshSession(current).finally(() => (refreshing = null));
      await refreshing;
    }
    if (!tokens) throw new Error("expired");
    return send(path, data, tokens.accessToken, method, image);
  }
}

export function listings(path, method = "GET", body) {
  return authorized("/listings" + path, body, method);
}

export function listingPhoto(url) {
  if (!/^\/api\/listings\/images\/[a-f0-9-]{36}$/i.test(url))
    throw new Error("Invalid listing image URL");
  return authorized(url.slice(4), undefined, "GET", true);
}
