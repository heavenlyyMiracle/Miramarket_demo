import React, { useEffect, useState } from "react";
import { ArrowLeft, Link2, Check, ChevronLeft, ChevronRight, ImageOff, Package, Pencil, Plus, Settings2, Trash2, X } from "lucide-react";
import { admin, catalog, listingPhoto, listings } from "./api";
import Checkout from "./Checkout";
import { ProductReviews, ReviewPage, SellerRating } from "./Reviews";
import { money as price } from "./money.js";
import { Cover, Modal } from "./MarketUI";
import "./listings.css";
import { follow, gameUrl, sellerUrl } from "./catalogRoute";
import { productUrl } from "./productRoute";

const labels = {
  IN_MODERATION: "На модерации", ACTIVE: "Активно", OUT_OF_STOCK: "Нет в наличии",
  INACTIVE: "Неактивно", REJECTED: "Отклонено", BLOCKED: "Заблокировано", DELETED: "Удалено",
};

const errorText = e => ({
  400: "Проверьте поля формы и формат фотографий.",
  403: "Нет доступа к этому действию.",
  404: "Объявление или категория больше недоступны.",
  409: "Статус изменился. Обновите список и попробуйте ещё раз.",
  413: "Фотографии слишком большие для загрузки.",
}[e.status] || "Не удалось выполнить запрос. Попробуйте ещё раз.");

export function Photo({ url, alt }) {
  const [src, set] = useState(null);
  useEffect(() => {
    if (!url) return;
    let live = true, blob;
    async function load() {
      const data = await listingPhoto(url);
      if (live) {
        blob = URL.createObjectURL(data);
        set(blob);
      }
    }
    load().catch(() => { if (live) set(false); });
    return () => { live = false; if (blob) URL.revokeObjectURL(blob); };
  }, [url]);
  if (!url) return <Package />;
  if (src === false) return <ImageOff aria-label="Не удалось загрузить фото" />;
  return src && <img alt={alt} src={src} />;
}

