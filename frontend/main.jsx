import React, { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import {
  Gamepad2,
  Camera,
  Trash2,
  ArrowRight,
  User,
} from "lucide-react";
import "@fontsource-variable/manrope";
import "./style.css";
import Catalog from "./Catalog";
import { productAddress } from "./productRoute";
import { catalogDestination } from "./catalogRoute";
import Profile from "./Profile";
import { Modal } from "./MarketUI";
import "./night.css";
import { account } from "./api";
import LoginForm from "./LoginForm";
import { googleLogin, completeRegistration, logout, clear, hasSession } from "./auth";
const authPage = {
  "/oauth2/callback": "callback",
  "/complete-registration": "complete-registration",
}[location.pathname];
if (authPage === "callback") history.replaceState(null, "", "/");

const titles = {
  "complete-registration": "Завершите регистрацию",
  login: "Вход в MiraMarket",
  avatar: "Фото профиля",
  "logout-all-devices": "Выйти на всех устройствах?",
};
function RegistrationFields() {
  return <>
    <div>
      <label htmlFor="username">Имя пользователя</label>
      <div className="input">
        <User />
        <input id="username" name="username" required minLength={3} maxLength={50}
          autoComplete="username" placeholder="Введите имя пользователя" />
      </div>
    </div>
    <AvatarEditor />
  </>;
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
    await run("upload", form);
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
              await run("remove");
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
  const [destination, navigate] = useState(catalogDestination);
  useEffect(() => {
    function syncCatalog() {
      if (productAddress()) return;
      const next = catalogDestination();
      navigate(current => {
        if (next?.gameSlug && current?.game?.slug === next.gameSlug) return {...next, game:current.game};
        if (!next && ["mine","admin"].includes(current?.mode)) return current;
        return next;
      });
    }
    window.addEventListener("popstate", syncCatalog);
    return () => window.removeEventListener("popstate", syncCatalog);
  }, []);
  const [authOpen, setAuthOpen] = useState(!!authPage && authPage !== "callback");
  const [catalogKey, resetCatalog] = useState(0);
  const [page, set] = useState(authPage || "login"),
    [user, profile] = useState(null),
    [msg, note] = useState(""),
    [busy, wait] = useState(false);
  const [session, setSession] = useState(() => authPage === "callback" ? "google" : authPage ? "ready" : hasSession() ? "checking" : "ready");
  useEffect(() => {
    if (session === "google") {
      googleLogin().then(() => setSession("checking")).catch(error => {
        reset(error.status === 403 ? "Доступ к аккаунту запрещён." : "Вход не завершён. Войдите через Google ещё раз.");
        setSession("ready");
      });
      return;
    }
    if (session !== "checking") return;
    let live = true;
    account("profile").then(data => {
      if (!live) return;
      profile(data);
      setSession("ready");
    }).catch(error => {
      if (!live) return;
      if (error.message === "expired" || [401, 403].includes(error.status)) {
        clear();
        setSession("ready");
      } else {
        setSession("unavailable");
      }
    });
    return () => { live = false; };
  }, [session]);

  function go(next, message = "") {
    set(next);
    note(message);
  }
  function reset(message) {
    clear();
    history.replaceState(null, "", "/");
    setAuthOpen(true);
    navigate(null);
    resetCatalog(key => key + 1);
    profile(null);
    go("login", message);
  }
  async function run(action, data) {
    wait(true);
    note("");
    try {
      if (action === "complete-registration") {
        await completeRegistration(data);
        history.replaceState(null, "", "/");
        setAuthOpen(false);
        go("profile");
        setSession("checking");
        return;
      }
      if (action === "logout") await logout();
      else await account(action, data);
      if (action.startsWith("logout")) return reset("Вы вышли из аккаунта.");
      profile(await account("profile"));
      go(
        "profile",
        {
          upload: "Фото обновлено.",
          remove: "Фото удалено.",
        }[action],
      );
      return true;
    } catch (e) {
      if (action === "complete-registration" && e.status === 401)
        reset("Срок регистрации истёк. Войдите снова.");
      else if (e.avatarFailed)
        note("Не удалось сохранить фото. Попробуйте ещё раз или уберите его.");
      else if (e.message === "expired")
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
            401: "Войдите снова.",
            403: "Доступ запрещён.",
            409: "Имя или почта уже заняты. Попробуйте другое имя.",
            500: "Внутренняя ошибка сервера. Повторите попытку позже.",
            502: "Сервер недоступен. Повторите попытку позже.",
          }[e.status] ||
            "Не удалось выполнить запрос. Проверьте данные и подключение к серверу.",
        );
    } finally {
      wait(false);
    }
  }
  if (session !== "ready") return (
    <div className="session-check">
      <Gamepad2 />
      {session !== "unavailable" ? <p role="status">Восстанавливаем сессию…</p> : <>
        <p role="alert">Не удалось загрузить профиль. Проверьте подключение к серверу.</p>
        <button className="secondary" onClick={() => setSession("checking")}>Повторить</button>
        <button onClick={() => { clear(); setSession("ready"); }}>Выйти из аккаунта</button>
      </>}
    </div>
  );
  const registration = page === "complete-registration";
  function settings() {
    if (!["avatar", "logout-all-devices"].includes(page)) return null;
    const close = () => go("profile");
    return <Modal title={titles[page]} busy={busy} close={close}>
      <form onSubmit={e => {
        e.preventDefault();
        if (!busy && page !== "avatar") run(page, Object.fromEntries(new FormData(e.currentTarget)));
      }}>
        <fieldset disabled={busy}>
          {page === "avatar" ? <>
            <AvatarEditor user={user} run={run} />
            <p>PNG или JPEG до 5 МБ, не более 4096 × 4096 пикселей.</p>
          </> : <>
            <p>На других устройствах доступ сохранится до истечения текущего токена.</p>
            <button className="primary">{busy ? "Подождите…" : "Выйти везде"}</button>
            <button type="button" onClick={close}>Отмена</button>
          </>}
          {msg && <p role="alert">{msg}</p>}
        </fieldset>
      </form>
    </Modal>;
  }
  return (
    <Catalog key={catalogKey} destination={destination} navigate={navigate} user={user}
      renderProfile={actions => <Profile {...actions} user={user} go={go} run={run} busy={busy}
        message={page === "profile" ? msg : ""}>{settings()}</Profile>}
      openAccount={(mode, message) => {
        if (mode === "expired") reset("Сессия истекла. Войдите заново.");
        else if (mode === "profile") go("profile");
        else {
          go(mode, message);
          setAuthOpen(true);
        }
      }}>
      {authOpen && <Modal title={titles[page]} busy={busy} close={() => {
        setAuthOpen(false);
        if (registration) history.replaceState(null, "", "/");
        if (registration && hasSession()) setSession("checking");
      }}>
        {registration ? (
          <form className="auth-form" onSubmit={event => {
            event.preventDefault();
            if (!busy && !event.currentTarget.querySelector("[data-checking]"))
              run(page, Object.fromEntries(new FormData(event.currentTarget)));
          }}>
            <fieldset disabled={busy}>
              <RegistrationFields />
              <button className="primary">
                {busy ? "Подождите…" : "Создать аккаунт"} <ArrowRight />
              </button>
              <button type="button" onClick={() => {
                history.replaceState(null, "", "/");
                go("login");
              }}>Выбрать другой способ входа</button>
              {msg && <p role="status">{msg}</p>}
            </fieldset>
          </form>
        ) : (
          <LoginForm busy={busy} wait={wait} message={msg} onVerified={status => {
            if (status === "REGISTRATION_REQUIRED") {
              history.replaceState(null, "", "/complete-registration");
              go("complete-registration");
            } else {
              setAuthOpen(false);
              go("profile");
              setSession("checking");
            }
          }} />
        )}
      </Modal>}
    </Catalog>
  );
}
createRoot(document.getElementById("root")).render(<App />);
