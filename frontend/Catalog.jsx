import React, { useEffect, useState } from "react";
import Orders from "./Orders";
import Chats from "./Chats";
import Disputes, { useDisputes } from "./Disputes";
import { MessagesSquare, Pencil, ReceiptText, CirclePlus, LayoutGrid, ShieldCheck, ChevronLeft, ChevronRight, Gamepad2, Layers, Plus, Search, Settings2, Trash2, User } from "lucide-react";
import { admin, catalog } from "./api";
import Listings, { ProductPage } from "./Listings";
import { catalogPath, follow, gameUrl, sellerUrl } from "./catalogRoute";
import { useProductRoute } from "./productRoute";
import SaleDialog from "./SaleDialog";
import Promos from "./Promos";
import { BrowseGames, HomeFeed } from "./Home";
import "./catalog.css";
import "./home.css";

import { Cover, Modal } from "./MarketUI";

function CreateForm({ game, category, submit }) {
  return <form onSubmit={e => {
    e.preventDefault();
    const { name, slug, image, sortOrder } = Object.fromEntries(new FormData(e.currentTarget));
    const fields = { name: name.trim(), slug };
    if (category) {
      submit("category/" + category.id, { name: fields.name, sortOrder: Number(sortOrder) }, "PUT");
    } else if (game) {
      submit("category/create", { ...fields, gameId: game.id, sortOrder: Number(sortOrder) });
    } else {
      const data = new FormData();
      data.append("gameRequest", new Blob([JSON.stringify(fields)], { type: "application/json" }));
      data.append("gameImage", image);
      submit("game/create", data);
    }
  }}>
    <label>Название<input name="name" defaultValue={category?.name} required minLength={2} maxLength={100} placeholder={game ? "Предметы" : "Dota 2"} /></label>
    {!category && <label>Адрес (slug)<input name="slug" required maxLength={100} pattern="[a-z0-9]+(-[a-z0-9]+)*" title="Строчные латинские буквы и цифры, разделённые дефисом" placeholder={game ? "items" : "dota-2"} /></label>}
    {game
      ? <label>Порядок сортировки<input name="sortOrder" type="number" required defaultValue={category?.sortOrder ?? 0} /></label>
      : <label>Обложка · PNG или JPEG до 4096 × 4096<input required type="file" accept="image/png,image/jpeg" name="image" /></label>}
    <button className="primary">{category ? "Сохранить" : game ? "Создать категорию" : "Создать игру"}</button>
  </form>;
}

function AdminMenu({ game, open, moderate, pending }) {
  return <Modal title="Меню администратора" close={() => open(null)}>
    <div className="admin-menu">
      <button onClick={() => open({disputes:true})}>
        <MessagesSquare /><span>Споры по заказам<small>{pending ? "Есть открытые споры" : "Обращения покупателей и продавцов"}</small></span><ChevronRight />
      </button>
      <button onClick={moderate}>
        <ShieldCheck /><span>Модерация объявлений<small>Проверить, одобрить или отклонить</small></span><ChevronRight />
      </button>
      <button onClick={() => open({})}>
        <Gamepad2 /><span>Управление играми<small>Добавить игру или найти её по ID</small></span><ChevronRight />
      </button>
      {game && <button onClick={() => open({game})}>
        <Settings2 /><span>Настроить «{game.name}»<small>Категории и видимость игры</small></span><ChevronRight />
      </button>}
    </div>
  </Modal>;
}

