export const slug = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;
export const reserved = new Set(["oauth2", "complete-registration", "api", "payment", "me", "users", "products", "games", "assets", "images"]);

export function gameUrl(game, categorySlug) {
  // Keep category links distinct from the legacy /game-name/product-123 format.
  const ambiguous = game.slug.includes("-") && /-[1-9]\d*$/.test(categorySlug || "");
  const prefix = reserved.has(game.slug) || ambiguous ? "/games/" : "/";
  return prefix + game.slug + "/" + (categorySlug ? categorySlug + "/" : "");
}
