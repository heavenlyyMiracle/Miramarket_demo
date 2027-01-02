import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { ArrowLeft, MessagesSquare, RefreshCw, Search } from "lucide-react";
import { orders } from "./api";
import { groupChats, isOrderEvent, matchingOrder } from "./chatList";
import OrderChat from "./OrderChat";

function Initial({ name }) {
  const hue = 165 + name.codePointAt(0) * 31 % 145;
  return <span className="chat-initial" style={{"--hue":hue}} aria-hidden="true">{[...name][0].toUpperCase()}</span>;
}

function ChatRow({ chat, order, selected, open, userId, latest, preview, openAccount }) {
  const row = useRef(null);
  useEffect(() => {
    if (selected || latest !== undefined) return;
    let live = true;
    const observer = new IntersectionObserver(([entry]) => {
      if (!entry.isIntersecting || !live) return;
      observer.disconnect();
      orders("/" + order.id + "/messages?size=1").then(data => {
        if (live) preview(chat.id, data.items[0] ?? null);
      }).catch(error => {
        if (live && (error.message === "expired" || error.status === 401)) openAccount("expired");
      });
    });
    observer.observe(row.current);
    return () => { live = false; observer.disconnect(); };
  }, [selected, latest, order.id, chat.id, preview, openAccount]);

  const date = latest && new Date(latest.createdAt);
  const today = date?.toDateString() === new Date().toDateString();
  const prefix = latest?.type === "ADMIN_REPLY" ? "Администратор: "
    : latest && !isOrderEvent(latest) && latest.senderId === userId ? "Вы: " : "";
  return <button ref={row} className="chat-row" aria-current={selected} onClick={open}>
    <Initial name={chat.username} />
    <span className="chat-summary">
      <span className="line"><strong>{chat.username}</strong>
        {date && <time>{date.toLocaleString("ru-RU", today ? {hour:"2-digit",minute:"2-digit"} : {day:"numeric",month:"short"})}</time>}
      </span>
      <span>{latest ? prefix + latest.text : latest === null ? "Нет сообщений" : "Открыть чат"}</span>
    </span>
  </button>;
}

export default function Chats({ user, orderId, navigate, openAccount }) {
  const [items, setItems] = useState([]);
  const [status, setStatus] = useState("loading");
  const [revision, refresh] = useState(0);
  const [query, search] = useState("");
  const [previews, setPreviews] = useState(new Map());
  const [wide, setWide] = useState(() => matchMedia("(min-width: 761px)").matches);
  const drafts = useRef(new Map());
  const chats = useMemo(() => groupChats(items, user?.id), [items, user?.id]);
  const active = orderId ? chats.find(chat => chat.orders.some(order => order.id === orderId)) : wide ? chats[0] : null;
  const chatOpen = !!orderId || !!active;
  const results = chats.filter(chat => matchingOrder(chat, query));

  useEffect(() => {
    const media = matchMedia("(min-width: 761px)");
    const changed = () => setWide(media.matches);
    media.addEventListener("change", changed);
    return () => media.removeEventListener("change", changed);
  }, []);

  useEffect(() => {
    if (!user) return;
    let live = true;
    async function load() {
      setStatus("loading");
      const loaded = [];
      let sides = ["buyer", "seller"];
      for (let page = 1; sides.length; page++) {
        const pages = await Promise.all(sides.map(side =>
          orders("/mine?" + new URLSearchParams({ side, page, size:100 }))));
        if (!live) return;
        for (const data of pages) loaded.push(...data.items);
        sides = sides.filter((side, i) => pages[i].maxPage > page);
        if (!revision || !sides.length) setItems([...loaded]);
      }
      setStatus("ready");
    }
    load().catch(error => {
      if (!live) return;
      if (error.message === "expired" || error.status === 401) openAccount("expired");
      else setStatus("error");
    });
    return () => { live = false; };
  }, [user, revision]);

  const preview = useCallback((id, msg) => {
    setPreviews(current => {
      if (current.has(id) && (current.get(id)?.id ?? 0) >= (msg?.id ?? 0)) return current;
      return new Map(current).set(id, msg);
    });
  }, []);
  const activeId = active?.id;
  const update = useCallback(msg => preview(activeId, msg), [activeId, preview]);
  function reload() {
    setPreviews(current => activeId && current.has(activeId) ? new Map([[activeId, current.get(activeId)]]) : new Map());
    refresh(n => n + 1);
  }
  const select = id => navigate({mode:"chats", orderId:id});
  const back = () => navigate({mode:"chats"});
  if (!user) return <div className="wrap empty"><MessagesSquare />Войдите, чтобы открыть чаты.
    <button onClick={() => openAccount("login")}>Войти</button></div>;

  return <div className="wrap inbox" data-open={chatOpen}>
    <div className="chat-list">
      <div className="line">
        {wide && chatOpen && <button aria-label="В каталог" title="В каталог" onClick={() => navigate(null)}>
          <ArrowLeft />
        </button>}
        <h1>Чаты</h1>
        <button aria-label="Обновить чаты" onClick={reload} disabled={status === "loading"}><RefreshCw size={18} /></button>
      </div>
      <label className="lookup"><Search size={18} />
        <input type="search" aria-label="Поиск по чатам" placeholder="Поиск по чатам"
          value={query} onChange={e => search(e.target.value)} />
      </label>
      <div className="chat-rows">
        {status === "error" && <div className="chat-error"><p role="alert">Не удалось обновить чаты.</p>
          <button className="secondary" onClick={reload}>Повторить</button></div>}
        {results.map(chat => <ChatRow key={chat.id} chat={chat} order={chat.orders[0]} userId={user.id} openAccount={openAccount}
          selected={chat.id === activeId} open={() => select(chat.orders[0].id)} latest={previews.get(chat.id)} preview={preview} />)}
        {status === "loading" && <p role="status">Загружаем чаты…</p>}
        {status === "ready" && !results.length && (chats.length
          ? <div className="empty">Ничего не найдено<button onClick={() => search("")}>Сбросить поиск</button></div>
          : <div className="empty"><MessagesSquare />Чаты появятся после первой покупки или продажи.
            <button onClick={() => navigate(null)}>Перейти в каталог</button></div>)}
      </div>
    </div>
    <div className="chat-panel">
      <div className="chat-person">
        <button className="chat-back" aria-label="К списку чатов" onClick={back}><ArrowLeft /></button>
        {active && <><Initial name={active.username} /><h2>{active.username}</h2></>}
      </div>
      {active ? <OrderChat navigate={navigate} key={orderId || active.orders[0].id} orderId={orderId || active.orders[0].id}
          user={user} onLatest={update} drafts={drafts.current} partnerId={activeId} expired={() => openAccount("expired")} />
        : <div className="chat-empty"><MessagesSquare size={40} />
        {status === "loading" ? "Загружаем переписку…" : status === "error" ?
          <button onClick={reload}>Повторить загрузку</button> : orderId ?
          <>Чат не найден<button onClick={back}>К списку чатов</button></> : "Выберите чат для переписки"}
      </div>}
    </div>
  </div>;
}
