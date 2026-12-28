import React, { useEffect, useState } from "react";
import { Minus, Plus, Wallet } from "lucide-react";
import { account, orders } from "./api";
import { Modal } from "./MarketUI";
import "./orders.css";

export const money = value => value.toLocaleString("ru-RU", { maximumFractionDigits: 2 }) + " сум";

export default function Checkout({ item, close, expired, purchased, openOrders }) {
  const [quantity, setQuantity] = useState("1");
  const [balance, setBalance] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, warn] = useState("");
  const [uncertain, setUncertain] = useState(false);

  useEffect(() => {
    let live = true;
    account("balance").then(wallet => {
      if (live) setBalance(wallet.balance);
    }).catch(e => {
      if (!live) return;
      if (e.message === "expired" || e.status === 401) expired();
      else warn("Не удалось проверить баланс. Откройте оформление заново.");
    });
    return () => { live = false; };
  }, []);

  const count = Number(quantity);
  const valid = Number.isInteger(count) && count > 0 && count <= item.quantity;
  const total = Math.round(item.price * 100) * count / 100;
  const short = valid && balance != null && balance < total;
  const disabled = busy || !valid || short || balance == null || uncertain;

  async function buy(event) {
    event.preventDefault();
    if (disabled) return;
    setBusy(true);
    warn("");
    try {
      const { order } = await orders("", { listingId: item.id, quantity: count, expectedUnitPrice: item.price });
      purchased(order);
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return expired();
      if (!e.status || e.status >= 500) {
        setUncertain(true);
        warn("Нет подтверждения оплаты. Проверьте покупки перед повторным заказом.");
      } else {
        warn(e.status === 409 ? "Изменилась цена, количество товара или баланс. Обновите страницу."
          : "Не удалось оформить заказ. Проверьте доступность товара.");
      }
      setBusy(false);
    }
  }

  return <Modal title="Оформление заказа" close={close} busy={busy}>
    <form className="order-form" onSubmit={buy}>
      <div className="order-summary">
        <strong>{item.title}</strong>
        <p>@{item.sellerUsername} · {money(item.price)} за шт.</p>
      </div>
      <div className="line">
        <label htmlFor="order-count">Количество<small>До {item.quantity} шт.</small></label>
        <div className="order-stepper">
          <button type="button" aria-label="Уменьшить" disabled={busy || count <= 1}
            onClick={() => setQuantity(String(count - 1))}><Minus /></button>
          <input id="order-count" required type="number" inputMode="numeric" min="1" max={item.quantity}
            disabled={busy} value={quantity} onChange={e => setQuantity(e.target.value)} />
          <button type="button" aria-label="Увеличить" disabled={busy || count >= item.quantity}
            onClick={() => setQuantity(String(count + 1))}><Plus /></button>
        </div>
      </div>
      <div className="line order-wallet"><Wallet />На балансе <b>{balance == null ? "—" : money(balance)}</b></div>
      <div className="line" aria-live="polite">К оплате <strong>{valid ? money(total) : "—"}</strong></div>
      {!valid && <p role="alert">Введите целое число от 1 до {item.quantity}.</p>}
      {short && <p role="alert">Не хватает {money(total - balance)}. Пополните баланс в профиле.</p>}
      {error && <p role="alert">{error}</p>}
      {uncertain ? <button type="button" className="secondary" onClick={openOrders}>Проверить покупки</button>
        : <button className="primary" disabled={disabled}>{busy ? "Оформляем…" : "Оплатить с баланса"}</button>}
    </form>
  </Modal>;
}
