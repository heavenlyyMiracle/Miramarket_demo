import React, { useState } from "react";
import { createRoot } from "react-dom/client";
import {
  Gamepad2,
  Settings2,
  Camera,
  Trash2,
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
import Catalog from "./Catalog";
import Landscape from "./Landscape";
import { account, login, clear } from "./api";
const titles = {
  login: "С возвращением",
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
function AvatarEditor({ user, run }) {
  const [preview, setPreview] = useState(null);
  const [error, warn] = useState("");
  const [confirm, ask] = useState(false);
  const input = React.useRef(null);
  const current = React.useRef(0);
  React.useEffect(
    () => () => {
      if (preview) URL.revokeObjectURL(preview);
    },
    [preview],
  );
  function reset() {
    current.current++;
    input.current.value = "";
    delete input.current.dataset.checking;
    warn("");
    setPreview(null);
    ask(false);
  }
  async function select(e) {
    const file = e.target.files[0];
    if (!file) return;
    const version = ++current.current;
    input.current.dataset.checking = "true";
    ask(false);
    setPreview(null);
    warn("");
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.src = url;
    try {
      if (!["image/jpeg", "image/png"].includes(file.type))
        throw Error("Выберите PNG или JPEG.");
      if (file.size > 5 * 1024 * 1024) throw Error("Файл больше 5 МБ.");
      await img.decode();
      if (Math.max(img.width, img.height) > 4096)
        throw Error("Максимум 4096 пикселей по каждой стороне.");
      if (version === current.current && input.current) {
        delete input.current.dataset.checking;
        setPreview(url);
      } else URL.revokeObjectURL(url);
    } catch (err) {
      URL.revokeObjectURL(url);
      if (version === current.current && input.current) {
        reset();
        warn(
          err instanceof DOMException
            ? "Не удалось открыть фото."
            : err.message,
        );
      }
    }
  }
  async function save() {
    const form = new FormData();
    form.append("file", input.current.files[0]);
    if (await run("upload", form)) reset();
  }
  return (
    <div className="editor">
      <div className="person">
        <img
          src={preview || user?.avatar || "/images/default-avatar.png"}
          alt="Аватар"
          onError={(e) => {
            if (!e.target.src.endsWith("/images/default-avatar.png"))
              e.target.src = "/images/default-avatar.png";
          }}
        />
        <div>
          {user && (
            <>
              <strong>{user.username}</strong>
              <p>{user.email}</p>
            </>
          )}
          <input
            hidden
            ref={input}
            name="avatar"
            type="file"
            accept="image/png,image/jpeg"
            onChange={select}
          />
          <div className="actions">
            <button type="button" onClick={() => input.current.click()}>
              <Camera />
              {user || preview ? "Выбрать фото" : "Добавить фото"}
            </button>
            {preview && (
              <button type="button" onClick={reset}>
                Отменить
              </button>
            )}
            {!preview &&
              !confirm &&
              user?.avatar?.startsWith("/api/avatars/") && (
                <button
                  className="danger"
                  type="button"
                  onClick={() => ask(true)}
                >
                  <Trash2 />
                  Удалить
                </button>
              )}
          </div>
          {!user && <small>Необязательно · PNG или JPEG до 5 МБ</small>}
        </div>
      </div>
      {user && preview && (
        <button type="button" className="primary" onClick={save}>
          Сохранить фото
        </button>
      )}
      {confirm && (
        <div className="actions">
          Удалить фото?
          <button
            type="button"
            className="danger"
            onClick={async () => {
              if (await run("remove")) reset();
            }}
          >
            Да, удалить
          </button>
          <button type="button" onClick={reset}>
            Отмена
          </button>
        </div>
      )}
      {error && <p role="alert">{error}</p>}
    </div>
  );
}

function App() {
  const [screen, browse] = useState("catalog");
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
      go(
        "profile",
        {
          "change-email": "Почта обновлена.",
          upload: "Фото обновлено.",
          remove: "Фото удалено.",
        }[action],
      );
      return true;
    } catch (e) {
      if (e.message === "expired")
        reset("Не удалось обновить сессию. Войдите заново.");
      else if (action === "logout")
        reset("Локальный выход выполнен. Сервер не подтвердил отзыв сессии.");
      else
        note(
          {
            400:
              action === "upload"
                ? "Выберите изображение до 4096 × 4096 пикселей."
                : "Проверьте введённые данные.",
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
  if (screen !== "account") return (
    <Catalog startInAdmin={screen === "admin"} user={user} openAccount={(mode, message) => {
      if (mode === "expired") reset("Сессия истекла. Войдите заново.");
      else go(user ? "profile" : mode, message);
      browse("account");
    }} />
  );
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
            Твой игровой
            <br />
            профиль.
          </h2>
        </section>
      </aside>
      <article>
        <form
          key={page}
          onSubmit={(e) => {
            e.preventDefault();
            if (e.currentTarget.querySelector("[data-checking]")) return;
            if (!busy && page !== "profile")
              run(page, Object.fromEntries(new FormData(e.currentTarget)));
          }}
        >
          <fieldset disabled={busy}>
            <button type="button" className="to-catalog" onClick={() => browse("catalog")}>
              <ChevronRight /> Каталог игр
            </button>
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
                  ? "Введите логин и пароль для входа."
                  : "Укажите данные для входа в MiraMarket."}
              </p>
            )}
            {page === "profile" ? (
              <>
                <AvatarEditor user={user} run={run} />
                {user.role === "ROLE_ADMIN" && (
                  <button type="button" className="primary" onClick={() => browse("admin")}>
                    <Settings2 /> Панель администратора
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
                {page === "register" && <AvatarEditor />}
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