function Preview({ file, remove }) {
  const [src, set] = useState();
  useEffect(() => {
    const url = URL.createObjectURL(file);
    set(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);
  return <div>
    <img src={src} alt={file.name} />
    <button type="button" aria-label={"Убрать " + file.name} onClick={remove}><X /></button>
  </div>;
}

function Editor({ item, submit }) {
  const [warning, warn] = useState("");
  const [files, choose] = useState([]);
  const [length, count] = useState(item?.description.length || 0);
  const invalid = files.length > 10 || files.some(f => !f.size || f.size > 5 * 1024 ** 2)
    || files.reduce((sum, f) => sum + f.size, 0) >= 6 * 1024 ** 2;
  const [changed, setChanged] = useState(false);

  function readValues(data) {
    return {
      title: data.get("title").trim(), description: data.get("description").trim(),
      price: Number(data.get("price")), quantity: Number(data.get("quantity")),
    };
  }

  function onChange(e) {
    warn("");
    if (!item) return;
    const values = readValues(new FormData(e.currentTarget));
    setChanged(values.title !== item.title.trim() || values.description !== item.description.trim()
      || values.price !== item.price || values.quantity !== item.quantity);
  }

  function save(e) {
    e.preventDefault();
    if (invalid || length < 100 || (item && !changed)) return;
    const data = new FormData(e.currentTarget);
    const values = readValues(data);
    if (values.title.length < 3) return warn("Введите хотя бы три символа в названии.");
    if (item) return submit("edit", values);
    data.delete("images");
    files.forEach(file => data.append("images", file));
    for (const [key, value] of Object.entries(values)) data.set(key, value);
    submit("create", data);
  }
  return <form onSubmit={save} onChange={onChange}>
    <label>Название<input required name="title" minLength={3} maxLength={150} defaultValue={item?.title} /></label>
    <label>Описание · {length} / 5000
      <textarea required name="description" minLength={100} maxLength={5000} rows={5}
        placeholder="Опишите товар и условия передачи. Минимум 100 символов."
        defaultValue={item?.description} onChange={e => count(e.target.value.trim().length)} />
    </label>
    <div className="numbers">
      <label>Цена за шт., сум<input required name="price" type="number" step="0.01" min={5000} max={100000000} defaultValue={item?.price} /></label>
      <label>Количество<input required name="quantity" type="number" min={item ? 0 : 1} max={2147483647} defaultValue={item?.quantity ?? 1} /></label>
    </div>
    {!item && <label>Фотографии · до 10 PNG или JPEG
      <input type="file" multiple accept="image/png,image/jpeg" name="images" onChange={e => {
        choose([...files, ...e.target.files]);
        e.target.value = "";
      }} />
      <small>До 5 МБ на фото, до 4096 × 4096. Весь запрос до 6 МБ.</small>
    </label>}
    {!!files.length && <div className="previews">
      {files.map((file, i) => <Preview file={file} key={i} remove={() => choose(files.filter((_, index) => index !== i))} />)}
    </div>}
    {warning && <p role="alert">{warning}</p>}
    {invalid && <p role="alert">Проверьте количество и размер файлов.</p>}
    <p>После сохранения объявление отправится на модерацию.</p>
    <button className="primary" disabled={invalid || length < 100 || (item && !changed)}>
      {item ? "Сохранить" : "Отправить на модерацию"}
    </button>
  </form>;
}

const notices = { create:"Объявление отправлено на модерацию", edit:"Изменения отправлены на модерацию",
  delete:"Объявление удалено", approve:"Объявление опубликовано", reject:"Объявление отклонено" };

export function ListingDialog({ item, view = "create", close, changed, expired, game, category }) {
  const [busy, wait] = useState(false);
  const [error, warn] = useState("");
  async function submit(action, body) {
    wait(true);
    warn("");
    try {
      if (action === "create") await listings("/" + game.slug + "/" + category.slug, "POST", body);
      else if (action === "edit") await listings("/" + item.id, "PUT", body);
      else if (action === "delete") await listings("/" + item.id, "DELETE");
      else await admin("listings/" + item.id + "/" + action, {});
      changed(action, notices[action]);
    } catch (e) {
      if (e.message === "expired" || e.status === 401) return expired();
      warn(errorText(e));
      wait(false);
    }
  }
  const titles = {create:"Новое объявление", edit:"Редактирование", delete:"Удалить объявление?",
    reject:"Отклонить объявление?", approve:"Опубликовать объявление?"};
  return <Modal title={titles[view]} busy={busy} close={close}>
    <fieldset disabled={busy}>
      {view === "create" || view === "edit" ? <>
        {game && <p>{game.name} / {category.name}</p>}
        <Editor item={item} submit={submit} />
      </> : <>
        <b>{item.title}</b>
        <div className="line"><button onClick={close}>Отмена</button>
          <button className={view === "approve" ? "secondary" : "secondary danger"} onClick={() => submit(view)}>Подтвердить</button></div>
      </>}
      {busy && <p role="status">Сохраняем…</p>}
      {error && <p role="alert">{error}</p>}
    </fieldset>
  </Modal>;
}

export default function Listings({ openProduct, startSale, game, categorySlug, mode, username, reviews, user, navigate, openAccount, manage, revision, notice }) {
  const [categories, setCategories] = useState(null);
  const [status, filter] = useState("IN_MODERATION");
  const [page, turn] = useState(1);
  const [result, set] = useState(null);
  const [reload, refresh] = useState(0);
  const [message, note] = useState(notice);
  const reviewer = user?.role === "ROLE_ADMIN";
  const category = categorySlug ? categories?.find(c => c.slug === categorySlug) : categories?.[0];
  const expired = () => openAccount("expired");
  useEffect(() => {
    if (!game) return;
    let live = true;
    setCategories(null);
    catalog("/" + encodeURIComponent(game.slug) + "/categories")
      .then(data => { if (live) setCategories(data); })
      .catch(() => { if (live) setCategories([]); if (live) note("Не удалось загрузить категории."); });
    return () => { live = false; };
  }, [game, revision, reload]);
  useEffect(() => {
    if (!user || (game && !category) || (mode === "admin" && !reviewer)) return;
    let live = true;
    set(null);
    const params = "page=" + page + "&size=12";
    const request = mode === "seller" ? listings("/seller?username=" + encodeURIComponent(username) + "&" + params)
      .then(data => ({...data.listings, seller:data}))
      : mode === "admin" ? admin("listings?status=" + status + "&" + params)
      : listings(mode === "mine" ? "/mine?" + params : "?categoryId=" + category.id + "&" + params);
    request.then(data => {
      if (!live) return;
      if (page > 1 && !data.items.length) turn(1);
      else set(data);
    }).catch(e => {
      if (!live) return;
      if (e.message === "expired" || e.status === 401) expired();
      else set({error:mode === "seller" && e.status === 404 ? "Продавец не найден." : errorText(e)});
    });
    return () => { live = false; };
  }, [user, mode, username, status, category?.id, page, reload, revision]);
  useEffect(() => { note(notice); }, [notice]);
  if (reviews && user && result?.seller) {
    return <ReviewPage seller={result.seller} navigate={navigate} openProduct={openProduct} expired={expired} />;
  }
  if (reviews && user && !result) return <div className="review-loading" role="status">Загружаем отзывы…</div>;
  return <div className="wrap board">
    <button className="back" onClick={() => navigate(null)}><ArrowLeft />Каталог игр</button>
    <div className="line board-title">
      <div>
        {game && <div className="game-icon"><Cover game={game} /></div>}
        {mode === "seller" && <div className="seller-icon">
          {result?.seller?.avatar ? <img src={result.seller.avatar} alt="" /> : username[0].toUpperCase()}
        </div>}
        {mode === "seller" ? <div><h1>{username}</h1>
          {result?.seller && <button className="seller-reviews-link" onClick={() => navigate({mode, username, reviews:true})}>
            <SellerRating sellerId={result.seller.sellerId} /><ChevronRight />
          </button>}
          {result?.seller?.createdAt && <p className="seller-date">На сайте с {new Date(result.seller.createdAt).toLocaleDateString("ru-RU")}</p>}
        </div> : <h1>{game?.name || (mode === "mine" ? "Мои объявления" : "Модерация")}</h1>}
      </div>
      <div>
        {game && reviewer && <button className="secondary" onClick={() => manage(game)}><Settings2 />Настроить</button>}
        {user && (category || mode === "mine") && <button className="primary" onClick={startSale}><Plus />{game ? "Разместить" : "Продать"}</button>}
      </div>
    </div>
    {mode === "admin" && <div className="chips">{Object.entries(labels).map(([key,label]) =>
      <button key={key} aria-pressed={status === key} onClick={() => { filter(key); turn(1); note(""); }}>{label}</button>)}</div>}
    {game && <div className="chips">{categories?.map(c =>
      <a key={c.id} href={gameUrl(game, c.slug)} aria-current={category?.id === c.id ? "page" : undefined}
        onClick={e => follow(e, navigate, game, c.slug)}>{c.name}</a>)}</div>}
    {message && <div className="line notice" role="status">{message}<button aria-label="Скрыть" onClick={() => note("")}><X /></button></div>}
    {game && !category ? <div className="empty">{!categories ? "Загрузка категорий…" : categorySlug ? "Категория не найдена" : "Нет доступных категорий"}
      {categories && <button onClick={() => { note(""); refresh(n => n+1); }}>Обновить</button>}</div>
      : !user ? <div className="empty"><Package />Войдите, чтобы смотреть и размещать объявления
        <button onClick={() => openAccount("login")}>Войти</button></div>
      : !result?.items?.length ? <div className="empty"><Package />
        {!result ? "Загрузка объявлений…" : result.error || "Здесь пока нет объявлений"}
        {result?.error && <button onClick={() => refresh(n => n + 1)}>Повторить</button>}</div>
      : <>
        <div className="offers">{result.items.map(item => <a key={item.id} href={productUrl(item)} onClick={e => openProduct(e, item, {
          trail: mode === "seller" ? username : game ? game.name + " / " + category.name : mode === "mine" ? "Мои объявления" : "Модерация",
          source: mode, status, page, active: item.status === "ACTIVE"
        })}>
          <div className="offer-photo"><Photo key={item.images[0]} url={item.images[0]} alt="" />
            {mode && <span className="badge">{labels[item.status]}</span>}</div>
          <div className="offer-info">
            <strong className="amount">{price(item.price)}</strong>
            <b>{item.title}</b>
            <div className="line"><span><i>{item.sellerUsername[0]}</i>{item.sellerUsername}</span>{item.quantity} шт.</div>
          </div>
        </a>)}</div>
        {result.maxPage > 1 && <div className="pager">
          <button disabled={page === 1} aria-label="Назад" onClick={() => turn(page - 1)}><ChevronLeft /></button>
          {page} / {result.maxPage}
          <button disabled={page >= result.maxPage} aria-label="Далее" onClick={() => turn(page + 1)}><ChevronRight /></button>
        </div>}
      </>}
  </div>;
}

function ProductGallery({ item }) {
  const [index, select] = useState(0);
  const photos = item.images;
  return <div className="product-gallery">
    <div className="stage">
      <Photo key={photos[index]} url={photos[index]} alt={item.title} />
      {photos.length > 1 && <>
        <button aria-label="Предыдущее фото" onClick={() => select((index + photos.length - 1) % photos.length)}><ChevronLeft /></button>
        <button aria-label="Следующее фото" onClick={() => select((index + 1) % photos.length)}><ChevronRight /></button>
        <span>{index + 1} / {photos.length}</span>
      </>}
    </div>
    {photos.length > 1 && <div className="thumbs">{photos.map((url,i) =>
      <button key={url} aria-label={"Фото " + (i+1)} aria-pressed={index === i} onClick={() => select(i)}>
        <Photo url={url} alt="" />
      </button>)}</div>}
  </div>;
}

async function loadProduct(product) {
  const { id, source, status, page, active } = product;
  // GET /listings/{id} only returns active listings.
  if (active !== false || !["mine", "admin"].includes(source)) {
    return listings("/" + id);
  }
  const params = new URLSearchParams({page, size:12});
  const data = source === "mine" ? await listings("/mine?" + params)
    : await admin("listings?status=" + encodeURIComponent(status) + "&" + params);
  return data.items.find(item => String(item.id) === id) || listings("/" + id);
}

export function ProductPage({ product, user, navigate, back, openAccount, changed }) {
  const [item, set] = useState(null);
  const [error, warn] = useState("");
  const [attempt, retry] = useState(0);
  const [action, show] = useState(null);
  const [copy, feedback] = useState("");
  const expired = () => openAccount("expired");
  useEffect(() => {
    if (!user) return;
    let live = true;
    warn("");
    set(null);
    loadProduct(product).then(data => {
      if (!live) return;
      set(data);
      if (data.gameSlug && data.categorySlug && String(data.id) === product.id) {
        history.replaceState(history.state, "", productUrl(data) + location.search + location.hash);
      }
      document.title = data.title + " · MiraMarket";
    }).catch(e => {
      if (!live) return;
      if (e.status === 401 || e.message === "expired") expired();
      else warn(errorText(e));
    });
    return () => { live = false; document.title = "MiraMarket • Игровой маркетплейс"; };
  }, [user, product, attempt]);
  const owner = user && item?.sellerUsername === user.username;
  const reviewer = user?.role === "ROLE_ADMIN";
  async function share() {
    try {
      await navigator.clipboard.writeText(location.href);
      feedback("Ссылка скопирована");
    } catch {
      feedback("Скопируйте адрес из строки браузера");
    }
  }
  return <div className="wrap product">
    <div className="line product-top">
      <button onClick={back}><ArrowLeft />{product.trail || "Каталог игр"}</button>
      {item?.status === "ACTIVE" && <button onClick={share} aria-label="Скопировать ссылку"><Link2 />{copy || "Поделиться"}</button>}
    </div>
    {!user ? <div className="empty"><Package />Войдите, чтобы посмотреть объявление
      <button onClick={() => openAccount("login")}>Войти</button></div>
      : error ? <div className="empty" role="alert">{error}<button onClick={() => retry(attempt+1)}>Повторить</button></div>
      : !item ? <div className="empty" role="status">Загружаем объявление…</div>
      : <div className="product-grid">
        <ProductGallery item={item} />
        <div className="product-side">
          <div className="product-panel">
            <div className="line"><strong>{price(item.price)}</strong>
              {item.status !== "ACTIVE" && <span className="badge">{labels[item.status]}</span>}</div>
            <h1>{item.title}</h1>
            <div className="stock"><Package />В наличии <b>{item.quantity} шт.</b></div>
            {reviewer && item.status === "IN_MODERATION" && <div className="numbers">
              <button className="secondary" onClick={() => show("reject")}><X />Отклонить</button>
              <button className="secondary" onClick={() => show("approve")}><Check />Одобрить</button>
            </div>}
            {owner && !["BLOCKED","DELETED","REJECTED"].includes(item.status) &&
              <button className="primary" onClick={() => show("edit")}><Pencil />Изменить</button>}
            {!owner && item.status === "ACTIVE" && <div className="checkout">
              <button className="primary" disabled={item.quantity < 1} onClick={() => show("buy")}>
                {item.quantity < 1 ? "Нет в наличии" : "Купить"}
              </button>
            </div>}
            {(owner || reviewer) && item.status !== "DELETED" &&
              <button className="danger" onClick={() => show("delete")}><Trash2 />Удалить</button>}
          </div>
          <a className="product-panel seller" href={sellerUrl(item.sellerUsername)} onClick={event => {
            if (event.ctrlKey || event.metaKey || event.altKey || event.shiftKey || event.button !== 0) return;
            event.preventDefault();
            navigate({mode:"seller", username:item.sellerUsername});
          }}>
            <span>{item.sellerUsername[0]}</span>
            <div><p>Продавец</p><b>{item.sellerUsername}</b><SellerRating sellerId={item.sellerId} /></div>
            <ChevronRight />
          </a>
        </div>
        <div className="product-panel product-description">
          <h2>Описание</h2>
          <div className="description">{item.description}</div>
          <p>Объявление № {item.id} · {new Date(item.createdAt).toLocaleDateString("ru-RU")}</p>
        </div>
        <ProductReviews item={item} navigate={navigate} expired={expired} />
        {action === "buy" && <Checkout buyerId={user.id} item={item} close={() => show(null)} expired={expired}
          reload={() => { show(null); retry(n => n + 1); }}
          openOrders={() => navigate({mode:"orders"})}
          purchased={order => navigate({mode:"orders", chatOrderId:order.id, order,
            notice:"Заказ №" + order.id + " оплачен на сумму " + price(order.totalPrice)})} />}
        {action && action !== "buy" && <ListingDialog item={item} view={action} changed={changed} close={() => show(null)} expired={expired} />}
      </div>}
  </div>;
}
