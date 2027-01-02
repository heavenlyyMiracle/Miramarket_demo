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
