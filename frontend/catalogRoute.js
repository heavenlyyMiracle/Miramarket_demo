import { productAddress } from "./productRoute.js";

import { slug, reserved, gameUrl } from "./gameRoute.js";
export { gameUrl };

export function sellerUrl(username) {
  const encoded = encodeURIComponent(username);
  return "/users/" + (/^\.{1,2}$/.test(encoded) ? "@" + encoded : encoded);
}

const sections = { mine: "/me/listings", admin: "/me/moderation", orders: "/me/orders", chats: "/me/chats" };

function orderNumber(value) {
  return /^[1-9]\d*$/.test(value) && Number.isSafeInteger(Number(value)) ? Number(value) : null;
}

export function catalogPath(next) {
  if (next?.mode === "seller") return sellerUrl(next.username) + (next.reviews ? "?tab=reviews" : "");
  if (next?.mode === "chats") return sections.chats + (next.orderId ? "?order=" + next.orderId : "");
  if (next?.mode === "orders") {
    const params = new URLSearchParams();
    if (next.side === "seller") params.set("side", "seller");
    if (next.page > 1) params.set("page", next.page);
    if (next.chatOrderId) params.set("chat", next.chatOrderId);
    const path = sections.orders + (next.orderId ? "/" + next.orderId : "");
    return path + (params.size ? "?" + params : "");
  }
  return sections[next?.mode] || (next?.game ? gameUrl(next.game, next.categorySlug) : "/");
}

export function catalogDestination(path = location.pathname, search = location.search) {
  if (productAddress(path)) return null;
  const detailId = orderNumber(path.match(/^\/me\/orders\/(\d+)\/?$/)?.[1]);
  const section = detailId ? "orders" : Object.keys(sections).find(key => sections[key] === path.replace(/\/$/, ""));
  if (section === "chats") {
    const orderId = orderNumber(new URLSearchParams(search).get("order"));
    return orderId ? { mode:section, orderId } : { mode:section };
  }
  if (section === "orders") {
    const params = new URLSearchParams(search);
    const page = Number(params.get("page"));
    const chatOrderId = orderNumber(params.get("chat"));
    return { mode:section, side:params.get("side") === "seller" ? "seller" : "buyer",
      ...(detailId && {orderId:detailId}),
      ...(chatOrderId && (!detailId || detailId === chatOrderId) && {chatOrderId}),
      page:Number.isInteger(page) && page > 0 && page <= 2147483647 ? page : 1 };
  }
  if (section) return {mode:section};
  const parts = path.replace(/^\/|\/$/g, "").split("/");
  if (parts[0] === "users" && parts.length === 2) {
    try {
      const reviews = new URLSearchParams(search).get("tab") === "reviews";
      return {mode:"seller", username:decodeURIComponent(parts[1].replace(/^@(?=\.{1,2}$)/, "")),
        ...(reviews && {reviews:true})};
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
