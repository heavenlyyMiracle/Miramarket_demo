import React, { useEffect, useState } from "react";
import { Check, ChevronLeft, ChevronRight, MessageCircle, Package, RefreshCw, ShoppingBag, Star, Store } from "lucide-react";
import OrderChat from "./OrderChat";
import { ReviewDialog, Stars } from "./Reviews";
import { orders } from "./api";
import { Modal } from "./MarketUI";
import { money } from "./money.js";
import "./orders.css";

const labels = {
  IN_PROGRESS: "В работе", DELIVERED: "Передан", COMPLETED: "Завершён",
  DISPUTED: "Открыт спор", CANCELLED: "Отменён",
};

function SalesSummary({ revision }) {
  const [summary, set] = useState(null);
  useEffect(() => {
    let active = true;
    set(null);
    orders("/sales-summary").then(data => { if (active) set(data); })
      .catch(() => { if (active) set(false); });
    return () => { active = false; };
  }, [revision]);
  if (!summary) return summary === false && <p role="alert">Не удалось загрузить статистику продаж.</p>;
  return <div className="order-totals">
    <div>Заморожено<b>{money(summary.held)}</b></div>
    <div>Разблокировано до комиссии<b>{money(summary.releasedGross)}</b></div>
    <div>Возвращено покупателям<b>{money(summary.refunded)}</b></div>
  </div>;
}

function OrderRow({ order, selling, select, openChat, review, showReviews }) {
  const actionable = selling ? order.status === "IN_PROGRESS" : order.status === "DELIVERED";
  const date = new Date(order.createdAt).toLocaleString("ru-RU", { dateStyle:"medium", timeStyle:"short" });
  return <div className="order-row">
    <div>
      <div className="order-meta">№{order.id} · {date}</div>
      <h2>{order.title}</h2>
      {selling ? <p>Покупатель {order.buyerUsername}</p> :
        <p>Продавец <button className="review-link" onClick={showReviews}>{order.sellerUsername}</button></p>}
      <button className="order-chat-link" onClick={() => openChat(order)}>
        <MessageCircle size={17} />{selling ? "Чат с покупателем" : "Чат с продавцом"}
      </button>
      {order.description && <details><summary>Описание</summary><p>{order.description}</p></details>}
    </div>
    <div className="order-price">
      <strong>{money(order.totalPrice)}</strong>
      <p>{order.quantity} шт. × {money(order.unitPrice)}</p>
    </div>
    <div className="order-state">
      <span data-state={order.status}>{labels[order.status] || order.status}</span>
      {order.reviewRating ? <button className="order-rating" onClick={showReviews}>
        {selling ? "Оценка покупателя" : "Ваша оценка"} <Stars rating={order.reviewRating} />
      </button> : !selling && order.status === "COMPLETED" &&
        <button className="secondary" onClick={review}><Star size={17} />Оставить отзыв</button>}
      {!selling && order.status === "IN_PROGRESS" && <small>Ожидайте передачи товара</small>}
      {selling && order.status === "DELIVERED" && <small>Ожидаем подтверждения покупателя</small>}
      {actionable && <button className="primary" onClick={() => select(order)}>
        {selling ? "Я передал товар" : "Подтвердить получение"}
      </button>}
    </div>
  </div>;
}

