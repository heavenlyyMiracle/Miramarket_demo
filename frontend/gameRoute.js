export const slug = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
export const reserved = new Set(["oauth2", "complete-registration", "link-account", "api", "me", "users", "products", "games", "assets", "images"]);

export function gameUrl(game, categorySlug) {
  const prefix = reserved.has(game.slug) ? "/games/" : "/";
  return prefix + game.slug + "/" + (categorySlug ? categorySlug + "/" : "");
}
