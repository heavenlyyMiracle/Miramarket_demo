import { productAddress } from "./productRoute.js";

import { slug, reserved } from "./gameRoute.js";
export { gameUrl } from "./gameRoute.js";

export function sellerUrl(username) {
  const encoded = encodeURIComponent(username);
  return "/users/" + (/^\.{1,2}$/.test(encoded) ? "@" + encoded : encoded);
}

export function catalogDestination() {
  if (productAddress()) return null;
  if (location.pathname === "/me/orders") return {mode:"orders"};
  const parts = location.pathname.replace(/^\/|\/$/g, "").split("/");
  if (parts[0] === "users" && parts.length === 2) {
    try {
      return {mode:"seller", username:decodeURIComponent(parts[1].replace(/^@(?=\.{1,2}$)/, ""))};
    } catch {
      return null;
    }
  }
  if (parts[0] === "games") parts.shift();
  else if (reserved.has(parts[0])) return null;
  if (!parts.length || parts.length > 2 || !parts.every(value => slug.test(value))) return null;
  return { gameSlug: parts[0], categorySlug: parts[1] };
}

export function follow(event, navigate, game, categorySlug) {
  if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || event.button !== 0) return;
  event.preventDefault();
  navigate({game, gameSlug: game.slug, categorySlug});
}
