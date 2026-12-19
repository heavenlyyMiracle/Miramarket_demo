import React, { useState } from "react";
import { createRoot } from "react-dom/client";
import {
  Gamepad2,
  Eye,
  EyeOff,
  ArrowRight,
  LockKeyhole,
  Mail,
  User,
  LogOut,
  MonitorOff,
  ChevronRight,
} from "lucide-react";
import "@fontsource-variable/manrope";
import "./style.css";
import Landscape from "./Landscape";
import { account, login, clear } from "./api";
const titles = {
  login: "С возвращением!",
  register: "Создать аккаунт",
  profile: "Мой профиль",
  "change-email": "Смена почты",
  "change-password": "Смена пароля",
  "logout-all-devices": "Выйти на всех устройствах?",
};
const fields = {
  login: ["username", "password"],
  register: ["username", "email", "password"],
  "change-email": ["newEmail", "password"],
  "change-password": ["oldPassword", "newPassword"],
};
const labels = {
  username: "Имя пользователя",
  email: "Почта",
  newEmail: "Новая почта",
  password: "Пароль",
  oldPassword: "Текущий пароль",
  newPassword: "Новый пароль",
};
function Field({ name, mode }) {
  const [show, toggle] = useState(false);
  const mail = name.toLowerCase().includes("email"),
    pass = name.toLowerCase().includes("password"),
    Icon = pass ? LockKeyhole : mail ? Mail : User;
  return (
    <div>
      <label htmlFor={name}>{labels[name]}</label>
      <div className="input">
        <Icon />
        <input
          id={name}
          name={name}
          required
          minLength={pass ? 8 : mail ? 1 : 3}
          maxLength={pass ? 72 : mail ? 254 : 50}
          type={mail ? "email" : pass && !show ? "password" : "text"}
          autoComplete={
            pass
              ? name === "newPassword" || mode === "register"
                ? "new-password"
                : "current-password"
              : mail
                ? "email"
                : "username"
          }
          placeholder={
            mail
              ? "you@example.com"
              : pass
                ? "Минимум 8 символов"
                : "Введите логин"
          }
        />
        {pass && (
          <button
            type="button"
            aria-label={show ? "Скрыть пароль" : "Показать пароль"}
            onClick={() => toggle(!show)}
          >
            {show ? <EyeOff /> : <Eye />}
          </button>
        )}
      </div>
    </div>
  );
}
function App() {
  const [page, set] = useState("login"),
    [user, profile] = useState(null),
    [msg, note] = useState(""),
    [busy, wait] = useState(false);
  function go(next, message = "") {
    set(next);
    note(message);
  }
  function reset(message) {
    clear();
    profile(null);
    go("login", message);
  }
  async function run(action, data) {
    wait(true);
    note("");
    try {
      if (action === "login" || action === "register")
        await login(action, data);
      else {
        await account(action, data);
        if (action === "change-password")
          return reset("Пароль изменён. Войдите заново.");
        if (action.startsWith("logout")) return reset("Вы вышли из аккаунта.");
      }
      profile(await account("profile"));
      go("profile", action === "change-email" ? "Почта обновлена." : "");
    } catch (e) {
      if (e.message === "expired")
        reset("Не удалось обновить сессию. Войдите заново.");
      else if (action === "logout")
        reset("Локальный выход выполнен. Сервер не подтвердил отзыв сессии.");
      else
        note(
          {
            400: action === "upload" ? "Выберите изображение до 4096 × 4096 пикселей." : "Проверьте введённые данные.",
            413: "Файл слишком большой.",
            401: "Проверьте логин и пароль.",
            403: "Доступ запрещён.",
            409: "Эти данные уже используются.",
          }[e.status] ||
            "Не удалось выполнить запрос. Проверьте данные и подключение к серверу.",
        );
    } finally {
      wait(false);
    }
  }
  const auth = !user;
  return (
    <main>
      <aside>
        <Landscape />
        <strong>
          <Gamepad2 />
          MiraMarket
        </strong>
        <section>
          <small>ИГРОВОЙ МАРКЕТПЛЕЙС</small>
          <h2>
            Твой мир.
            <br />
            Твои правила.
          </h2>
        </section>
      </aside>
      <article>
        <form
          key={page}
          onSubmit={(e) => {
            e.preventDefault();
            if (!busy)
              run(page, Object.fromEntries(new FormData(e.currentTarget)));
          }}
        >
          <fieldset disabled={busy}>
            {auth && (
              <nav>
                {["login", "register"].map((p, i) => (
                  <button
                    type="button"
                    key={p}
                    aria-pressed={page === p}
                    onClick={() => go(p)}
                  >
                    {i ? "Регистрация" : "Вход"}
                  </button>
                ))}
              </nav>
            )}
            <h1>{titles[page]}</h1>
            {auth && (
              <p>
                {page === "login"
                  ? "Войдите в свой аккаунт MiraMarket."
                  : "Укажите данные для входа в MiraMarket."}
              </p>
            )}
            {page === "profile" ? (
              <>
                <div className="person">
                  <img src={user.avatar} alt="Аватар" width="64" height="64" />
                  <div>
                    {user.username}
                    <p>{user.email}</p>
                  </div>
                </div>
                <label>
                  Изменить аватар
                  <input type="file" accept="image/png,image/jpeg" onChange={(e) => {
                    const file = e.target.files[0];
                    if (!file) return;
                    const form = new FormData();
                    form.append("file", file);
                    e.target.value = "";
                    run("upload", form);
                  }} />
                </label>
                {user.avatar?.startsWith("/api/avatars/") && (
                  <button type="button" className="row" onClick={() => run("remove")}>
                    Удалить аватар
                  </button>
                )}
                {[
                  "change-email",
                  "change-password",
                  "logout-all-devices",
                  "logout",
                ].map((p, i) => {
                  const Icon = [Mail, LockKeyhole, MonitorOff, LogOut][i];
                  return (
                    <button
                      key={p}
                      type="button"
                      className="row"
                      onClick={() => (i === 3 ? run(p) : go(p))}
                    >
                      <Icon />
                      {
                        [
                          "Изменить почту",
                          "Изменить пароль",
                          "Выйти на всех устройствах",
                          "Выйти",
                        ][i]
                      }
                      <ChevronRight />
                    </button>
                  );
                })}
              </>
            ) : (
              <>
                {page === "logout-all-devices" && (
                  <p>
                    Все сеансы потеряют возможность продления. Выданные токены
                    доступа действуют до истечения срока.
                  </p>
                )}
                {fields[page]?.map((name) => (
                  <Field key={name} name={name} mode={page} />
                ))}
                {page === "register" && (
                  <label>
                    Аватар (необязательно)
                    <input type="file" name="avatar" accept="image/png,image/jpeg" />
                  </label>
                )}
                <button className="primary">
                  {busy
                    ? "Подождите…"
                    : auth
                      ? page === "login"
                        ? "Войти"
                        : "Создать аккаунт"
                      : page === "logout-all-devices"
                        ? "Выйти везде"
                        : "Сохранить"}
                  <ArrowRight />
                </button>
                {!auth && (
                  <button
                    className="back"
                    type="button"
                    onClick={() => go("profile")}
                  >
                    Отмена
                  </button>
                )}
              </>
            )}
            {msg && <p role="status">{msg}</p>}
          </fieldset>
        </form>
      </article>
    </main>
  );
}
createRoot(document.getElementById("root")).render(<App />);
