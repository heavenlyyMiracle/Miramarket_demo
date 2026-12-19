let tokens, refreshing;
const security = "/user/security/";
async function send(path, body, access) {
  const response = await fetch("/api" + path, {
    method: !body
      ? "GET"
      : path.startsWith(security + "change")
        ? "PATCH"
        : "POST",
    headers: {
      ...(body && { "Content-Type": "application/json" }),
      ...(access && { Authorization: "Bearer " + access }),
    },
    body: body && JSON.stringify(body),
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
  tokens = await send("/auth/" + mode, data);
}
export function clear() {
  tokens = null;
}
export async function account(action, data) {
  if (action === "logout")
    return send("/auth/logout", { refreshToken: tokens.refreshToken });
  const path = action === "profile" ? "/user/me" : security + action;
  const current = tokens;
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
