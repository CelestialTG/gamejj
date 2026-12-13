"use client";

import { useEffect, useState } from "react";
import { ArrowUpRight, Menu, X } from "lucide-react";
import { navigation } from "@/config/site";
import { socials } from "@/config/social";

export function SiteHeader() {
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState("home");

  useEffect(() => {
    const observer = new IntersectionObserver((entries) => {
      const visible = entries.filter((entry) => entry.isIntersecting).sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
      if (visible) setActive(visible.target.id);
    }, { rootMargin: "-20% 0px -65% 0px", threshold: [0, 0.1, 0.3] });
    navigation.forEach(({ href }) => {
      const node = document.querySelector(href);
      if (node) observer.observe(node);
    });
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    document.body.classList.toggle("menu-open", open);
    return () => document.body.classList.remove("menu-open");
  }, [open]);

  return (
    <header className="site-header">
      <a className="brand" href="#home" onClick={() => setOpen(false)} aria-label="MoonEclips — главная">
        <span className="brand-mark" aria-hidden="true"><svg viewBox="0 0 42 42"><path d="M27.5 5.7A16.3 16.3 0 1 0 36.2 28 13.9 13.9 0 0 1 27.5 5.7Z"/><path d="M29.2 8.1v7m-3.5-3.5h7"/></svg></span>
        <span className="brand-name">MOON<span>ECLIPS</span></span>
      </a>

      <nav className={`main-nav ${open ? "is-open" : ""}`} aria-label="Основная навигация">
        {navigation.map((item) => {
          const id = item.href.slice(1);
          return <a key={item.href} href={item.href} className={active === id ? "active" : ""} onClick={() => setOpen(false)}>{item.label}</a>;
        })}
        <a className="mobile-nav-social" href={socials.channel.href} target="_blank" rel="noreferrer">Telegram <ArrowUpRight size={14} /></a>
      </nav>

      <div className="header-actions">
        <a className="header-telegram" href={socials.channel.href} target="_blank" rel="noreferrer">Telegram <ArrowUpRight size={14} /></a>
        <a className="button button-small button-primary" href="#join">Играть <span className="button-arrow">↗</span></a>
      </div>
      <button className="menu-toggle" type="button" aria-label={open ? "Закрыть меню" : "Открыть меню"} aria-expanded={open} onClick={() => setOpen((value) => !value)}>
        {open ? <X size={21} /> : <Menu size={21} />}
      </button>
    </header>
  );
}
