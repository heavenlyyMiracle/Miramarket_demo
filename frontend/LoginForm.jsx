import React, { useEffect, useState } from "react";
import { ArrowRight, Mail } from "lucide-react";
import { sendEmailCode, verifyEmailCode } from "./auth";

export default function LoginForm({ busy, wait, message, onVerified }) {
  const [email, setEmail] = useState("");
  const [checking, setChecking] = useState(false);
  const [code, setCode] = useState("");
  const [notice, setNotice] = useState(message);
  const [error, setError] = useState("");
  const [resendAt, setResendAt] = useState(0);
  const [now, setNow] = useState(Date.now);
  const seconds = Math.max(0, Math.ceil((resendAt - now) / 1000));

  useEffect(() => {
    if (!resendAt) return;
    const timer = setInterval(() => {
      const time = Date.now();
      setNow(time);
      if (time >= resendAt) clearInterval(timer);
    }, 1000);
    return () => clearInterval(timer);
  }, [resendAt]);

  async function submit(verify) {
    if (busy) return;
    wait(true);
    setNotice("");
    setError("");
    const address = email.trim();
    try {
      if (verify) {
        onVerified(await verifyEmailCode(address, code));
        return;
      }
      await sendEmailCode(address);
      setEmail(address);
      setChecking(true);
      setCode("");
      const time = Date.now();
      setNow(time);
      setResendAt(time + 60000);
      if (checking) setNotice("Новый код отправлен. Введите код из последнего письма.");
    } catch (e) {
      if (e.status === 429 && !verify) {
        setChecking(true);
        setCode("");
        setResendAt(Date.now() + 60000);
        setNow(Date.now());
      }
      if (e.status === 401) setCode("");
      setError({
        400: verify ? "Введите шесть цифр из письма." : "Проверьте адрес почты.",
        401: "Код неверный или истёк. Проверьте письмо или запросите новый код.",
        403: "Доступ к аккаунту запрещён.",
        429: verify ? "Слишком много попыток. Подождите несколько минут и запросите новый код."
          : "Код уже запрашивали. Проверьте последнее письмо.",
      }[e.status] || "Не удалось связаться с сервером. Попробуйте ещё раз.");
    } finally {
      wait(false);
    }
  }

  return <form className="auth-form" onSubmit={event => {
    event.preventDefault();
    submit(checking);
  }}>
    <fieldset disabled={busy}>
      {checking ? <>
        <p className="otp-address">Введите код из письма на <strong>{email}</strong>. Код действует 5 минут.</p>
        <div>
          <label htmlFor="otp">Код подтверждения</label>
          <div className="input">
            <input id="otp" required autoFocus inputMode="numeric" autoComplete="one-time-code"
              pattern="[0-9]{6}" placeholder="000000" value={code}
              onChange={e => setCode(e.target.value.replace(/[^0-9]/g, "").slice(0, 6))} />
          </div>
        </div>
        <button className="primary" disabled={code.length !== 6}>Подтвердить <ArrowRight /></button>
        <button type="button" disabled={seconds > 0} onClick={() => submit(false)}>
          {seconds ? "Отправить снова через " + seconds + " с" : "Отправить код снова"}
        </button>
        <button type="button" onClick={() => {
          setChecking(false);
          setCode("");
          setError("");
          setNotice("");
        }}>Изменить почту</button>
      </> : <>
        <div>
          <label htmlFor="email">Электронная почта</label>
          <div className="input">
            <Mail />
            <input id="email" type="email" required maxLength={254} autoComplete="email"
              placeholder="you@example.com" value={email} onChange={e => setEmail(e.target.value)} />
          </div>
        </div>
        <button className="primary">{busy ? "Отправляем…" : "Получить код"} <ArrowRight /></button>
        <div className="auth-divider">или</div>
        <button type="button" className="secondary"
          onClick={() => location.assign("/oauth2/authorization/google")}>Продолжить с Google</button>
      </>}
      {error && <p role="alert">{error}</p>}
      {notice && <p role="status">{notice}</p>}
    </fieldset>
  </form>;
}
