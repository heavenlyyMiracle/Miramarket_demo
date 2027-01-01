import React, { useEffect, useState } from "react";
import { Check, ChevronLeft, ChevronRight, MessageCircle, Package, RefreshCw, ShoppingBag, Star, Store } from "lucide-react";
import OrderDetails, { orderDate, OrderStatus } from "./OrderDetails";
import OrderLink from "./OrderLink";
import OrderChat from "./OrderChat";
import { ReviewDialog, Stars } from "./Reviews";
import { orders } from "./api";
import { Modal } from "./MarketUI";
import { money } from "./money.js";
import "./orders.css";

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

function OrderState({ order, user, select, review, showReviews, detail }) {
  const selling = user.id === order.sellerId;
  const buying = user.id === order.buyerId;
  const deliver = selling && order.status === "IN_PROGRESS";
  const confirm = buying && order.status === "DELIVERED";
  return <div className="order-state">
    {!detail && <OrderStatus status={order.status} />}
    {order.reviewRating ? <button className="order-rating" onClick={showReviews}>
      {buying ? "Ваша оценка" : "Оценка покупателя"} <Stars rating={order.reviewRating} />
    </button> : buying && order.status === "COMPLETED" &&
      <button className="secondary" onClick={() => review(order)}><Star size={17} />Оставить отзыв</button>}
    {buying && order.status === "IN_PROGRESS" && <small>Ожидайте передачи товара</small>}
    {selling && order.status === "DELIVERED" && <small>Ожидаем подтверждения покупателя</small>}
    {(deliver || confirm) && <button className="primary" onClick={() => select({order, action:deliver ? "deliver" : "confirm"})}>
      {deliver ? "Я передал товар" : "Подтвердить получение"}
    </button>}
    {detail && confirm && <button className="danger" onClick={() => select({order, action:"dispute"})}>Открыть спор</button>}
  </div>;
}

function OrderRow({ order, selling, openChat, showReviews, navigate, side, page, children }) {
  return <div className="order-row">
    <div>
      <div className="order-meta"><OrderLink orderId={order.id} navigate={navigate} side={side} page={page} />
        {orderDate(order.createdAt)}</div>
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
    {children}
  </div>;
}

