let tokens, refreshing;
const security = "/user/security/";
async function send(path, body, access) {
  const multipart = body instanceof FormData;
  const response = await fetch("/api" + path, {
    method: path === "/avatars/avatar" ? "DELETE" : !body
      ? "GET"
      : path.startsWith(security + "change")
        ? "PATCH"
        : "POST",
    headers: {
      ...(body && !multipart && { "Content-Type": "application/json" }),
      ...(access && { Authorization: "Bearer " + access }),
    },
    body: multipart ? body : body && JSON.stringify(body),
  });
  if (!response.ok)
    throw Object.assign(new Error("HTTP " + response.status), {
      status: response.status,
    });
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
  tokens = await send("/auth/" + mode, data);
}
export function clear() {
  tokens = null;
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

async function authorized(path, data) {
  const current = tokens;
  if (!current) throw new Error("expired");
  try {
    return await send(path, data, current.accessToken);
  } catch (e) {
    if (e.status !== 401) throw e;
    try {
      if (current === tokens) {
        refreshing ??= send("/auth/refresh", {
          refreshToken: current.refreshToken,
        }).finally(() => (refreshing = null));
        const next = await refreshing;
        if (current === tokens) tokens = next;
      }
    } catch {
      clear();
      throw new Error("expired");
    }
    return send(path, data, tokens.accessToken);
  }
}
