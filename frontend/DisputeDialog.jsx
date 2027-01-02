import React, { useState } from "react";
import { Modal } from "./MarketUI";
import { orders } from "./api";
import { money } from "./money.js";

export default function DisputeDialog({ order, close, opened, reload, expired }) {
  const [reason, edit] = useState("");
  const [busy, wait] = useState(false);
  const [error, warn] = useState("");
  const [conflict, setConflict] = useState(false);

  async function submit(event) {
    event.preventDefault();
    if (busy || conflict || !reason.trim()) return;
    wait(true);
    warn("");
    try {
      const updated = await orders("/" + order.id + "/dispute", {reason:reason.trim()});
      opened(updated);
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return expired();
      if (e.status === 409) setConflict(true);
      warn(e.status === 409 ? "Спор уже открыт или заказ изменился." :
        e.status === 403 ? "Открыть спор могут только участники заказа." :
        "Не удалось открыть спор. Проверьте подключение и повторите попытку.");
    } finally { wait(false); }
  }

  return <Modal title="Открыть спор" busy={busy} close={close}>
    <form onSubmit={submit}>
      <fieldset disabled={busy}>
        <div className="order-summary">
          <strong>{order.title}</strong>
          <p>№{order.id} · {order.quantity} шт.{order.totalPrice != null && " · " + money(order.totalPrice)}</p>
        </div>
        <p>Оба участника увидят причину спора. Администратор получит доступ к переписке по этому заказу.</p>
        <label>Причина спора
          <textarea name="reason" rows={4} required maxLength={2000} placeholder="Расскажите, что произошло"
            value={reason} onChange={event => edit(event.target.value)} />
        </label>
        {error && <p role="alert">{error}</p>}
        {conflict ? <button type="button" className="secondary" onClick={reload}>Обновить заказ</button>
          : <button className="primary" disabled={!reason.trim()}>{busy ? "Отправляем…" : "Передать спор администратору"}</button>}
        <button type="button" onClick={close}>Отмена</button>
      </fieldset>
    </form>
  </Modal>;
}
