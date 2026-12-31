import React, { useEffect, useState } from "react";
import { ArrowDownUp, ArrowLeft, ChevronDown, ChevronRight, MessageSquareText, Package, ShieldCheck, Star } from "lucide-react";
import { orders, sellerRating, sellerReviews } from "./api";
import { Modal } from "./MarketUI";
import { money } from "./money.js";
import { sellerUrl } from "./catalogRoute";
import { productUrl } from "./productRoute";
import "./reviews.css";

const scores = [1, 2, 3, 4, 5];
const labels = ["Выберите оценку", "Очень плохо", "Плохо", "Нормально", "Хорошо", "Отлично"];
const units = {one:"отзыв", few:"отзыва", many:"отзывов"};
const plurals = new Intl.PluralRules("ru");

export function Stars({ rating }) {
  return <span className="stars" role="img" aria-label={rating + " из 5"}>
    {scores.map(score => <span key={score}>
      <Star />
      <span style={{width:Math.min(1, Math.max(0, rating - score + 1)) * 100 + "%"}}><Star /></span>
    </span>)}
  </span>;
}

export function SellerRating({ sellerId }) {
  const [data, set] = useState(null);
  useEffect(() => {
    let live = true;
    set(null);
    sellerRating(sellerId).then(result => { if (live) set(result); })
      .catch(() => { if (live) set(false); });
    return () => { live = false; };
  }, [sellerId]);
  const count = data?.reviewCount;
  const average = data && Math.round(data.averageRating * 10) / 10;
  return <span className="seller-rating">
    {data === null ? "Загрузка…" : !data ? "Рейтинг недоступен" : <>
      <b>{count ? average.toLocaleString("ru-RU", {minimumFractionDigits:1}) : "—"}</b>
      <Stars rating={average} />
      <span>{count ? count.toLocaleString("ru-RU") + " " + units[plurals.select(count)] : "Нет отзывов"}</span>
    </>}
  </span>;
}

const dateFormat = new Intl.DateTimeFormat("ru-RU", {
  day:"numeric", month:"short", year:"numeric", hour:"2-digit", minute:"2-digit"
});

function ReviewRow({ review, openProduct }) {
  const { authorUsername, authorAvatar, createdAt, product } = review;
  const [failed, fail] = useState(false);
  return <li>
    <a className="review-author" aria-label={"Профиль " + authorUsername} href={sellerUrl(authorUsername)}>
      {authorAvatar && !failed ? <img loading="lazy" src={authorAvatar} alt="" onError={() => fail(true)} /> : authorUsername[0]}
    </a>
    <div className="review-by">
      <a href={sellerUrl(authorUsername)}>{authorUsername}</a>
      <time dateTime={createdAt}>{dateFormat.format(new Date(createdAt))}</time>
    </div>
    <Stars rating={review.rating} />
    {review.text && <p>{review.text}</p>}
    {product && openProduct && <a className="review-product" href={productUrl(product)}
      onClick={e => openProduct(e, product, {trail:"Отзывы", active:true})}>
      <Package /><b>{money(product.price)}</b><span>{product.title}</span><ChevronRight />
    </a>}
  </li>;
}

function ReviewFeed({ sellerId, rating, withText, oldestFirst, expired, openProduct, reset, preview }) {
  const [page, turn] = useState(1);
  const [result, set] = useState(null);
  const [error, warn] = useState(false);
  const [attempt, retry] = useState(0);
  useEffect(() => {
    let live = true;
    warn(false);
    sellerReviews(sellerId, page, {rating, withText, oldestFirst, size:preview ? 3 : 10}).then(data => {
      if (!live) return;
      set(previous => {
        if (page === 1) return data;
        const ids = new Set(previous.items.map(item => item.id));
        return {...data, items:[...previous.items, ...data.items.filter(item => !ids.has(item.id))]};
      });
    }).catch(e => {
      if (!live) return;
      if (e.status === 401 || e.message === "expired") expired();
      else warn(true);
    });
    return () => { live = false; };
  }, [sellerId, page, rating, withText, oldestFirst, attempt, preview]);

  if (result && !result.items.length) return <div className="empty"><MessageSquareText />
    {rating || withText ? <>Нет отзывов с такими фильтрами<button onClick={reset}>Сбросить фильтры</button></>
      : "У продавца пока нет отзывов"}
  </div>;
  return <>
    {result && <ul className="review-list">
      {result.items.map(review => <ReviewRow key={review.id} review={review} openProduct={openProduct} />)}
    </ul>}
    {error ? <div className="empty" role="alert">Не удалось загрузить отзывы.
      <button onClick={() => retry(n => n + 1)}>Повторить</button>
    </div> : result?.page !== page ? <div className="review-loading" role="status">Загружаем отзывы…</div>
      : !preview && page < result.maxPage && <button className="secondary review-more" onClick={() => turn(page + 1)}>
        Показать ещё <ChevronDown />
      </button>}
  </>;
}