export default function Orders({ user, openAccount, notice, navigate, side = "buyer", page = 1, chatOrderId, chatOrder }) {
  const turn = page => navigate({ mode:"orders", side, page });
  const openChat = order => navigate({mode:"orders", side, page, chatOrderId:order.id, order});
  const [result, set] = useState(null);
  const [revision, refresh] = useState(0);
  const [selected, select] = useState(null);
  const [reviewOrder, review] = useState(null);
  const [busy, wait] = useState(false);
  const [message, note] = useState(notice);
  const [error, warn] = useState("");
  const selling = side === "seller";
  useEffect(() => {
    if (!user) return;
    let live = true;
    set(null);
    orders("/mine?" + new URLSearchParams({ side, page, size:10 })).then(data => {
      if (live) set(data);
    }).catch(e => {
      if (!live) return;
      if (e.message === "expired" || e.status === 401) openAccount("expired");
      else set(false);
    });
    return () => { live = false; };
  }, [user, side, page, revision]);

  function close() {
    select(null);
    warn("");
  }

  async function submit() {
    if (busy) return;
    wait(true);
    warn("");
    try {
      const { order:updated } = await orders("/" + selected.id + (selling ? "/deliver" : "/confirm"), undefined, "POST");
      set(current => ({ ...current, items: current.items.map(o => o.id === updated.id ? updated : o) }));
      note("Заказ №" + updated.id + (selling ? " передан. Ожидаем подтверждения покупателя." : " завершён."));
      close();
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return openAccount("expired");
      warn(e.status === 403 ? "У вас нет доступа к этому заказу." :
        e.status === 409 ? "Статус заказа уже изменился." : "Сервер не подтвердил действие.");
    } finally { wait(false); }
  }

  if (!user) return <div className="wrap empty"><Package />Войдите, чтобы посмотреть заказы.
    <button onClick={() => openAccount("login")}>Войти</button></div>;

  return <div className="wrap order-page">
    <div className="line"><h1>Мои заказы</h1>
      <button className="secondary" aria-label="Обновить заказы" disabled={result === null}
        onClick={() => { note(""); refresh(n => n + 1); }}><RefreshCw /></button>
    </div>
    <div className="order-tabs">
      {["buyer","seller"].map(value => <button key={value} aria-pressed={side === value}
        onClick={() => { if (side !== value || page !== 1) navigate({mode:"orders", side:value}); }}>
        {value === "buyer" ? <><ShoppingBag />Покупки</> : <><Store />Продажи</>}
      </button>)}
    </div>
    {message && <div className="order-notice" role="status"><Check />{message}</div>}
    {selling && <SalesSummary revision={revision} />}
    {result === null ? <div className="empty" role="status">Загружаем заказы…</div>
      : !result ? <div className="empty" role="alert">Не удалось загрузить заказы.
        <button onClick={() => refresh(n => n + 1)}>Повторить</button></div>
      : !result.items.length ? <div className="empty"><Package />
        {page > 1 ? "На этой странице нет заказов" : selling ? "Пока нет продаж" : "Пока нет покупок"}
        {page > 1 ? <button onClick={() => turn(1)}>На первую страницу</button>
          : <button onClick={() => navigate(selling ? {mode:"mine"} : null)}>
            {selling ? "Мои объявления" : "Перейти в каталог"}</button>}
      </div>
      : result.items.map(order => <OrderRow key={order.id} order={order} selling={selling} select={select} openChat={openChat}
        review={() => review(order)} showReviews={() => navigate({mode:"seller", username:order.sellerUsername, reviews:true})} />)}
    {result?.maxPage > 1 && result.items.length > 0 && <div className="tools">
      <button aria-label="Назад" disabled={page === 1} onClick={() => turn(page - 1)}><ChevronLeft /></button>
      {page} / {result.maxPage}
      <button aria-label="Далее" disabled={page >= result.maxPage} onClick={() => turn(page + 1)}><ChevronRight /></button>
    </div>}
    {reviewOrder && <ReviewDialog order={reviewOrder} close={() => review(null)} expired={() => openAccount("expired")}
      reload={() => { review(null); note(""); refresh(n => n + 1); }}
      published={({rating}) => {
        set(current => ({...current, items:current.items.map(o => o.id === reviewOrder.id ? {...o, reviewRating:rating} : o)}));
        note("Отзыв по заказу №" + reviewOrder.id + " опубликован.");
        review(null);
      }} />}
    {chatOrderId && <OrderChat key={chatOrderId} orderId={chatOrderId} user={user}
      order={chatOrder || result?.items?.find(o => o.id === chatOrderId)}
      onOrderChange={() => refresh(n => n + 1)}
      close={() => turn(page)} expired={() => openAccount("expired")} />}
    {selected && <Modal title={selling ? "Товар передан?" : "Товар получен?"} busy={busy} close={close}>
      <fieldset disabled={busy}>
        <div className="order-summary"><strong>{selected.title}</strong>
          <p>№{selected.id} · {selected.quantity} шт. · {money(selected.totalPrice)}</p></div>
        <p>{selling ? "Подтвердите, что вы передали покупателю весь заказ."
          : "Проверьте товар перед подтверждением. Заказ завершится. Выплата продавцу запланирована через 7 дней."}</p>
        {error ? <>
          <p role="alert">{error}</p>
          <button className="secondary" onClick={() => { close(); note(""); refresh(n => n + 1); }}>Обновить список</button>
        </> : <button className="primary" onClick={submit}>{busy ? "Сохраняем…" : selling ? "Да, передал" : "Да, получил"}</button>}
        <button onClick={close}>Отмена</button>
      </fieldset>
    </Modal>}
  </div>;
}
