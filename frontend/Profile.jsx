import Deposit from "./Deposit.jsx";
import React, { useEffect, useState } from "react";
import { account } from "./api";
import { money } from "./money.js";
import { RefreshCw, Wallet, CalendarDays, Camera, Check, ChevronRight, Copy, ReceiptText, Layers, LogOut, Mail, MessagesSquare, MonitorOff, Plus, ShieldCheck } from "lucide-react";
import Landscape from "./Landscape";
import { SellerRating } from "./Reviews";
import "./profile.css";

function formatSum(value) {
  return Number.isFinite(value)
    ? money(value)
    : "—";
}

function Balance() {
  const [wallet, setWallet] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!loading) return;
    let active = true;
    account("balance").then(data => {
      if (active) setWallet(Number.isFinite(data?.balance) ? data : null);
    }).catch(() => {
      if (active) setWallet(null);
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, [loading]);

  return <div className="line wallet-balance">
    <span role="status">{loading ? "Загружаем баланс…" : wallet === null
      ? "Не удалось загрузить баланс"
      : <>
        Доступно
        <strong>{formatSum(wallet.balance)}</strong>
        Заморожено · {formatSum(wallet.frozenBalance)}
      </>}</span>
    <button type="button" disabled={loading} aria-label="Обновить баланс"
      title="Обновить баланс" onClick={() => setLoading(true)}><RefreshCw /></button>
  </div>;
}

function Setting({ icon: Icon, title, detail, onClick }) {
  return <button type="button" className="setting" onClick={onClick}>
    <span className="setting-icon"><Icon /></span>
    <span>{title}{detail && <small>{detail}</small>}</span>
    <ChevronRight />
  </button>;
}

export default function Profile({ user, go, run, busy, message, sell, mine, orders, chats, reviews, openAdmin, children }) {
  const [failed, fail] = useState(false);
  const [copied, feedback] = useState("");
  const [deposit, setDeposit] = useState(false);
  const joined = new Date(user.createdAt);
  const admin = user.role === "ROLE_ADMIN";
  useEffect(() => { fail(false); }, [user.avatar]);
  useEffect(() => {
    const previous = document.title;
    document.title = "Мой профиль · MiraMarket";
    return () => { document.title = previous; };
  }, []);
  async function copy() {
    try {
      await navigator.clipboard.writeText(user.id);
      feedback("ID скопирован");
    } catch {
      feedback("Выделите ID и скопируйте его вручную");
    }
  }

  return <div className="wrap personal">
    <h1>Мой профиль</h1>
    {deposit && <Deposit close={() => setDeposit(false)} />}
    <fieldset className="personal-grid" disabled={busy}>
      <div className="identity">
        <div className="profile-art"><Landscape /></div>
        <div className="identity-body">
          <button className="portrait" aria-label="Изменить аватар" onClick={() => go("avatar")}>
            {user.avatar && !failed ? <img src={user.avatar} alt="" onError={() => fail(true)} /> : user.username[0].toUpperCase()}
            <span><Camera /></span>
          </button>
          <h2>{user.username}</h2>
          <button onClick={reviews} title="Отзывы обо мне"><SellerRating sellerId={user.id} /></button>
          {admin && <span className="role"><ShieldCheck />Администратор</span>}
          {!Number.isNaN(joined.getTime()) && <p><CalendarDays />На сайте с {joined.toLocaleDateString("ru-RU", {day:"numeric",month:"long",year:"numeric"})}</p>}
          <button className="primary" onClick={sell}><Plus />Продать</button>
          <button className="secondary" onClick={orders}><ReceiptText />Мои заказы</button>
          <button className="secondary" onClick={chats}><MessagesSquare />Чаты</button>
          <button className="secondary" onClick={mine}><Layers />Мои объявления</button>
        </div>
      </div>
      <div className="settings">
        <div className="settings-panel">
          <h2>Кошелёк</h2>
          <Balance key={user.id} />
          <Setting icon={Wallet} title="Пополнить баланс" detail="Банковской картой через Stripe" onClick={() => setDeposit(true)} />
        </div>
        {message && <div className="line notice" role="status">{message}</div>}
        <div className="settings-panel">
          <h2>Аккаунт</h2>
          <div className="setting">
            <span className="setting-icon"><Mail /></span>
            <span>Почта<small>{user.email}</small></span>
          </div>
          {user.id && <div className="setting">
            <span className="setting-icon">ID</span>
            <span>Идентификатор<small>{user.id}</small>{copied && <small role="status">{copied}</small>}</span>
            <button aria-label="Скопировать ID" onClick={copy}>{copied === "ID скопирован" ? <Check /> : <Copy />}</button>
          </div>}
        </div>
        <div className="settings-panel">
          <h2>Безопасность</h2>
          <Setting icon={MonitorOff} title="Выйти на всех устройствах" onClick={() => go("logout-all-devices")} />
        </div>
        {admin && <div className="settings-panel">
          <Setting icon={ShieldCheck} title="Меню администратора" onClick={openAdmin} />
        </div>}
        <button className="signout" onClick={() => run("logout")}><LogOut />Выйти</button>
      </div>
    </fieldset>
    {children}
  </div>;
}
