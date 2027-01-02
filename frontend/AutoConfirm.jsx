import React, { useEffect, useState } from "react";
import { Clock3 } from "lucide-react";
import { autoConfirmDeadline, countdown } from "./orderActions.js";

const localTime = new Intl.DateTimeFormat("ru-RU", {
  day:"numeric", month:"short", hour:"2-digit", minute:"2-digit", second:"2-digit",
});

export default function AutoConfirm({ order }) {
  const deadline = autoConfirmDeadline(order);
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    if (deadline === null) return;
    let timer;
    function tick() {
      const time = Date.now();
      setNow(time);
      if (time < deadline) timer = setTimeout(tick, (deadline - time) % 1000 || 1000);
    }
    tick();
    return () => clearTimeout(timer);
  }, [deadline]);

  if (deadline === null) return null;
  const remaining = countdown(deadline - now);
  return <div className="auto-confirm">
    <b><Clock3 size={15} aria-hidden="true" />{remaining ? "Автоподтверждение" : "Ожидаем автоподтверждения"}</b>
    {remaining && <span><strong role="timer">{remaining}</strong>
      <time dateTime={order.autoConfirmAt}>{localTime.format(deadline)}</time></span>}
  </div>;
}