export function ReviewPage({ seller, navigate, openProduct, expired }) {
  const [rating, rate] = useState("");
  const [withText, filter] = useState(false);
  const [oldestFirst, sort] = useState(false);
  return <div className="wrap review-page">
    <div className="review-heading">
      <button aria-label="К продавцу" onClick={() => navigate({mode:"seller", username:seller.username})}><ArrowLeft /></button>
      <h1>Отзывы о {seller.username}</h1>
    </div>
    <div className="review-summary">
      <SellerRating sellerId={seller.sellerId} />
      <p><ShieldCheck />Отзывы оставляют покупатели после завершения заказа</p>
    </div>
    <div className="review-tools">
      <label className="review-select" data-active={!!rating}>
        <Star />{rating ? rating + " из 5" : "Оценка"}<ChevronDown />
        <select aria-label="Фильтр по оценке" value={rating} onChange={e => rate(e.target.value)}>
          <option value="">Все оценки</option>
          {[5,4,3,2,1].map(n => <option key={n} value={n}>{n} из 5</option>)}
        </select>
      </label>
      <button aria-pressed={withText} onClick={() => filter(!withText)}><i />С текстом</button>
      <label className="review-select review-sort">
        <ArrowDownUp />{oldestFirst ? "Сначала старые" : "Сначала новые"}
        <select aria-label="Порядок отзывов" value={oldestFirst ? "old" : "new"} onChange={e => sort(e.target.value === "old")}>
          <option value="new">Сначала новые</option>
          <option value="old">Сначала старые</option>
        </select>
      </label>
    </div>
    <ReviewFeed key={[rating, withText, oldestFirst].join("-")} sellerId={seller.sellerId}
      rating={rating} withText={withText} oldestFirst={oldestFirst} expired={expired} openProduct={openProduct}
      reset={() => { rate(""); filter(false); }} />
  </div>;
}

export function ProductReviews({ item, navigate, expired }) {
  return <div className="product-panel product-reviews">
    <button onClick={() => navigate({mode:"seller", username:item.sellerUsername, reviews:true})}>
      Отзывы о {item.sellerUsername}<ChevronRight />
    </button>
    <ReviewFeed preview sellerId={item.sellerId} expired={expired} />
  </div>;
}

export function ReviewDialog({ order, close, published, reload, expired }) {
  const [rating, rate] = useState(0);
  const [hover, preview] = useState(0);
  const [text, edit] = useState("");
  const [busy, wait] = useState(false);
  const [error, warn] = useState("");
  const [conflict, setConflict] = useState(false);
  const current = hover || rating;

  async function submit(event) {
    event.preventDefault();
    if (busy || !rating) return;
    wait(true);
    warn("");
    try {
      const review = await orders("/" + order.id + "/review", {rating, text:text.trim()}, "POST");
      published(review);
    } catch (e) {
      if (e.status === 401 || e.message === "expired") return expired();
      if (e.status === 409) return setConflict(true);
      warn(e.status === 403 ? "Только покупатель может оставить отзыв." :
        e.status === 400 ? "Проверьте оценку и длину комментария." :
        "Не удалось опубликовать отзыв. Попробуйте ещё раз.");
    } finally { wait(false); }
  }

  if (conflict) return <Modal title="Не удалось оставить отзыв" close={reload}>
    <p role="alert">Отзыв уже оставлен или статус заказа изменился.</p>
    <button className="primary" onClick={reload}>Обновить заказы</button>
  </Modal>;

  return <Modal title="Оставить отзыв" close={close} busy={busy}>
    <form className="review-form" onSubmit={submit}>
      <fieldset disabled={busy}>
        <div className="review-purchase">
          <div aria-hidden="true">{order.sellerUsername[0]}</div>
          <div><strong>{order.sellerUsername}</strong><p>{order.title}</p></div>
          <b>{money(order.totalPrice)}</b>
        </div>
        <div className="score-picker" role="radiogroup" aria-label="Оценка продавца"
          onMouseLeave={() => preview(0)}>
          {scores.map(score => <label key={score} onMouseEnter={() => preview(score)}>
            <input type="radio" name="rating" value={score} required checked={rating === score}
              aria-label={score + " из 5 — " + labels[score]} onChange={() => { rate(score); preview(0); }} />
            <Star className={score <= current ? "filled" : ""} />
          </label>)}
        </div>
        <b className="score-label">{labels[current]}</b>
        <label className="review-comment">
          <textarea aria-label="Комментарий" rows={4} maxLength={300} value={text} onChange={e => edit(e.target.value)}
            placeholder="Расскажите о покупке (необязательно)" />
          <span>{text.length} / 300</span>
        </label>
        {error && <p role="alert">{error}</p>}
        <button type="submit" className="primary" disabled={!rating || busy}>
          {busy ? "Публикуем…" : "Опубликовать отзыв"}
        </button>
      </fieldset>
    </form>
  </Modal>;
}
