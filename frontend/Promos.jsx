import React, { useState } from "react";
import { Modal } from "./MarketUI";
import { ArrowUpRight } from "lucide-react";

function Gem() {
  return <svg viewBox="0 0 216 164" aria-hidden="true">
    <defs>
      <linearGradient id="facet" x2=".8" y2="1">
        <stop stopColor="white"/><stop offset=".42" stopColor="#42eaff"/><stop offset="1" stopColor="#285aff"/>
      </linearGradient>
    </defs>
    <g transform="rotate(13 108 82)">
      <path d="M102 6 164 38 177 92 117 155 46 115 36 58Z" fill="#4188ff"/>
      <path d="M36 58 102 6 138 40 80 68Z" fill="url(#facet)"/>
      <path d="M102 6 164 38 138 40Z" fill="#b5faff"/>
      <path d="M138 40 164 38 177 92 153 81Z" fill="#83eaff"/>
      <path d="M80 68 138 40 153 81 110 121Z" fill="url(#facet)"/>
      <path d="M80 68 110 121 46 115Z" fill="#1961ea"/>
      <path d="M46 115 110 121 117 155Z" fill="#83dfff"/>
      <path d="M153 81 177 92 117 155 110 121Z" fill="#3f4ded"/>
      <path d="M36 58 80 68 46 115Z" fill="#59ceff"/>
      <path d="M36 58 80 68 138 40 153 81 110 121 80 68" fill="none" stroke="white" opacity=".65"/>
    </g>
    <path d="m61 25 4 16 17 4-17 4-4 16-4-16-16-4 16-4zm105 77 3 10 10 3-10 3-3 10-3-10-10-3 10-3z" fill="white"/>
  </svg>;
}

function Coins() {
  return <svg viewBox="0 0 216 164" aria-hidden="true">
    <defs>
      <linearGradient id="gold" x2=".8" y2="1">
        <stop stopColor="#fffbd2"/><stop offset=".4" stopColor="#ffdd5b"/><stop offset="1" stopColor="#ff8623"/>
      </linearGradient>
      <g id="coin">
        <circle cy="8" r="58" fill="#e76317" stroke="#ff9b30" strokeWidth="3"/>
        <circle r="57" fill="url(#gold)" stroke="#fff1a0" strokeWidth="3"/>
        <circle r="44" fill="#ffab26" stroke="#f1861e" strokeWidth="4"/>
        <path d="M-30 21V-22H-16L0-4 16-22H30V21H15V-1L0 15-15-1V21Z" fill="#dc681d" transform="translate(0 4)"/>
        <path d="M-30 21V-22H-16L0-4 16-22H30V21H15V-1L0 15-15-1V21Z" fill="#fff2a4"/>
      </g>
    </defs>
    <use href="#coin" transform="translate(53 46) rotate(-34) scale(.46 .29)"/>
    <use href="#coin" transform="translate(131 69) rotate(26) scale(1 .93)"/>
    <use href="#coin" transform="translate(70 120) rotate(-21) scale(.69 .52)"/>
    <path fill="white" d="m169 14 4 14 14 4-14 4-4 14-4-14-14-4 14-4zm-121 58 3 9 9 3-9 3-3 9-3-9-9-3 9-3z"/>
  </svg>;
}

function Shield() {
  return <svg viewBox="0 0 216 164" aria-hidden="true">
    <defs>
      <linearGradient id="shield-shell" x1="0" x2=".8" y2="1">
        <stop stopColor="white"/><stop offset=".4" stopColor="#c7faff"/><stop offset=".58" stopColor="#4da8ff"/><stop offset="1" stopColor="#aec4ff"/>
      </linearGradient>
      <linearGradient id="shield-face" x1=".4" x2=".65" y2="1">
        <stop stopColor="#6af8ff"/><stop offset=".45" stopColor="#18a3ff"/><stop offset="1" stopColor="#2941d5"/>
      </linearGradient>
      <path id="shield-outline" d="M109 8Q143 26 170 32L167 81Q161 126 109 155Q57 126 51 81L48 32Q78 25 109 8Z" />
    </defs>
    <g transform="rotate(12 109 82)">
      <use href="#shield-outline" x="10" y="2" fill="#2744d5"/>
      <use href="#shield-outline" fill="url(#shield-shell)" stroke="#ccfaff" strokeWidth="2"/>
      <use href="#shield-outline" fill="url(#shield-face)" transform="translate(17 13) scale(.84)" />
      <path d="M109 20Q78 36 58 40L61 81Q69 120 109 143Z" fill="#ffffff30"/>
      <path d="m82 81 19 18 36-42" fill="none" stroke="#1147cf" strokeWidth="16" strokeLinecap="round" strokeLinejoin="round" transform="translate(3 4)" />
      <path d="m82 81 19 18 36-42" fill="none" stroke="#fff" strokeWidth="15" strokeLinecap="round" strokeLinejoin="round"/>
    </g>
    <path fill="white" d="m44 17 4 14 14 4-14 4-4 14-4-14-14-4 14-4zm117 91 3 11 11 3-11 3-3 11-3-11-11-3 11-3z"/>
  </svg>;
}

export default function Promos({ sell, account, user }) {
  const [guide, show] = useState(false);
  return <>
    <div className="promos">
      <button onClick={sell}>
        <strong>Продай игровые<br/>предметы</strong>
        <span>Разместить <ArrowUpRight /></span><Coins />
      </button>
      <button onClick={() => show(true)}>
        <strong>Как проходит<br/>сделка</strong>
        <span>Узнать больше <ArrowUpRight /></span><Shield />
      </button>
      <button onClick={account}>
        <strong>{user ? <>Мои<br/>объявления</> : <>Профиль<br/>игрока</>}</strong>
        <span>{user ? "Открыть" : "Войти"} <ArrowUpRight /></span><Gem />
      </button>
    </div>
    {guide && <Modal title="Как проходит сделка" close={() => show(false)}>
      <ol className="deal-guide">
        <li><b>Оплатите заказ</b><p>Сумма заказа замораживается до завершения сделки.</p></li>
        <li><b>Получите товар</b><p>Договоритесь о передаче с продавцом в чате заказа.</p></li>
        <li><b>Проверьте покупку</b><p>Если всё в порядке, подтвердите получение и оцените продавца. Если возникла проблема, покупатель или продавец может открыть спор в заказе или чате на любом этапе.</p></li>
      </ol>
      <button className="primary" onClick={() => show(false)}>Понятно</button>
    </Modal>}
  </>;
}
