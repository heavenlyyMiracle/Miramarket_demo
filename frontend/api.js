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

export function admin(path, data, method) {
  return authorized("/admin/" + path, data, method);
}

export function listings(path, method = "GET", body) {
  return authorized("/listings" + path, body, method);
}

export function listingPhoto(url) {
  if (!/^\/api\/listings\/images\/[a-f0-9-]{36}$/i.test(url))
    throw new Error("Invalid listing image URL");
  return authorized(url.slice(4), undefined, "GET", true);
}

export function orders(path, data, method) {
  return authorized("/orders" + path, data, method);
}

export function sellerRating(id) {
  return authorized("/users/" + encodeURIComponent(id) + "/rating");
}

export function sellerReviews(id, page, {rating, withText, oldestFirst, size}) {
  const params = new URLSearchParams({page, size});
  if (rating) params.set("rating", rating);
  if (withText) params.set("withText", "true");
  if (oldestFirst) params.set("oldestFirst", "true");
  return authorized("/users/" + encodeURIComponent(id) + "/reviews?" + params);
}
