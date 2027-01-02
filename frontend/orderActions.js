export const orderLabels = {
  IN_PROGRESS: "В работе", DELIVERED: "Передан", COMPLETED: "Завершён",
  DISPUTED: "Открыт спор", CANCELLED: "Отменён",
};

export function canDispute(order, userId) {
  return !!userId && (order.buyerId === userId || order.sellerId === userId) && order.status !== "DISPUTED";
}

export function canConfirm(order, userId) {
  return !!userId && order.buyerId === userId && order.status === "DELIVERED";
}

export function autoConfirmDeadline(order) {
  if (order.status !== "DELIVERED" || !order.autoConfirmAt) return null;
  const deadline = Date.parse(order.autoConfirmAt);
  return Number.isFinite(deadline) ? deadline : null;
}

export function countdown(remainingMs) {
  if (remainingMs <= 0) return null;
  const seconds = Math.ceil(remainingMs / 1000);
  const days = Math.floor(seconds / 86400);
  const clock = [Math.floor(seconds / 3600) % 24, Math.floor(seconds / 60) % 60, seconds % 60]
    .map(value => String(value).padStart(2, "0")).join(":");
  return days ? days + " д " + clock : clock;
}
