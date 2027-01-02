import React, { useEffect, useLayoutEffect, useRef, useState } from "react";
import { CircleCheck, MessageCircle, PackageCheck, Send, ShieldCheck, ShoppingBag } from "lucide-react";
import { orders } from "./api";
import { isOrderEvent } from "./chatList";
import AutoConfirm from "./AutoConfirm";
import DisputeDialog from "./DisputeDialog";
import { canConfirm, canDispute, orderLabels } from "./orderActions.js";
import OrderLink from "./OrderLink";
import { Modal } from "./MarketUI";
import "./chat.css";

function mergeMessages(current, incoming) {
  const messages = new Map(current.map(item => [item.id, item]));
  for (const item of incoming) messages.set(item.id, item);
  return Array.from(messages.values()).sort((a, b) => a.id - b.id);
}

function errorText(error) {
  return ({
    403: "У вас нет доступа к переписке.",
    404: "Чат не найден.",
    501: "Чат пока недоступен. Попробуйте позже.",
  })[error.status];
}

function ChatMessage({ message, userId, navigate }) {
  const time = <time dateTime={message.createdAt}>{new Date(message.createdAt).toLocaleString("ru-RU",
    {day:"numeric", month:"short", hour:"2-digit", minute:"2-digit"})}</time>;
  if (isOrderEvent(message)) {
    const Icon = { ORDER_CREATED: ShoppingBag, ORDER_DELIVERED: PackageCheck, ORDER_COMPLETED: CircleCheck,
      ORDER_AUTO_CONFIRMED: CircleCheck, ORDER_DISPUTED: ShieldCheck, DISPUTE_RESOLVED: ShieldCheck }[message.type];
    return <div className="chat-event">
      <Icon size={17} aria-hidden="true" />
      <span>{message.text}</span>
      {navigate && message.orderId && <OrderLink orderId={message.orderId} navigate={navigate}>Подробнее</OrderLink>}
      {time}
    </div>;
  }
  const own = message.senderId === userId;
  const admin = message.type === "ADMIN_REPLY";
  return <div className="chat-bubble" data-own={own} data-admin={admin}>
    <div className="line">
      <strong>{admin ? "Администратор · №" + message.orderId : own ? "Вы" : message.senderUsername}</strong>
      {time}
    </div>
    <p>{message.text}</p>
  </div>;
}

