import React, { useEffect, useState } from "react";
import { Check, ChevronLeft, ChevronRight, Package, RefreshCw, ShoppingBag, Store } from "lucide-react";
import { orders } from "./api";
import { Modal } from "./MarketUI";
import { money } from "./Checkout";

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
    <div>Продажи до комиссии<b>{money(summary.releasedGross)}</b></div>
    <div>Возвращено покупателям<b>{money(summary.refunded)}</b></div>
  </div>;
}

function OrderRow({ order, selling, select }) {
  const actionable = selling ? order.status === "IN_PROGRESS" : order.status === "DELIVERED";
  const date = new Date(order.createdAt).toLocaleString("ru-RU", { dateStyle:"medium", timeStyle:"short" });
  return <div className="order-row">
    <div>
      <div className="order-meta">№{order.id} · {date}</div>
      <h2>{order.title}</h2>
      <p>{selling ? "Покупатель @" + order.buyerUsername : "Продавец @" + order.sellerUsername}</p>
      {order.description && <details><summary>Описание</summary><p>{order.description}</p></details>}
    </div>
    <div className="order-price">
      <strong>{money(order.totalPrice)}</strong>
      <p>{order.quantity} шт. × {money(order.unitPrice)}</p>
    </div>
    <div className="order-state">
      <span data-state={order.status}>{labels[order.status] || order.status}</span>
      {actionable && <button className="primary" onClick={() => select(order)}>
        {selling ? "Я передал товар" : "Подтвердить получение"}
      </button>}
    </div>
  </div>;
}

export default function Orders({ user, openAccount, notice }) {
  const [side, switchSide] = useState("buyer");
  const [page, turn] = useState(1);
  const [result, set] = useState(null);
  const [revision, refresh] = useState(0);
  const [selected, select] = useState(null);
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
      const updated = await orders("/" + selected.id + (selling ? "/deliver" : "/confirm"), undefined, "POST");
      set(current => ({ ...current, items: current.items.map(o => o.id === updated.id ? updated : o) }));
      note("Заказ №" + updated.id + (selling ? " передан. Ожидаем подтверждения покупателя." : " завершён."));
      close();
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return openAccount("expired");
      warn(e.status === 403 ? "У вас нет доступа к этому заказу." :
        "Не удалось подтвердить действие. Закройте окно и обновите список заказов.");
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
        onClick={() => { if (value !== side || page !== 1) { set(null); switchSide(value); turn(1); note(""); } }}>
        {value === "buyer" ? <><ShoppingBag />Покупки</> : <><Store />Продажи</>}
      </button>)}
    </div>
    {message && <div className="order-notice" role="status"><Check />{message}</div>}
    {selling && <SalesSummary revision={revision} />}
    {result === null ? <div className="empty" role="status">Загружаем заказы…</div>
      : !result ? <div className="empty" role="alert">Не удалось загрузить заказы.
        <button onClick={() => refresh(n => n + 1)}>Повторить</button></div>
      : !result.items.length ? <div className="empty"><Package />{selling ? "Пока нет продаж" : "Пока нет покупок"}</div>
      : result.items.map(order => <OrderRow key={order.id} order={order} selling={selling} select={select} />)}
    {result?.maxPage > 1 && <div className="tools">
      <button aria-label="Назад" disabled={page === 1} onClick={() => turn(page - 1)}><ChevronLeft /></button>
      {page} / {result.maxPage}
      <button aria-label="Далее" disabled={page >= result.maxPage} onClick={() => turn(page + 1)}><ChevronRight /></button>
    </div>}
    {selected && <Modal title={selling ? "Товар передан?" : "Товар получен?"} busy={busy} close={close}>
      <fieldset disabled={busy}>
        <div className="order-summary"><strong>{selected.title}</strong>
          <p>№{selected.id} · {selected.quantity} шт. · {money(selected.totalPrice)}</p></div>
        <p>{selling ? "Подтвердите, что вы передали покупателю весь заказ."
          : "Проверьте товар перед подтверждением. Заказ завершится. Выплата продавцу запланирована через 7 дней."}</p>
        {error && <p role="alert">{error}</p>}
        <button className="primary" onClick={submit}>{busy ? "Сохраняем…" : selling ? "Да, передал" : "Да, получил"}</button>
        <button onClick={close}>Отмена</button>
      </fieldset>
    </Modal>}
  </div>;
}
