import React, { useEffect, useState } from "react";
import { ChevronLeft, ChevronRight, RefreshCw, ShieldCheck } from "lucide-react";
import { admin } from "./api";
import { Modal } from "./MarketUI";
import OrderChat from "./OrderChat";
import { money } from "./money.js";

export function useDisputes(enabled, opened) {
  const [page, turn] = useState(1);
  const [data, setData] = useState(null);
  const [error, setError] = useState(false);
  const [revision, refresh] = useState(0);
  useEffect(() => {
    if (!enabled) return;
    let live = true;
    let timer;
    async function read() {
      try {
        const result = await admin("orders?status=DISPUTED&size=10&page=" + page);
        if (!live) return;
        if (page > 1 && page > result.maxPage) turn(Math.max(1, result.maxPage));
        setData(result);
        setError(false);
      } catch {
        if (live) setError(true);
      }
      if (live) timer = setTimeout(read, 15000);
    }
    read();
    return () => { live = false; clearTimeout(timer); };
  }, [enabled, opened, page, revision]);
  return { data, page, turn, error, reload:() => refresh(n => n + 1) };
}

export default function Disputes({ user, queue, close, expired }) {
  const { data, page, turn, error, reload } = queue;
  const [order, select] = useState(null);
  const [decision, choose] = useState("");
  const [busy, wait] = useState(false);
  const [failure, warn] = useState("");
  const [notice, note] = useState("");

  const settled = order?.fundsStatus === "RELEASED" || order?.fundsStatus === "REFUNDED";

  function back() {
    select(null);
    choose("");
    warn("");
    reload();
  }

  async function resolve(event) {
    event.preventDefault();
    const resolution = new FormData(event.currentTarget).get("resolution").trim();
    if (busy || !decision || !resolution) return warn("Выберите решение и укажите причину.");
    wait(true);
    warn("");
    try {
      await admin("orders/" + order.id + "/resolve", { decision, resolution });
      note("Спор по заказу №" + order.id + " закрыт.");
      back();
    } catch (e) {
      if (e.status === 401 || e.message === "expired") return expired();
      warn(e.status === 409 ? "Статус спора или выплаты изменился. Обновите список." : "Не удалось сохранить решение. Проверьте статус спора.");
    } finally { wait(false); }
  }

  if (!order) return <Modal title="Споры по заказам" close={close}>
    <div className="disputes">
      <div className="line"><span>Открытые споры</span>
        <button aria-label="Обновить споры" onClick={reload}><RefreshCw size={18} /></button></div>
      {notice && <p role="status">{notice}</p>}
      {error ? <p role="alert">Не удалось обновить споры.</p>
        : data?.page !== page ? <p role="status">Загружаем…</p>
        : !data.items.length && <p>Открытых споров нет.</p>}
      {data?.page === page && data.items.map(item => <button key={item.id} className="order-summary"
        onClick={() => {
          select(item);
          choose(item.fundsStatus === "RELEASED" ? "COMPLETE" : item.fundsStatus === "REFUNDED" ? "CANCEL" : "");
          note("");
        }}>
        <strong>№{item.id} · {item.title}</strong>
        <span>{item.buyerUsername} → {item.sellerUsername} · {money(item.totalPrice)}</span>
        <span>{item.disputeReason}</span>
      </button>)}
      {data?.maxPage > 1 && <div className="tools">
        <button aria-label="Назад" disabled={page <= 1} onClick={() => turn(page - 1)}><ChevronLeft /></button>
        {page} / {data.maxPage}
        <button aria-label="Далее" disabled={page >= data.maxPage} onClick={() => turn(page + 1)}><ChevronRight /></button>
      </div>}
    </div>
  </Modal>;

  return <Modal title={"Спор по заказу №" + order.id} close={close} busy={busy}>
    <div className="disputes">
      <button className="to-catalog" disabled={busy} onClick={back}><ChevronRight size={16} />Все споры</button>
      <div className="order-summary">
        <strong>{order.title} × {order.quantity} · {money(order.totalPrice)}</strong>
        <p>Покупатель {order.buyerUsername} · Продавец {order.sellerUsername}</p>
        <p>{order.disputeReason}</p>
      </div>
      <OrderChat reviewing orderId={order.id} user={user} expired={expired} />
      <details><summary><ShieldCheck size={18} />Принять решение</summary>
        <form onSubmit={resolve}>
          <fieldset disabled={busy}>
            {settled ? <p>{order.fundsStatus === "RELEASED"
              ? "Продавец уже получил выплату. Заказ останется завершённым."
              : "Покупатель уже получил возврат. Заказ останется отменённым."} Закрытие спора не изменит баланс.</p>
              : <label>Решение
              <select required value={decision} onChange={e => choose(e.target.value)}>
                <option value="">Выберите решение</option>
                <option value="CANCEL">Вернуть деньги покупателю</option>
                <option value="COMPLETE">Завершить заказ в пользу продавца</option>
              </select>
            </label>}
            <label>Причина решения
              <textarea required name="resolution" maxLength={2000} rows={2} placeholder="Оба участника увидят объяснение в чате" />
            </label>
            {failure && <p role="alert">{failure}</p>}
            <button className="primary" disabled={!decision}>{busy ? "Сохраняем…" : settled ? "Закрыть спор" : decision === "CANCEL"
              ? "Вернуть " + money(order.totalPrice) + " и закрыть спор" : decision !== "COMPLETE" ? "Закрыть спор"
              : order.releaseAt ? "Сохранить срок выплаты и закрыть спор" : "Назначить выплату через 7 дней и закрыть спор"}</button>
          </fieldset>
        </form>
      </details>
    </div>
  </Modal>;
}