export default function OrderChat({ navigate, orderId, order, user, close, expired, onLatest, drafts, partnerId, onOrderChange, reviewing = false }) {
  const path = "/" + orderId + "/messages";
  const [messages, setMessages] = useState([]);
  const [history, setHistory] = useState(null);
  const [loadingOlder, setLoadingOlder] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [olderError, setOlderError] = useState("");
  const [revision, retry] = useState(0);
  const [draft, setDraft] = useState(() => drafts?.get(partnerId) || "");
  const [sending, setSending] = useState(false);
  const [sendError, setSendError] = useState("");
  const [activeOrders, setActiveOrders] = useState([]);
  const [selectedId, select] = useState(orderId);
  const [confirmId, confirm] = useState(null);
  const [disputeOrder, dispute] = useState(null);
  const [acting, setActing] = useState(false);
  const [actionError, setActionError] = useState("");
  const [ordersError, setOrdersError] = useState(false);
  const active = activeOrders.find(item => item.id === selectedId) || activeOrders[0];
  const hasHistory = !!history;
  const eventId = messages.findLast(isOrderEvent)?.id;
  const log = useRef(null);
  const follow = useRef(true);
  const cursor = useRef(null);
  const input = useRef(null);
  const partner = order && (order.sellerId === user.id ? order.buyerUsername : order.sellerUsername);
  const latest = messages.at(-1);
  useEffect(() => {
    if (latest) onLatest?.(latest);
  }, [latest, onLatest]);

  useEffect(() => {
    if (reviewing || !hasHistory) return;
    let live = true;
    orders("/" + orderId + "/chat-orders").then(data => {
      if (!live) return;
      setActiveOrders(data);
      setOrdersError(false);
    }).catch(error => {
      if (!live) return;
      if (error.message === "expired" || error.status === 401) return expired();
      setOrdersError(true);
    });
    return () => { live = false; };
  }, [orderId, reviewing, hasHistory, eventId, revision]);

  function orderUpdated(updated) {
    follow.current = true;
    select(updated.id);
    setActiveOrders(list => list.map(item => item.id === updated.id ? updated : item));
    confirm(null);
    dispute(null);
    setActionError("");
    onOrderChange?.();
    retry(n => n + 1);
  }

  async function confirmReceipt() {
    if (acting || !active || !canConfirm(active, user.id)) return;
    setActing(true);
    setActionError("");
    try {
      const {order:updated} = await orders("/" + active.id + "/confirm", undefined, "POST");
      orderUpdated(updated);
    } catch (error) {
      if (error.message === "expired" || error.status === 401) return expired();
      setActionError(error.status === 409 ? "Статус заказа уже изменился." :
        errorText(error) || "Не удалось подтвердить действие. Проверьте статус заказа.");
      confirm(null);
      retry(n => n + 1);
    } finally {
      setActing(false);
    }
  }

  useEffect(() => {
    let live = true;
    let timer;
    async function read() {
      const after = cursor.current;
      try {
        const data = await orders(path + (after == null ? "" : "?afterId=" + after));
        if (!live) return;
        if (after == null) setHistory({ page:data.page, maxPage:data.maxPage });
        else if (data.items.some(isOrderEvent)) onOrderChange?.();
        if (data.items.length) setMessages(current => mergeMessages(current, data.items));
        // Only reads advance the cursor. A POST may arrive before another participant's earlier message.
        cursor.current = Math.max(after ?? 0, ...data.items.map(item => item.id));
        const more = after != null && data.maxPage > 1 && cursor.current > after;
        timer = setTimeout(read, more ? 0 : 4000);
      } catch (error) {
        if (!live) return;
        if (error.message === "expired" || error.status === 401) return expired();
        setLoadError(errorText(error) || "Не удалось загрузить сообщения.");
      }
    }
    read();
    return () => { live = false; clearTimeout(timer); };
  }, [path, revision]);

  useLayoutEffect(() => {
    if (follow.current && log.current) log.current.scrollTop = log.current.scrollHeight;
  }, [messages, history, active, confirmId, draft]);

  async function older() {
    setLoadingOlder(true);
    setOlderError("");
    try {
      const data = await orders(path + "?page=" + (history.page + 1));
      follow.current = false;
      setMessages(current => mergeMessages(current, data.items));
      setHistory({ page:data.page, maxPage:data.maxPage });
    } catch (error) {
      if (error.message === "expired" || error.status === 401) return expired();
      setOlderError(errorText(error) || "Не удалось загрузить историю.");
    } finally { setLoadingOlder(false); }
  }

  async function send(event) {
    event.preventDefault();
    const text = draft.trim();
    if (!text || sending || !history || loadError) return;
    setSending(true);
    setSendError("");
    try {
      const message = await orders("/" + (active?.id ?? orderId) + "/messages", { text });
      follow.current = true;
      setMessages(current => mergeMessages(current, [message]));
      drafts?.delete(partnerId);
      onLatest?.(message);
      setDraft("");
      input.current?.focus();
    } catch (error) {
      if (error.message === "expired" || error.status === 401) return expired();
      setSendError(error.status === 400 ? "Проверьте текст сообщения. Максимум 4000 символов."
        : errorText(error) || "Отправка не подтверждена. Проверьте чат перед повторной отправкой.");
    } finally { setSending(false); }
  }

  const body = <div className="order-chat">
      <div className="chat-scroll" hidden={!!loadError && !messages.length} ref={log} onScroll={({currentTarget:box}) => {
        follow.current = box.scrollHeight - box.scrollTop - box.clientHeight < 40;
      }}>
        {history?.page < history?.maxPage && <button className="chat-older" disabled={loadingOlder} onClick={older}>
          {loadingOlder ? "Загружаем…" : "Показать предыдущие сообщения"}
        </button>}
        {olderError && <p role="alert">{olderError}</p>}
        {!loadError && !history && <p role="status">Загружаем переписку…</p>}
        {!loadError && history && !messages.length && <div className="chat-empty">
          <MessageCircle size={36} />Сообщений пока нет. Напишите первым!
        </div>}
        <div role="log" aria-label="Сообщения">
          {messages.map(msg => <ChatMessage navigate={navigate} key={msg.id} message={msg} userId={user.id} />)}
        </div>
      </div>
      {loadError && <div className="chat-error"><p role="alert">{loadError}</p>
        <button className="secondary" onClick={() => { setLoadError(""); retry(n => n + 1); }}>Повторить</button>
      </div>}
      {ordersError && <button className="secondary" onClick={() => retry(n => n + 1)}>Повторить загрузку заказов</button>}
      {active && !ordersError && <div className="chat-action">
        {activeOrders.length > 1 ? <select aria-label="Заказ в чате" value={active.id} disabled={acting || sending}
          onChange={e => { select(Number(e.target.value)); confirm(null); setActionError(""); }}>
          {activeOrders.map(item => <option key={item.id} value={item.id}>
            №{item.id} · {item.title}{item.quantity > 1 && " × " + item.quantity} · {orderLabels[item.status]}
          </option>)}
        </select> : <strong>Заказ №{active.id} · {active.title}{active.quantity > 1 && " × " + active.quantity} · {orderLabels[active.status]}</strong>}
        <AutoConfirm order={active} />
        {active.status === "DISPUTED" ? <small role="status">Спор открыт. Администратор видит сообщения по этому заказу.</small>
          : confirmId === active.id && canConfirm(active, user.id) ? <>
            <small>Проверьте товар. После подтверждения заказ завершится.</small>
            <div className="chat-buttons"><button className="primary" disabled={acting} onClick={confirmReceipt}>Подтвердить получение</button>
              <button className="secondary" disabled={acting} onClick={() => confirm(null)}>Отмена</button></div>
          </> : <div className="chat-buttons">
            {canConfirm(active, user.id) && <button className="primary" disabled={acting}
              onClick={() => confirm(active.id)}>Я получил товар</button>}
            {canDispute(active, user.id) && <button className="secondary" disabled={acting || sending}
              onClick={() => dispute(active)}>Открыть спор</button>}
          </div>}
      </div>}
      {actionError && <p role="alert">{actionError}</p>}
      {sendError && <p role="alert">{sendError}</p>}
      {history && <form onSubmit={send}>
        <textarea ref={input} rows={1} maxLength={4000} placeholder="Написать сообщение…" aria-label="Сообщение"
          title="Shift + Enter для новой строки"
          value={draft} readOnly={sending} onChange={e => {
            setDraft(e.target.value);
            drafts?.set(partnerId, e.target.value);
          }}
          onKeyDown={e => {
            if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing) {
              e.preventDefault();
              e.currentTarget.form.requestSubmit();
            }
          }} />
        <button className="primary" aria-label="Отправить" disabled={!draft.trim() || sending || !!loadError}>
          <Send size={21} />
        </button>
      </form>}
      {history && <div className="line order-meta" data-near-limit={draft.length >= 3500}>
        <span>Shift + Enter для новой строки</span>{draft.length} / 4000
      </div>}
    </div>;
  return <>
    {close ? <Modal title={partner ? "Чат с " + partner : "Чат"} close={close} busy={sending || acting}>
      {body}
    </Modal> : body}
    {disputeOrder && <DisputeDialog order={disputeOrder} close={() => dispute(null)} expired={expired}
      opened={orderUpdated} reload={() => { dispute(null); retry(n => n + 1); onOrderChange?.(); }} />}
  </>;
}
