import React, { useRef, useState } from "react";
import { authorized } from "./auth";
import { Modal } from "./MarketUI";

export default function Deposit({ close }) {
  const attempt = useRef(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function submit(event) {
    event.preventDefault();
    if (busy) return;
    const amount = event.currentTarget.elements.amount.valueAsNumber;
    setBusy(true);
    setError("");
    try {
      if (attempt.current?.amount !== amount) {
        attempt.current = { amount, key: crypto.randomUUID() };
      }
      const { paymentUrl } = await authorized("/payments/deposit",
        { amount, provider: "STRIPE" }, "POST", false,
        { "Idempotency-Key": attempt.current.key });
      const url = new URL(paymentUrl);
      if (url.origin !== "https://checkout.stripe.com") throw new Error("Invalid checkout URL");
      window.location.assign(url.href);
    } catch (e) {
      setBusy(false);
      setError(e.message === "expired" || [401, 403].includes(e.status)
        ? "Войдите в аккаунт заново."
        : e.status === 409 ? "Платёж уже обрабатывается. Попробуйте позже."
        : "Не удалось открыть Stripe. Попробуйте ещё раз.");
    }
  }

  return <Modal title="Пополнить баланс" busy={busy} close={close}>
    <form onSubmit={submit}>
      <label>Сумма в сумах
        <input name="amount" type="number" inputMode="numeric" required min="10000"
          max="999999" step="1" placeholder="От 10 000 до 999 999" disabled={busy}
          onChange={() => setError("")} />
      </label>
      <p>Вы введёте данные карты на странице Stripe. Деньги поступят после подтверждения платежа.</p>
      {error && <p role="alert">{error}</p>}
      <button className="primary" disabled={busy}>{busy ? "Открываем Stripe…" : "Перейти к оплате"}</button>
    </form>
  </Modal>;
}
