"use client";

import { useCallback, useState } from "react";
import Image from "next/image";
import { Check, Pickaxe, Sparkles } from "lucide-react";
import { privileges, type Privilege } from "@/config/donate";
import { PurchaseModal, type PurchaseItem } from "@/components/purchase-modal";

export function StoreSection() {
  const [showAll, setShowAll] = useState(false);
  const [selected, setSelected] = useState<PurchaseItem | null>(null);
  const close = useCallback(() => setSelected(null), []);

  return <section className="section donate-section" id="donate" aria-labelledby="donate-title">
    <div className="container">
      <div className="section-heading donate-heading"><div><span className="eyebrow">Ранги сервера</span><h2 id="donate-title">Привилегии<br /><span className="text-violet">MoonEclips</span></h2></div><p>Каждый следующий ранг включает возможности предыдущих. Переключи список, чтобы увидеть только добавленные или все преимущества сразу.</p></div>
      <div className="store-toolbar"><span className="store-note"><Pickaxe size={15} /> Данные и цены предоставлены администрацией</span><div className="feature-switch" role="group" aria-label="Отображение возможностей"><button type="button" aria-pressed={!showAll} className={!showAll ? "selected" : ""} onClick={() => setShowAll(false)}>Только новые</button><button type="button" aria-pressed={showAll} className={showAll ? "selected" : ""} onClick={() => setShowAll(true)}>Все с предыдущими</button></div></div>
      <div className="rank-grid">{privileges.map((rank) => <RankCard key={rank.id} rank={rank} showAll={showAll} onBuy={() => setSelected({ name: `привилегию ${rank.name}`, price: rank.price })} />)}</div>
      <RankComparison />
      <div className="purchase-hint"><span className="hint-spark"><Sparkles size={17} /></span><p>Покупка согласуется вручную с администратором в Telegram. Сайт не принимает оплату. <a href="#how-to-buy">Как это работает</a></p></div>
    </div>
    <PurchaseModal item={selected} onClose={close} />
  </section>;
}

function rankMetric(rank: Privilege, match: string, mode: "value" | "prefix" = "value") {
  const feature = rank.features.find((item) => item.toLowerCase().includes(match));
  if (!feature) return "—";
  if (mode === "prefix") return feature.match(/^\d+/)?.[0] ?? "—";
  return feature.split(":").slice(1).join(":").trim() || "—";
}

function RankComparison() {
  return <details className="rank-comparison">
    <summary>Сравнить цену и основные лимиты</summary>
    <div className="rank-comparison-scroll" role="region" aria-label="Сравнение характеристик рангов; на узком экране таблицу можно прокручивать по горизонтали" tabIndex={0}>
      <table>
        <caption>Сравнение цен и основных лимитов рангов</caption>
        <thead><tr><th scope="col">Параметр</th>{privileges.map((rank) => <th scope="col" key={rank.id}>{rank.name}</th>)}</tr></thead>
        <tbody>
          <tr><th scope="row">Цена, ₽</th>{privileges.map((rank) => <td key={rank.id}>{rank.price}</td>)}</tr>
          <tr><th scope="row">Точки дома</th>{privileges.map((rank) => <td key={rank.id}>{rankMetric(rank, "точ", "prefix")}</td>)}</tr>
          <tr><th scope="row">Слоты аукциона</th>{privileges.map((rank) => <td key={rank.id}>{rankMetric(rank, "аукцион:")}</td>)}</tr>
          <tr><th scope="row">Скупщик</th>{privileges.map((rank) => <td key={rank.id}>{rankMetric(rank, "скупщик:")}</td>)}</tr>
        </tbody>
      </table>
    </div>
    <p>Следующие ранги включают возможности предыдущих; полный перечень доступен в карточках выше.</p>
  </details>;
}

function RankCard({ rank, showAll, onBuy }: { rank: Privilege; showAll: boolean; onBuy: () => void }) {
  const list = showAll ? rank.features : rank.newFeatures;
  const collapsed = showAll && list.length > 5;
  const visible = collapsed ? list.slice(0, 5) : list;
  return <article className={`rank-card ${rank.featured ? "rank-featured" : ""}`} style={{ "--rank": rank.color } as React.CSSProperties}>
    {rank.featured && <span className="rank-flag">Максимальный ранг</span>}
    <div className="rank-head"><span className="rank-icon"><Image src={`/images/mcicons/${rank.icon}.png`} alt="" width={48} height={48} unoptimized /></span></div>
    <h3>{rank.name}</h3>
    <p className="rank-subtitle">{rank.featured ? "Максимальный уровень" : "Привилегия MoonEclips"}</p>
    <div className="rank-price">{rank.price}<span> ₽</span><small> / единовременно</small></div>
    <div className="rank-divider" />
    <p className="feature-caption">{showAll ? "Все возможности" : "Новые на этом уровне"}</p>
    <ul className="feature-list">{visible.map((feature) => <li key={feature}><span className="feature-check" aria-hidden="true"><Check size={12} /></span><span>{feature}</span></li>)}</ul>
    {collapsed && <details className="rank-details"><summary>Показать ещё {list.length - visible.length}</summary><ul className="feature-list details-list">{list.slice(5).map((feature) => <li key={feature}><span className="feature-check" aria-hidden="true"><Check size={12} /></span><span>{feature}</span></li>)}</ul></details>}
    <button className={`button rank-buy ${rank.featured ? "button-primary" : "button-outline"}`} type="button" onClick={onBuy}>Выбрать {rank.name}</button>
  </article>;
}
