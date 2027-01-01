import React, { useEffect, useState } from "react";
import { Minus, Plus, Wallet } from "lucide-react";
import { account } from "./api";
import { checkoutFor } from "./purchase.js";
import { Modal } from "./MarketUI";
import { money, quote } from "./money.js";
import "./orders.css";

export default function Checkout({ buyerId, item, close, expired, purchased, openOrders, reload }) {
  const [checkout] = useState(() => checkoutFor(buyerId, item.id));
  const [quantity, setQuantity] = useState("1");
  const [balance, setBalance] = useState(null);
  const [attempt, retry] = useState(0);
  const [phase, setPhase] = useState(checkout.pending ? "uncertain" : "loading");
  const busy = phase === "sending" || phase === "resending";
  const locked = busy || phase === "uncertain" || phase === "stale";

  useEffect(() => {
    if (checkout.pending) return;
    let live = true;
    account("balance").then(wallet => {
      if (!live) return;
      if (!Number.isFinite(wallet?.balance)) return setPhase("offline");
      setBalance(wallet.balance);
      setPhase("ready");
    }).catch(e => {
      if (!live) return;
      if (e.message === "expired" || e.status === 401) expired();
      else setPhase("offline");
    });
    return () => { live = false; };
  }, [attempt]);

  const { count, valid, total, remaining } = quote(item.price, quantity, item.quantity, balance);
  const short = remaining != null && remaining < 0;
  const disabled = phase !== "ready" || remaining == null || short;

  async function buy(event) {
    event.preventDefault();
    if (disabled && phase !== "uncertain") return;
    setPhase(checkout.pending ? "resending" : "sending");
    try {
      const order = await checkout.submit(count, item.price);
      if (order) purchased(order);
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return expired();
      setPhase(checkout.pending ? "uncertain" : "stale");
    }
  }

  if (phase === "uncertain" || phase === "resending") {
    const { quantity, expectedUnitPrice } = checkout.pending;
    const { total } = quote(expectedUnitPrice, quantity, quantity, null);
    return <Modal title="Подтверждение оплаты" close={close} busy={busy}>
      <div className="order-retry">
        <div className="order-summary">
          <strong>{item.title}</strong>
          <p>{quantity} шт. × {money(expectedUnitPrice)} · {money(total)}</p>
        </div>
        <p role="status">{busy ? "Ждём ответ сервера…" :
          "Не удалось получить ответ. Если заказ уже оформлен, повторного списания не будет. Иначе вы заплатите " + money(total) + "."}</p>
        <button className="primary" disabled={busy} onClick={buy}>Повторить запрос</button>
        <button className="secondary" disabled={busy} onClick={openOrders}>Проверить покупки</button>
        {!busy && <button className="restart" onClick={() => { checkout.reset(); reload(); }}>Покупки проверены. Начать новый заказ</button>}
      </div>
    </Modal>;
  }

  return <Modal title="Оформление заказа" close={close} busy={busy}>
    <form className="order-form" onSubmit={buy}>
      <div className="order-summary">
        <strong>{item.title}</strong>
        <p>{item.sellerUsername} · {money(item.price)} за шт.</p>
      </div>
      <div className="line">
        <label htmlFor="order-count">Количество<small>До {item.quantity} шт.</small></label>
        <div className="order-stepper">
          <button type="button" aria-label="Уменьшить" disabled={locked || count <= 1}
            onClick={() => setQuantity(String(Math.max(1, Math.ceil(count) - 1)))}><Minus /></button>
          <input id="order-count" required type="number" inputMode="numeric" min="1" max={item.quantity}
            disabled={locked} value={quantity} onChange={e => setQuantity(e.target.value)} />
          <button type="button" aria-label="Увеличить" disabled={locked || count >= item.quantity}
            onClick={() => setQuantity(String(Math.max(1, Math.floor(count) + 1)))}><Plus /></button>
        </div>
      </div>
      <div className="line order-wallet"><Wallet />На балансе <b>{balance == null ? "—" : money(balance)}</b></div>
      <div className="order-amounts" aria-live="polite">
        <div className="line">К оплате <strong>{total == null ? "—" : money(total)}</strong></div>
        {remaining != null && !short && <div className="line">После покупки <b>{money(remaining)}</b></div>}
      </div>
      {!valid && <p role="alert">Введите целое число от 1 до {item.quantity}.</p>}
      {valid && total == null && <p role="alert">Сумма слишком велика для точного расчёта. Уменьшите количество.</p>}
      {short && <p role="alert">Не хватает {money(-remaining)}. Пополните баланс в профиле.</p>}
      {phase === "offline" ? <>
        <p role="alert">Не удалось проверить баланс.</p>
        <button type="button" className="secondary" onClick={() => { setPhase("loading"); retry(n => n+1); }}>Проверить снова</button>
      </> : phase === "stale" ? <>
        <p role="alert">Заказ не оформлен. Проверьте актуальную цену, наличие и баланс.</p>
        <button type="button" className="secondary" onClick={reload}>Обновить объявление</button>
      </> : <button className="primary" disabled={disabled}>
        {busy ? "Оформляем…" : phase === "loading" ? "Проверяем баланс…" : "Оплатить с баланса"}
      </button>}
    </form>
  </Modal>;
}
