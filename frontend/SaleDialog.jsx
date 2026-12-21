import React, { useEffect, useState } from "react";
import { ArrowLeft, ChevronLeft, ChevronRight, Layers, Search, ShieldCheck } from "lucide-react";
import { catalog } from "./api";
import { Cover, Modal } from "./MarketUI";
import { ListingDialog } from "./Listings";
import "./sale.css";

const rules = [
  ["Опишите товар точно", "Укажите, что получит покупатель, как и в какой срок. Используйте фотографии своего товара."],
  ["Проверьте цену и наличие", "Укажите цену за одну единицу и количество, которое можете передать."],
  ["Берегите личные данные", "Не публикуйте пароли, коды подтверждения и платёжные данные в описании или на фото."],
  ["Учитывайте модерацию", "Новое объявление и каждое изменение отправляются на проверку перед публикацией."],
];

export default function SaleDialog({ close, expired, published }) {
  const [accepted, accept] = useState(false);
  const [step, move] = useState("rules");
  const [game, choose] = useState(null);
  const [category, select] = useState(null);
  const [query, search] = useState("");
  const [page, turn] = useState(1);
  const [result, set] = useState(null);
  const [retry, reload] = useState(0);
  const games = step === "games";

  useEffect(() => {
    if (step === "rules") return;
    let live = true;
    const timer = setTimeout(async () => {
      const filter = query.trim() ? "/search?game=" + encodeURIComponent(query.trim()) + "&" : "?";
      try {
        const data = await catalog(games ? filter + "page=" + page + "&size=24"
          : "/" + encodeURIComponent(game.slug) + "/categories");
        if (live) set(games ? data : {items:data});
      } catch {
        if (live) set(false);
      }
    }, games && query.trim() ? 250 : 0);
    return () => { live = false; clearTimeout(timer); };
  }, [step, game, page, query, retry]);

  function go(next) {
    set(null);
    move(next);
  }
  function changePage(next) {
    set(null);
    turn(next);
  }
  if (category) return <ListingDialog game={game} category={category} close={() => select(null)}
    expired={expired} changed={(_, text) => published(text)} />;

  const title = {rules:"Правила продажи", games:"Выберите игру", categories:"Выберите категорию"}[step];
  return <Modal key={step} title={title} close={close}>
    <div className="sale">
      {step === "rules" ? <>
        <ol>{rules.map(([name, text]) => <li key={name}><b>{name}</b><p>{text}</p></li>)}</ol>
        <label className="agreement"><input type="checkbox" checked={accepted}
          onChange={e => accept(e.target.checked)} />Я прочитал правила и согласен с ними</label>
        <button className="primary" disabled={!accepted} onClick={() => go("games")}>
          <ShieldCheck />Продолжить
        </button>
      </> : <>
        <button className="previous" onClick={() => go(games ? "rules" : "games")}>
          <ArrowLeft />{games ? "Правила продажи" : "Все игры"}
        </button>
        {games ? <label className="lookup"><Search />
          <input type="search" aria-label="Найти игру для продажи" placeholder="Найти игру"
            value={query} onChange={e => { search(e.target.value); changePage(1); }} />
        </label> : <div className="picked"><div className="game-icon"><Cover game={game} /></div>{game.name}</div>}
        {result === null ? <p role="status">Загрузка…</p>
          : result === false ? <button className="secondary" onClick={() => { set(null); reload(n => n + 1); }}>Ошибка загрузки. Повторить</button>
          : !result.items.length ? <p>{games ? "Игры не найдены" : "У этой игры пока нет категорий. Выберите другую игру."}</p>
          : games ? <>
            <div className="sale-games">{result.items.map(g =>
              <button key={g.id} onClick={() => { choose(g); go("categories"); }}>
                <div className="cover"><Cover game={g} /></div><span>{g.name}</span>
              </button>)}</div>
            {result.maxPage > 1 && <div className="pager">
              <button aria-label="Предыдущая страница" disabled={page === 1} onClick={() => changePage(page-1)}><ChevronLeft /></button>
              {page} / {result.maxPage}
              <button aria-label="Следующая страница" disabled={page >= result.maxPage} onClick={() => changePage(page+1)}><ChevronRight /></button>
            </div>}
          </> : <div className="sale-categories">{result.items.map(c =>
            <button key={c.id} onClick={() => select(c)}><Layers />{c.name}<ChevronRight /></button>)}</div>}
      </>}
    </div>
  </Modal>;
}
