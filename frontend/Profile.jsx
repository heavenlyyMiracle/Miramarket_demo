import React, { useEffect, useState } from "react";
import { CalendarDays, Camera, Check, ChevronRight, Copy, Layers, LockKeyhole, LogOut, Mail, MonitorOff, Plus, Settings2, ShieldCheck } from "lucide-react";
import Landscape from "./Landscape";
import "./profile.css";

function Setting({ icon: Icon, title, detail, onClick }) {
  return <button type="button" className="setting" onClick={onClick}>
    <span className="setting-icon"><Icon /></span>
    <span>{title}{detail && <small>{detail}</small>}</span>
    <ChevronRight />
  </button>;
}

export default function Profile({ user, go, run, busy, message, sell, mine, manage, moderate, children }) {
  const [failed, fail] = useState(false);
  const [copied, feedback] = useState("");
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
    <fieldset className="personal-grid" disabled={busy}>
      <div className="identity">
        <div className="profile-art"><Landscape /></div>
        <div className="identity-body">
          <button className="portrait" aria-label="Изменить аватар" onClick={() => go("avatar")}>
            {user.avatar && !failed ? <img src={user.avatar} alt="" onError={() => fail(true)} /> : user.username[0].toUpperCase()}
            <span><Camera /></span>
          </button>
          <h2>{user.username}</h2>
          {admin && <span className="role"><ShieldCheck />Администратор</span>}
          {!Number.isNaN(joined.getTime()) && <p><CalendarDays />На сайте с {joined.toLocaleDateString("ru-RU", {day:"numeric",month:"long",year:"numeric"})}</p>}
          <button className="primary" onClick={sell}><Plus />Продать</button>
          <button className="secondary" onClick={mine}><Layers />Мои объявления</button>
        </div>
      </div>
      <div className="settings">
        {message && <div className="line notice" role="status">{message}</div>}
        <div className="settings-panel">
          <h2>Аккаунт</h2>
          <Setting icon={Mail} title="Изменить почту" detail={user.email} onClick={() => go("change-email")} />
          {user.id && <div className="setting">
            <span className="setting-icon">ID</span>
            <span>Идентификатор<small>{user.id}</small>{copied && <small role="status">{copied}</small>}</span>
            <button aria-label="Скопировать ID" onClick={copy}>{copied === "ID скопирован" ? <Check /> : <Copy />}</button>
          </div>}
        </div>
        <div className="settings-panel">
          <h2>Безопасность</h2>
          <Setting icon={LockKeyhole} title="Изменить пароль" onClick={() => go("change-password")} />
          <Setting icon={MonitorOff} title="Выйти на всех устройствах" onClick={() => go("logout-all-devices")} />
        </div>
        {admin && <div className="settings-panel">
          <h2>Управление</h2>
          <Setting icon={Settings2} title="Панель администратора" onClick={manage} />
          <Setting icon={ShieldCheck} title="Модерация объявлений" onClick={moderate} />
        </div>}
        <button className="signout" onClick={() => run("logout")}><LogOut />Выйти</button>
      </div>
    </fieldset>
    {children}
  </div>;
}
