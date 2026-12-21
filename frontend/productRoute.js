import { useEffect, useState } from "react";
import { gameUrl, slug } from "./gameRoute.js";

export function productAddress(path = location.pathname) {
  const legacy = path.match(/^\/products\/([1-9]\d*)(?:-[^/]+)?\/?$/);
  if (legacy) return {id:legacy[1], key:path};
  const parts = path.replace(/^\/|\/$/g, "").split("/");
  if (parts[0] === "games") parts.shift();
  if (parts.length === 3 && parts.every(part => slug.test(part))) {
    const id = parts[2].match(/-([1-9]\d*)$/)?.[1];
    if (id) return {id, key:path};
  }
  // Previously published links combined the game and category in one segment.
  const match = path.match(/^\/[a-z0-9]+(?:-[a-z0-9]+)+\/[a-z0-9]+(?:-[a-z0-9]+)*-([1-9]\d*)$/);
  return match ? {id:match[1], key:path} : null;
}

export function productUrl(item) {
  if (!item.gameSlug || !item.categorySlug || !item.slug) return "/products/" + item.id;
  return gameUrl({slug: item.gameSlug}, item.categorySlug) + item.slug + "-" + item.id;
}

function currentProduct() {
  const address = productAddress();
  return address ? { ...history.state?.context, ...address } : null;
}

export function useProductRoute() {
  const [product, set] = useState(currentProduct);
  useEffect(() => {
    function sync() {
      set(currentProduct());
    }
    window.addEventListener("popstate", sync);
    return () => window.removeEventListener("popstate", sync);
  }, []);

  function open(event, item, context) {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || event.button !== 0) return;
    event.preventDefault();
    history.pushState({ context }, "", productUrl(item));
    set(currentProduct());
    window.scrollTo(0, 0);
  }
  function leave(keepHistory = false) {
    if (!product) return;
    if (!keepHistory) history.replaceState(null, "", "/");
    set(null);
  }
  function back() {
    if (history.state?.context) history.back();
    else leave();
  }
  return { product, open, back, leave };
}