export default function Orders({ user, openAccount, notice, navigate, side = "buyer", page = 1, orderId, chatOrderId, chatOrder }) {
  const turn = page => navigate({ mode:"orders", side, page, orderId });
  const openChat = order => navigate({mode:"orders", side, page, orderId, chatOrderId:order.id, order});
  const [result, set] = useState(null);
  const [revision, refresh] = useState(0);
  const [selected, select] = useState(null);
  const [reviewOrder, review] = useState(null);
  const [busy, wait] = useState(false);
  const [message, note] = useState(notice);
  const [error, warn] = useState("");
  const [loadError, setLoadError] = useState("");
  const selling = side === "seller";
  const delivering = selected?.action === "deliver";
  const disputing = selected?.action === "dispute";
  useEffect(() => {
    if (!user) return;
    let live = true;
    set(null);
    setLoadError("");
    const path = orderId ? "/" + orderId : "/mine?" + new URLSearchParams({ side, page, size:10 });
    orders(path).then(data => {
      if (live) set(orderId ? {items:[data]} : data);
    }).catch(e => {
      if (!live) return;
      if (e.message === "expired" || e.status === 401) openAccount("expired");
      else setLoadError(!orderId ? "Не удалось загрузить заказы." :
        e.status === 403 ? "У вас нет доступа к этому заказу." :
        e.status === 404 ? "Заказ не найден." : "Не удалось загрузить заказ.");
    });
    return () => { live = false; };
  }, [user, side, page, orderId, revision]);

  function close() {
    select(null);
    warn("");
  }

  async function submit(event) {
    event.preventDefault();
    if (busy) return;
    const reason = event.currentTarget.elements.reason?.value.trim();
    if (disputing && !reason) return warn("Опишите причину спора.");
    wait(true);
    warn("");
    try {
      const response = await orders("/" + selected.order.id + "/" + selected.action, disputing ? {reason} : undefined, "POST");
      const updated = disputing ? response : response.order;
      set(current => ({ ...current, items: current.items.map(o => o.id === updated.id ? updated : o) }));
      note(disputing ? "Спор передан администратору." : "Заказ №" + updated.id + (delivering ? " передан. Ожидаем подтверждения покупателя." : " завершён."));
      close();
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return openAccount("expired");
      warn(e.status === 403 ? "У вас нет доступа к этому заказу." :
        e.status === 409 ? "Статус заказа уже изменился." : "Сервер не подтвердил действие.");
    } finally { wait(false); }
  }

  if (!user) return <div className="wrap empty"><Package />Войдите, чтобы посмотреть заказы.
    <button onClick={() => openAccount("login")}>Войти</button></div>;

  const currentOrder = orderId && result?.items[0];
  const listSide = currentOrder?.sellerId === user.id ? "seller" : currentOrder?.buyerId === user.id ? "buyer" : side;
  return <div className="wrap order-page">
    {orderId && <button className="order-back" onClick={() => navigate({mode:"orders", side:listSide, page})}>
      <ChevronLeft />Мои заказы
    </button>}
    <div className="line"><h1>{orderId ? "Заказ №" + orderId : "Мои заказы"}</h1>
      <button className="secondary" aria-label={orderId ? "Обновить заказ" : "Обновить заказы"} disabled={!result && !loadError}
        onClick={() => { note(""); refresh(n => n + 1); }}><RefreshCw /></button>
    </div>
    {!orderId && <div className="order-tabs">
      {["buyer","seller"].map(value => <button key={value} aria-pressed={side === value}
        onClick={() => { if (side !== value || page !== 1) navigate({mode:"orders", side:value}); }}>
        {value === "buyer" ? <><ShoppingBag />Покупки</> : <><Store />Продажи</>}
      </button>)}
    </div>}
    {message && <div className="order-notice" role="status"><Check />{message}</div>}
    {!orderId && selling && <SalesSummary revision={revision} />}
    {loadError ? <div className="empty" role="alert">{loadError}
        <button onClick={() => refresh(n => n + 1)}>Повторить</button></div>
      : !result ? <div className="empty" role="status">{orderId ? "Загружаем заказ…" : "Загружаем заказы…"}</div>
      : !result.items.length ? <div className="empty"><Package />
        {page > 1 ? "На этой странице нет заказов" : selling ? "Пока нет продаж" : "Пока нет покупок"}
        {page > 1 ? <button onClick={() => turn(1)}>На первую страницу</button>
          : <button onClick={() => navigate(selling ? {mode:"mine"} : null)}>
            {selling ? "Мои объявления" : "Перейти в каталог"}</button>}
      </div>
      : result.items.map(order => {
        const showReviews = () => navigate({mode:"seller", username:order.sellerUsername, reviews:true});
        const state = <OrderState order={order} user={user} select={select} review={review} showReviews={showReviews} detail={!!orderId} />;
        return orderId ? <OrderDetails key={order.id} order={order} user={user} openChat={openChat} showReviews={showReviews}>
          {state}
        </OrderDetails> : <OrderRow key={order.id} order={order} selling={selling} openChat={openChat} showReviews={showReviews}
          navigate={navigate} side={side} page={page}>{state}</OrderRow>;
      })}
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
    {chatOrderId && <OrderChat navigate={next => navigate(next.orderId === chatOrderId ? {...next, side, page} : next)} key={chatOrderId} orderId={chatOrderId} user={user}
      order={chatOrder || result?.items?.find(o => o.id === chatOrderId)}
      onOrderChange={() => refresh(n => n + 1)}
      close={() => turn(page)} expired={() => openAccount("expired")} />}
    {selected && <Modal title={disputing ? "Открыть спор" : delivering ? "Товар передан?" : "Товар получен?"} busy={busy} close={close}>
      <form onSubmit={submit}>
        <fieldset disabled={busy}>
          <div className="order-summary"><strong>{selected.order.title}</strong>
            <p>№{selected.order.id} · {selected.order.quantity} шт. · {money(selected.order.totalPrice)}</p></div>
          {disputing ? <>
            <p>Администратор увидит причину спора и переписку по этому заказу.</p>
            <label>Причина спора
              <textarea name="reason" rows={4} required maxLength={2000} placeholder="Расскажите, что произошло"
                onChange={() => warn("")} />
            </label>
          </> : <p>{delivering ? "Подтвердите, что вы передали покупателю весь заказ."
            : "Проверьте товар перед подтверждением. Заказ завершится. Выплата продавцу запланирована через 7 дней."}</p>}
          {error ? <>
            <p role="alert">{error}</p>
            <button type="button" className="secondary" onClick={() => { close(); note(""); refresh(n => n + 1); }}>Обновить</button>
          </> : <button className="primary">{busy ? "Сохраняем…" : disputing ? "Передать спор администратору" : delivering ? "Да, передал" : "Да, получил"}</button>}
          <button type="button" onClick={close}>Отмена</button>
        </fieldset>
      </form>
    </Modal>}
  </div>;
}
