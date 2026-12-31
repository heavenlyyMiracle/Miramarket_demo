import React, { useEffect, useState } from "react";
import { ArrowDownUp, ChevronDown, ChevronRight, Gamepad2, Package, Star } from "lucide-react";
import { catalog, listings } from "./api";
import { follow, gameUrl } from "./catalogRoute";
import { productUrl } from "./productRoute";
import { Cover } from "./MarketUI";
import { Photo } from "./Listings";
import { money } from "./money.js";

function GameCategories({ game, visit }) {
  const [categories, set] = useState(null);
  useEffect(() => {
    let live = true;
    catalog("/" + encodeURIComponent(game.slug) + "/categories")
      .then(data => { if (live) set(data); })
      .catch(() => { if (live) set([]); });
    return () => { live = false; };
  }, [game.slug]);
  return <div className="game-links">
    <a href={gameUrl(game)} onClick={e => follow(e, visit, game)}>
      <div className="cover"><Cover game={game} /></div>{game.name}<ChevronRight />
    </a>
    {categories?.length > 0 && <div>
      {categories.slice(0, 4).map(c => <a key={c.id} href={gameUrl(game, c.slug)}
        onClick={e => follow(e, visit, game, c.slug)}>{c.name}</a>)}
    </div>}
  </div>;
}

export function BrowseGames({ games, visit, login }) {
  return <div className="home-products">
    <div className="line heading"><h2>Категории игр</h2>
      <button className="home-link" onClick={login}>Войти для покупок<ChevronRight /></button>
    </div>
    <div className="game-directory">
      {games.slice(0, 6).map(game => <GameCategories game={game} key={game.id} visit={visit} />)}
    </div>
  </div>;
}

function FeedCard({ item, openProduct }) {
  const [failed, fail] = useState(false);
  return <a className="feed-card" href={productUrl(item)}
    onClick={e => openProduct(e, item, {trail:"Главная", active:true})}>
    <div className="feed-image">
      {item.image ? <Photo url={item.image} alt="" /> : item.gameImage ?
        <Cover game={{imageUrl:item.gameImage}} /> : <Gamepad2 />}
    </div>
    <strong>{money(item.price)}</strong>
    <span className="feed-title">{item.title}</span>
    <span className="feed-game">{item.gameName}</span>
    <div className="feed-seller">
      {item.sellerAvatar && !failed ? <img loading="lazy" onError={() => fail(true)} alt=""
        src={"/api/avatars/" + item.sellerAvatar} /> : <i>{item.sellerUsername[0]}</i>}
      <span>{item.sellerUsername}</span>
      {item.rating != null && <b><Star />{item.rating.toFixed(1)}</b>}
    </div>
  </a>;
}

const sorting = {NEWEST:"Сначала новые", PRICE_ASC:"Сначала дешевле", PRICE_DESC:"Сначала дороже"};

export function HomeFeed({ openProduct, openAccount, startSale }) {
  const [order, sort] = useState("NEWEST");
  const [page, turn] = useState(1);
  const [result, set] = useState(null);
  const [error, warn] = useState(false);
  const [attempt, retry] = useState(0);
  useEffect(() => {
    let live = true;
    warn(false);
    listings("/feed?" + new URLSearchParams({order, page, size:20})).then(data => {
      if (!live) return;
      set(current => {
        if (page === 1) return data;
        const ids = new Set(current.items.map(item => item.id));
        return {...data, items:[...current.items, ...data.items.filter(item => !ids.has(item.id))]};
      });
    }).catch(e => {
      if (!live) return;
      if (e.status === 401 || e.message === "expired") openAccount("expired");
      else warn(true);
    });
    return () => { live = false; };
  }, [order, page, attempt]);

  return <div className="home-products">
    <div className="line heading">
      <h2>Товары</h2>
      <label className="feed-sort">
        <ArrowDownUp />{sorting[order]}
        <select aria-label="Сортировка товаров" value={order} onChange={e => {
          sort(e.target.value); turn(1); set(null);
        }}>
          {Object.entries(sorting).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
        </select>
      </label>
    </div>
    {result?.items.length > 0 && <div className="feed-grid">
      {result.items.map(item => <FeedCard key={item.id} item={item} openProduct={openProduct} />)}
    </div>}
    {error ? <div className="empty" role="alert">Не удалось загрузить товары.
      <button onClick={() => retry(n => n + 1)}>Повторить</button></div>
      : result?.page !== page ? <div className="feed-loading" role="status">Загружаем товары…</div>
      : !result.items.length ? <div className="empty"><Package />Пока нет товаров в продаже
        <button onClick={startSale}>Разместить объявление</button></div>
      : page < result.maxPage && <button className="secondary feed-more" onClick={() => turn(page + 1)}>
        Показать ещё <ChevronDown />
      </button>}
  </div>;
}
