import { send } from "./http.js";
import { authorized } from "./auth.js";

export function account(action, data) {
  const paths = {
    "logout-all-devices": "/user/security/logout-all-devices",
    profile: "/user/me",
    balance: "/wallet/balance",
    upload: "/avatars/upload-avatar",
    remove: "/avatars/avatar",
  };
  const path = paths[action];
  const method = action === "remove" ? "DELETE" : action === "logout-all-devices" ? "POST" : undefined;
  return authorized(path, data, method);
}

export function catalog(path) {
  return send("/games" + path);
}

export function admin(path, data) {
  return authorized("/admin/" + path, data);
}

export function listings(path, method = "GET", body) {
  return authorized("/listings" + path, body, method);
}

export function listingPhoto(url) {
  if (!/^\/api\/listings\/images\/[a-f0-9-]{36}$/i.test(url))
    throw new Error("Invalid listing image URL");
  return authorized(url.slice(4), undefined, "GET", true);
}
