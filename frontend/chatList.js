export function isOrderEvent(message) {
  return ["ORDER_CREATED", "ORDER_DELIVERED", "ORDER_COMPLETED", "ORDER_AUTO_CONFIRMED", "ORDER_DISPUTED", "DISPUTE_RESOLVED"].includes(message.type);
}

// A chat belongs to the pair of users, including when they swap buyer and seller roles.
export function groupChats(items, userId) {
  const groups = new Map();
  const unique = new Map(items.map(order => [order.id, order]));
  for (const order of [...unique.values()].sort((a, b) => b.id - a.id)) {
    const selling = order.sellerId === userId;
    if (!selling && order.buyerId !== userId) continue;
    const id = selling ? order.buyerId : order.sellerId;
    const username = selling ? order.buyerUsername : order.sellerUsername;
    if (!groups.has(id)) groups.set(id, { id, username, orders:[] });
    groups.get(id).orders.push(order);
  }
  return [...groups.values()];
}

export function matchingOrder(chat, query) {
  const term = query.trim().toLowerCase();
  if (chat.username.toLowerCase().includes(term.replace(/^@/, ""))) return chat.orders[0];
  return chat.orders.find(order => order.title.toLowerCase().includes(term) || String(order.id) === term.replace(/^№/, ""));
}
