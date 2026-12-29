import React, { useEffect, useState } from "react";
import { Minus, Plus, Wallet } from "lucide-react";
import { account, orders } from "./api";
import { Modal } from "./MarketUI";
import { money, quote } from "./money.js";
import "./orders.css";

export default function Checkout({ item, close, expired, purchased, openOrders, reload }) {
  const [quantity, setQuantity] = useState("1");
  const [balance, setBalance] = useState(null);
  const [attempt, retry] = useState(0);
  const [phase, setPhase] = useState("loading");
  const busy = phase === "sending";
  const locked = busy || phase === "uncertain" || phase === "stale";

  useEffect(() => {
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
    if (disabled) return;
    setPhase("sending");
    try {
      const { order } = await orders("", { listingId:item.id, quantity:count, expectedUnitPrice:item.price });
      purchased(order);
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return expired();
      setPhase([400, 403, 404, 409].includes(e.status) ? "stale" : "uncertain");
    }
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
      </> : phase === "uncertain" ? <>
        <p role="alert">Нет подтверждения оплаты. Проверьте покупки перед повторным заказом.</p>
        <button type="button" className="secondary" onClick={openOrders}>Проверить покупки</button>
      </> : phase === "stale" ? <>
        <p role="alert">Заказ не оформлен. Проверьте актуальную цену, наличие и баланс.</p>
        <button type="button" className="secondary" onClick={reload}>Обновить объявление</button>
      </> : <button className="primary" disabled={disabled}>
        {busy ? "Оформляем…" : phase === "loading" ? "Проверяем баланс…" : "Оплатить с баланса"}
      </button>}
    </form>
  </Modal>;
}
