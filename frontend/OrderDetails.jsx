import React from "react";
import { MessageCircle, Package, ShieldCheck } from "lucide-react";
import { money } from "./money.js";

const labels = {
  IN_PROGRESS: "В работе", DELIVERED: "Передан", COMPLETED: "Завершён",
  DISPUTED: "Открыт спор", CANCELLED: "Отменён",
};

export function OrderStatus({ status }) {
  return <span className="order-badge" data-state={status}>{labels[status] || status}</span>;
}

export function orderDate(value) {
  return new Date(value).toLocaleString("ru-RU", {dateStyle:"medium", timeStyle:"short"});
}

export default function OrderDetails({ order, user, openChat, showReviews, children }) {
  const buyer = user.id === order.buyerId;
  const seller = user.id === order.sellerId;
  return <div className="order-details">
    <div className="order-info">
      <div className="line">
        <div className="order-meta"><Package />Объявление №{order.listingId}</div>
        <OrderStatus status={order.status} />
      </div>
      <h2>{order.title}</h2>
      <div className="order-people">
        <div><small>Продавец</small>
          <button className="review-link" onClick={showReviews}>{order.sellerUsername}</button>
        </div>
        <div><small>Покупатель</small><b>{order.buyerUsername}</b></div>
      </div>
      {order.disputeReason && <div className="order-text">
        <h3><ShieldCheck />Причина спора</h3><p>{order.disputeReason}</p>
        {order.resolution && <><h3>Решение администратора</h3><p>{order.resolution}</p></>}
      </div>}
    </div>
    {order.description && <div className="order-info order-text"><h3>Описание на момент покупки</h3><p>{order.description}</p></div>}
    <div className="order-receipt">
      <div className="line"><span>Количество</span><b>{order.quantity} шт.</b></div>
      <div className="line"><span>Цена за штуку</span><b>{money(order.unitPrice)}</b></div>
      <div className="line order-total"><b>Итого</b><strong>{money(order.totalPrice)}</strong></div>
      {children}
      {(buyer || seller) && <button className="secondary" onClick={() => openChat(order)}>
        <MessageCircle />{seller ? "Чат с покупателем" : "Чат с продавцом"}
      </button>}
      <div className="order-dates">
        <div className="line">Создан<time dateTime={order.createdAt}>{orderDate(order.createdAt)}</time></div>
        {order.updatedAt && order.updatedAt !== order.createdAt &&
          <div className="line">Обновлён<time dateTime={order.updatedAt}>{orderDate(order.updatedAt)}</time></div>}
      </div>
    </div>
  </div>;
}
