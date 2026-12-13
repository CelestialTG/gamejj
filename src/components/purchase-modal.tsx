"use client";

import { FormEvent, useEffect, useRef, useState } from "react";
import { AnimatePresence, motion } from "motion/react";
import { ArrowUpRight, Copy, X } from "lucide-react";
import { socials } from "@/config/social";
import { site } from "@/config/site";

export type PurchaseItem = { name: string; price: number };

export function PurchaseModal({ item, onClose }: { item: PurchaseItem | null; onClose: () => void }) {
  const [nickname, setNickname] = useState("");
  const [error, setError] = useState("");
  const inputRef = useRef<HTMLInputElement>(null);
  const previousFocus = useRef<HTMLElement | null>(null);

  useEffect(() => {
    if (!item) return;
    previousFocus.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    inputRef.current?.focus();
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose();
      if (event.key === "Tab") {
        const focusable = Array.from(document.querySelectorAll<HTMLElement>(".purchase-dialog button:not([disabled]), .purchase-dialog input:not([disabled]), .purchase-dialog a[href]"));
        const first = focusable[0];
        const last = focusable.at(-1);
        if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last?.focus(); }
        else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first?.focus(); }
      }
    };
    document.addEventListener("keydown", onKey);
    document.body.classList.add("modal-open");
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.classList.remove("modal-open");
      previousFocus.current?.focus();
      setNickname("");
      setError("");
    };
  }, [item, onClose]);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const cleanName = nickname.trim();
    if (!/^[A-Za-z0-9_]{3,16}$/.test(cleanName)) {
      setError("Введите игровой ник из 3–16 латинских букв, цифр или знаков _.");
      inputRef.current?.focus();
      return;
    }
    const message = `Здравствуйте! Хочу купить ${item?.name} за ${item?.price} ₽. Мой игровой ник: ${cleanName}.`;
    const url = `${socials.purchase}?text=${encodeURIComponent(message)}`;
    window.open(url, "_blank", "noopener,noreferrer");
    onClose();
  }

  return <AnimatePresence>
    {item && <motion.div className="modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
      <motion.section className="purchase-dialog" role="dialog" aria-modal="true" aria-labelledby="purchase-title" initial={{ opacity: 0, y: 20, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: 12, scale: 0.98 }} transition={{ duration: 0.22, ease: "easeOut" }}>
        <button className="dialog-close" type="button" aria-label="Закрыть окно" onClick={onClose}><X size={19} /></button>
        <span className="dialog-kicker"><span className="status-dot" /> Покупка через администратора</span>
        <h2 id="purchase-title">{item.name}</h2>
        <p className="dialog-price">{item.price} <span>₽</span></p>
        <p className="dialog-copy">Оставь игровой ник — подготовим сообщение для Telegram. Оплата согласовывается вручную, сайт не принимает платежи.</p>
        <form onSubmit={submit} noValidate>
          <label htmlFor="player-name">Игровой ник</label>
          <input ref={inputRef} id="player-name" name="nickname" autoComplete="off" value={nickname} onChange={(event) => { setNickname(event.target.value); setError(""); }} placeholder="Например, Alex_42" maxLength={16} aria-invalid={Boolean(error)} aria-describedby={error ? "nickname-error" : "nickname-hint"} />
          {error ? <p className="field-error" id="nickname-error">{error}</p> : <p className="field-hint" id="nickname-hint">3–16 символов: латинские буквы, цифры и _</p>}
          <button className="button button-primary dialog-submit" type="submit">Продолжить в Telegram <ArrowUpRight size={16} /></button>
        </form>
        <div className="payment-note"><span><Copy size={14} /> Оплата после согласования</span><span>Т-Банк · {site.payment}</span></div>
      </motion.section>
    </motion.div>}
  </AnimatePresence>;
}
