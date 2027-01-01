import { authorized } from "./auth.js";

// Keep the exact request until the server confirms or rejects the purchase.
export function checkoutFor(buyerId, listingId) {
  const storageKey = "miramarket.purchase." + buyerId + "." + listingId;
  let pending;
  try {
    const saved = JSON.parse(sessionStorage.getItem(storageKey));
    if (saved?.body?.listingId === listingId && Number.isSafeInteger(saved.body.quantity)
        && saved.body.quantity > 0 && Number.isFinite(saved.body.expectedUnitPrice)
        && saved.body.expectedUnitPrice > 0 && typeof saved.key === "string") pending = saved;
  } catch { /* Storage may be unavailable. Keep the request in memory. */ }

  function reset() {
    pending = null;
    try { sessionStorage.removeItem(storageKey); } catch { /* In-memory checkout. */ }
  }

  let sending = false;
  async function submit(quantity, expectedUnitPrice) {
    if (sending) return;
    sending = true;
    try {
      if (!pending) {
        pending = {key:crypto.randomUUID(), body:{listingId, quantity, expectedUnitPrice}};
        try { sessionStorage.setItem(storageKey, JSON.stringify(pending)); } catch { /* In-memory checkout. */ }
      }
      const data = await authorized("/orders", pending.body, "POST", false, {"Idempotency-Key":pending.key});
      if (!Number.isSafeInteger(data?.order?.id) || data.order.id < 1) throw new Error("Invalid order response");
      reset();
      return data.order;
    } catch (error) {
      if ([400, 403, 404, 409].includes(error.status)) reset();
      throw error;
    } finally {
      sending = false;
    }
  }

  return {get pending() { return pending?.body; }, submit, reset};
}
