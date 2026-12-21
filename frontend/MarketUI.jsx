import React, { useEffect, useRef, useState } from "react";
import { Gamepad2, X } from "lucide-react";

export function Cover({ game }) {
  const [failed, setFailed] = useState(false);
  const src = game.imageUrl || game.image;
  return src && !failed
    ? <img alt="" src={src} onError={() => setFailed(true)} />
    : <Gamepad2 className="placeholder" />;
}

export function Modal({ title, close, children, busy }) {
  const ref = useRef(null);
  useEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return <dialog ref={ref} aria-label={title} onCancel={e => {
    e.preventDefault();
    if (!busy) close();
  }}>
    <div className="line">
      <h2>{title}</h2>
      <button disabled={busy} aria-label="Закрыть" onClick={close}><X /></button>
    </div>
    {children}
  </dialog>;
}