function GameDialog({ initial, canEdit, close, changed, expired }) {
  const [game, select] = useState(initial);
  const [view, show] = useState(initial ? "details" : "manage");
  const [categories, list] = useState(null);
  const [revision, reload] = useState(0);
  const [busy, wait] = useState(false);
  const [error, warn] = useState("");
  const [editing, edit] = useState(null);
  const [remove, confirm] = useState(null);
  function navigate(next) {
    warn("");
    confirm(null);
    show(next);
  }
  useEffect(() => {
    if (!game || game.active === false) return;
    let live = true;
    list(null);
    catalog("/" + encodeURIComponent(game.slug) + "/categories")
      .then(data => { if (live) list(data); })
      .catch(() => { if (live) list(false); });
    return () => { live = false; };
  }, [game, revision]);

  async function submit(path, data, method) {
    wait(true);
    warn("");
    try {
      const result = await admin(path, data, method);
      if (path.startsWith("game/")) {
        select(result);
        if (data) changed(result);
      } else { reload(n => n + 1); changed(); }
      navigate("details");
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return expired();
      warn({
        400: "Проверьте поля формы и формат изображения.",
        403: "Недостаточно прав.",
        404: "Игра или категория не найдена.",
        409: "Этот адрес уже используется или данные изменились.",
        413: "Слишком большой файл.",
      }[e.status] || "Запрос не выполнен. Проверьте подключение к серверу.");
    } finally { wait(false); }
  }

  const titles = { edit: "Изменить категорию", manage: "Управление играми", create: "Новая игра", add: "Новая категория", details: game?.name };
  return <Modal title={titles[view]} close={close} busy={busy}>
    <fieldset disabled={busy}>
      {view === "manage" && <>
        <button className="primary" onClick={() => navigate("create")}><Plus /> Добавить игру</button>
        <form onSubmit={e => {
          e.preventDefault();
          submit("game/" + e.currentTarget.elements.gameId.value);
        }}>
          <label>Найти игру по ID, включая скрытые<input name="gameId" type="number" required min="1" /></label>
          <button className="secondary">Открыть игру</button>
        </form>
      </>}
      {(view === "create" || view === "add" || view === "edit") && <>
        <CreateForm game={game} category={view === "edit" ? editing : null} submit={submit} />
        <button onClick={() => navigate(game ? "details" : "manage")}>Назад</button>
      </>}
      {view === "details" && <>
        <div className="game-banner"><Cover key={game.id} game={game} /></div>
        {canEdit && <div className="line">
          <b>ID {game.id} · {game.active === false ? "Скрыта" : "Активна"}</b>
          <button className="secondary" onClick={() => confirm(game)}>
            {game.active === false ? "Активировать" : "Скрыть игру"}
          </button>
        </div>}
        {remove ? <>
          <b>{remove !== game ? "Удалить категорию" : game.active === false ? "Активировать игру" : "Скрыть игру"} «{remove.name}»?</b>
          <div className="line">
            <button onClick={() => confirm(null)}>Отмена</button>
            <button className="secondary" onClick={() => submit(remove === game
              ? "game/" + game.id + (game.active === false ? "/activate" : "/deactivate")
              : "category/delete/" + remove.id, {})}>Подтвердить</button>
          </div>
        </> : game.active !== false && <>
          <div className="line"><b>Категории</b>
            {canEdit && <button onClick={() => navigate("add")}><Plus /> Добавить</button>}
          </div>
          {categories === null ? <p>Загрузка…</p> : categories === false
            ? <button onClick={() => reload(n => n + 1)}>Загрузить категории ещё раз</button>
            : categories.length ? <div>{categories.map(c =>
                <div className="category" key={c.id}><Layers />{c.name}
                  {canEdit && <button aria-label={"Изменить " + c.name} onClick={() => { edit(c); navigate("edit"); }}><Pencil /></button>}
                  {canEdit && <button aria-label={"Удалить " + c.name} onClick={() => confirm(c)}><Trash2 /></button>}
                </div>)}</div> : <p>У этой игры пока нет категорий.</p>}
        </>}
      </>}
      {busy && <p role="status">Выполняем запрос…</p>}
      {error && <p role="alert">{error}</p>}
    </fieldset>
  </Modal>;
}

export default function Catalog({ children, user, openAccount, renderProfile, destination, navigate }) {
  const route = useProductRoute();
  const [paymentReturn, setPaymentReturn] = useState(() => ({
    "/payment/success": "Ожидаем подтверждения от Stripe. После подтверждения деньги поступят на баланс.",
    "/payment/cancel": "Вы отменили оплату. Повторить пополнение можно в профиле.",
  })[location.pathname]);
  const canEdit = user?.role === "ROLE_ADMIN";
  const [modal, open] = useState(null);
  const queue = useDisputes(canEdit, !!modal?.disputes);
  const pending = !!queue.data?.maxPage;
  const openAdmin = () => open({menu:true});
  const [me, setMe] = useState(() => location.pathname === "/me");
  useEffect(() => {
    function sync() {
      setMe(location.pathname === "/me");
      open(null);
      sell(false);
      if (user) openAccount("profile");
    }
    window.addEventListener("popstate", sync);
    return () => window.removeEventListener("popstate", sync);
  }, [user, openAccount]);
  useEffect(() => {
    if (me && !user) {
      history.replaceState(null, "", "/");
      setMe(false);
      openAccount("login", "Войдите, чтобы открыть профиль.");
    }
  }, [me, user, openAccount]);
  function showProfile() {
    if (!user) return openAccount("login");
    route.leave();
    if (!me) history.pushState(null, "", "/me");
    setMe(true);
    openAccount("profile");
    window.scrollTo(0, 0);
  }
  const [selling, sell] = useState(false);
  const [page, select] = useState(1);
  const [revision, reload] = useState(0);
  const [result, setResult] = useState(null);
  const [query, search] = useState("");
  const filtering = !!query.trim();
  const [expanded, expand] = useState(false);
  const fullCatalog = filtering || expanded;
  const missingGame = destination?.gameSlug && !destination.game ? destination.gameSlug : null;
  const [lookupError, fail] = useState(null);
  useEffect(() => {
    if (!missingGame || me) return;
    let live = true;
    fail(null);
    catalog("/slug/" + missingGame).then(game => {
      if (live) navigate(current => current?.gameSlug === missingGame ? {...current, game} : current);
    }).catch(e => { if (live) fail(e.status === 404 ? "Игра не найдена" : "Не удалось загрузить игру"); });
    return () => { live = false; };
  }, [missingGame, me, revision, navigate]);
  useEffect(() => {
    if (me || destination) return;
    let live = true;
    setResult(null);
    const timer = setTimeout(() => {
      const path = filtering ? "/search?game=" + encodeURIComponent(query.trim()) + "&" : "?";
      catalog(path + "page=" + page + "&size=" + (fullCatalog ? 36 : 12))
        .then(data => { if (live) setResult(data); })
        .catch(() => { if (live) setResult(false); });
    }, filtering ? 250 : 0);
    return () => { live = false; clearTimeout(timer); };
  }, [page, revision, query, me, destination, fullCatalog]);
  const games = result?.items;
  function visit(next) {
    setMe(false);
    route.leave();
    const path = catalogPath(next);
    const current = location.pathname + location.search;
    if (destination?.chatOrderId && history.state?.ordersPath === path) return history.back();
    if (current !== path) {
      if (viewingChats && next?.mode === "chats" && destination.orderId) {
        if (!next.orderId && history.state?.fromChats) return history.back();
        history.replaceState(history.state, "", path);
      }
      else if (viewingChats && next?.mode === "chats") history.pushState({fromChats:true}, "", path);
      else if (destination?.chatOrderId) history.replaceState(null, "", path);
      else if (next?.chatOrderId && viewingOrders) history.pushState({ordersPath:current}, "", path);
      else history.pushState(null, "", path);
    }
    navigate(next);
    if (!(next?.chatOrderId && viewingOrders)) window.scrollTo(0, 0);
  }
  function refresh() { expand(false); search(""); select(1); reload(n => n + 1); }
  const home = !me && !destination;
  function startSale() {
    if (!user) return openAccount("login", "Войдите, чтобы разместить объявление.");
    sell(true);
  }
  const viewingOrders = !me && destination?.mode === "orders";
  const viewingChats = !me && destination?.mode === "chats";
  const board = me || viewingOrders || viewingChats || missingGame ? null : destination;
  return <div className="market">
    {paymentReturn && <Modal title="Пополнение баланса" close={() => {
      history.replaceState(null, "", "/");
      setPaymentReturn(null);
      navigate(null);
    }}>
      <p role="status">{paymentReturn}</p>
      <button className="primary" onClick={() => {
        history.replaceState(null, "", "/");
        setPaymentReturn(null);
        showProfile();
      }}>{user ? "Открыть кошелёк" : "Войти"}</button>
    </Modal>}
    <header className={home && !route.product ? "home-header" : ""}><div className="wrap mast">
      <button className="logo" onClick={() => { visit(null); refresh(); }}><Gamepad2 />MiraMarket</button>
      <label className="lookup"><Search />
        <input aria-label="Поиск игр" type="search" placeholder="Поиск игр и приложений"
          value={home && !route.product ? query : ""} onChange={e => {
            if (!home || route.product) visit(null);
            search(e.target.value);
            window.scrollTo(0, 0);
            select(1);
          }} />
      </label>
      <div className="dock">
        <button aria-current={home && !route.product && !selling} onClick={() => { visit(null); refresh(); }}><LayoutGrid />Игры</button>
        <button aria-current={viewingOrders} onClick={() => user ? visit({mode:"orders"}) : openAccount("login")}><ReceiptText />Заказы</button>
        <button className="sell" aria-current={selling} onClick={startSale}><CirclePlus />Продать</button>
        <button aria-current={viewingChats} onClick={() => user ? visit({mode:"chats"}) : openAccount("login")}><MessagesSquare />Чаты</button>
        {user && <button className="dock-listings" aria-label="Мои объявления" aria-current={!me && destination?.mode === "mine"} onClick={() => visit({mode:"mine"})}>
          <Layers /><span>Мои объявления</span><span>Лоты</span>
        </button>}
        <button aria-current={me} onClick={showProfile}><User />{user ? "Профиль" : "Войти"}</button>
      </div>
      {canEdit && <button className="admin-toggle" aria-label="Меню администратора" aria-haspopup="dialog"
        aria-expanded={!!modal?.menu} onClick={openAdmin}><ShieldCheck /><span>Админ</span>
        {pending && <i className="dispute-dot" title="Есть открытые споры" />}</button>}
    </div></header>
    {me && user && renderProfile({
      sell: startSale,
      orders: () => visit({mode:"orders"}),
      chats: () => visit({mode:"chats"}),
      mine: () => visit({mode:"mine"}),
      reviews: () => visit({mode:"seller", username:user.username, reviews:true}),
      openAdmin,
    })}
    {!me && route.product && <ProductPage key={route.product.key} product={route.product} user={user} navigate={visit}
      back={route.back} openAccount={openAccount} changed={(action, text) => {
        const target = action === "edit" ? {mode:"mine"}
          : route.product.source === "admin" ? {mode:"admin"} : destination;
        visit(target ? {...target, notice:text} : {mode:"mine", notice:text});
        reload(n => n + 1);
      }} />}
    <div hidden={!!route.product}>
    {home && (!route.product || route.product.trail) && <div className="wrap shelf">
      <div className="line heading">
        <h2>{filtering ? "Результаты поиска" : expanded ? "Все игры и приложения" : "Игры и приложения"}</h2>
        {fullCatalog ? <button className="home-link" onClick={refresh}>На главную<ChevronRight /></button>
          : !!games?.length && <button className="home-link" onClick={() => expand(true)}>Все игры<ChevronRight /></button>}
      </div>
      {games?.length ? <div className={fullCatalog ? "games all-games" : "games"} key={fullCatalog ? "all" : "top"}>{games.map(g =>
        <a key={g.id} href={gameUrl(g)} onClick={e => follow(e, visit, g)}>
          <div className="cover"><Cover game={g} /></div>
          <span>{g.name}</span>
        </a>)}</div> :
        <div className="empty"><Gamepad2 />
          {result === null ? "Загрузка игр…" : result === false ? "Не удалось загрузить каталог" : filtering ? "Игры не найдены" : "В каталоге пока нет игр"}
          {result === false && <button onClick={() => reload(n => n + 1)}>Повторить</button>}
          {canEdit && !filtering && result && <button onClick={() => open({})}>Добавить игру</button>}
        </div>}
      {fullCatalog && result?.maxPage > 1 &&
          <div className="tools">
            <button aria-label="Назад" disabled={page === 1} onClick={() => { select(page - 1); window.scrollTo(0, 0); }}><ChevronLeft /></button>
            {page} / {result.maxPage}
            <button aria-label="Далее" disabled={page >= result.maxPage} onClick={() => { select(page + 1); window.scrollTo(0, 0); }}><ChevronRight /></button>
          </div>}
      {!fullCatalog && <>
        <Promos sell={startSale} user={user}
          account={() => user ? visit({mode:"mine"}) : openAccount("login")} />
        {user ? <HomeFeed key={user.id + "-" + revision} openProduct={route.open} openAccount={openAccount} startSale={startSale} />
          : !!games?.length && <BrowseGames games={games} visit={visit} login={() => openAccount("login")} />}
      </>}
    </div>}
    {!me && missingGame && <div className="wrap empty">
      <Gamepad2 />{lookupError || "Загрузка игры…"}
      {lookupError && <><button onClick={refresh}>Повторить</button><button onClick={() => visit(null)}>Каталог игр</button></>}
    </div>}
    {viewingChats && <Chats key={user?.id} user={user} orderId={destination.orderId} navigate={visit} openAccount={openAccount} />}
    {viewingOrders && <Orders key={catalogPath({...destination, chatOrderId:null})} user={user} openAccount={openAccount} notice={destination.notice}
      orderId={destination.orderId} chatOrderId={destination.chatOrderId} chatOrder={destination.order}
      side={destination.side} page={destination.page} navigate={visit} />}
    {board?.mode === "admin" && user && !canEdit
      ? <div className="wrap empty">Модерация доступна только администраторам.
          <button onClick={() => visit(null)}>Каталог игр</button></div>
      : board && <Listings key={"page-" + (board.mode === "seller" ? sellerUrl(board.username) : board.mode || gameUrl(board.game, board.categorySlug))} {...board}
      startSale={startSale} openProduct={route.open} user={user} navigate={visit} openAccount={openAccount} manage={game => open({ game })}
      revision={revision} />}
    </div>
    {children}
    {selling && <SaleDialog close={() => sell(false)} expired={() => openAccount("expired")}
      published={text => {
        sell(false);
        visit({mode:"mine", notice:text});
        reload(n => n + 1);
      }} />}
    {canEdit && modal?.menu && <AdminMenu pending={pending} game={!me && !route.product && destination?.game} open={open}
      moderate={() => { open(null); visit({mode:"admin"}); }} />}
    {canEdit && modal?.disputes && <Disputes user={user} queue={queue} close={() => open(null)} expired={() => openAccount("expired")} />}
    {canEdit && modal && !modal.menu && !modal.disputes && <GameDialog initial={modal.game} canEdit={canEdit} close={() => open(null)} changed={game => { refresh(); if (game?.active === false && game.id === destination?.game?.id) visit(null); }} expired={() => openAccount("expired")} />}
  </div>;
}
