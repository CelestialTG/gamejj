"use client";

import { useCallback, useState } from "react";
import { Check, Crown, Gem, Hexagon, Medal, Pickaxe, Shield, Sparkles } from "lucide-react";
import { privileges, type Privilege } from "@/config/donate";
import { PurchaseModal, type PurchaseItem } from "@/components/purchase-modal";

const rankIcons = [Shield, Medal, Crown, Gem, Sparkles, Hexagon];

export function StoreSection() {
  const [showAll, setShowAll] = useState(false);
  const [selected, setSelected] = useState<PurchaseItem | null>(null);
  const close = useCallback(() => setSelected(null), []);

  return <section className="section donate-section" id="donate" aria-labelledby="donate-title">
    <div className="container">
      <div className="section-heading donate-heading"><div><span className="eyebrow">ПОДДЕРЖКА ПРОЕКТА</span><h2 id="donate-title">Твой ранг.<br /><span className="text-violet">Твоя легенда.</span></h2></div><p>Каждый уровень включает возможности предыдущего. Выбери ранг и открой список — без лишнего шума.</p></div>
      <div className="store-toolbar"><span className="store-note"><Pickaxe size={15} /> Данные и цены предоставлены администрацией</span><div className="feature-switch" role="group" aria-label="Список возможностей"><button type="button" aria-pressed={!showAll} className={!showAll ? "selected" : ""} onClick={() => setShowAll(false)}>Новые</button><button type="button" aria-pressed={showAll} className={showAll ? "selected" : ""} onClick={() => setShowAll(true)}>Все возможности</button></div></div>
      <div className="rank-grid">{privileges.map((rank, index) => <RankCard key={rank.id} rank={rank} icon={rankIcons[index]} showAll={showAll} onBuy={() => setSelected({ name: `привилегию ${rank.name}`, price: rank.price })} />)}</div>
      <div className="purchase-hint"><span className="hint-spark"><Sparkles size={17} /></span><p>Покупка проходит через администратора в Telegram. <a href="#how-to-buy">Как это работает</a></p></div>
    </div>
    <PurchaseModal item={selected} onClose={close} />
  </section>;
}

function RankCard({ rank, icon: Icon, showAll, onBuy }: { rank: Privilege; icon: typeof Shield; showAll: boolean; onBuy: () => void }) {
  const list = showAll ? rank.features : rank.newFeatures;
  const collapsed = showAll && list.length > 5;
  const visible = collapsed ? list.slice(0, 5) : list;
  return <article className={`rank-card ${rank.featured ? "rank-featured" : ""}`} style={{ "--rank": rank.color } as React.CSSProperties}>
    {rank.featured && <span className="rank-flag">ВЫБОР ЛУНЫ</span>}
    <div className="rank-head"><span className="rank-icon"><Icon size={20} strokeWidth={1.7} /></span><span className="rank-count">0{privileges.findIndex((item) => item.id === rank.id) + 1} / 06</span></div>
    <h3>{rank.name}</h3>
    <p className="rank-subtitle">{rank.featured ? "Максимальный уровень" : "Привилегия MoonEclips"}</p>
    <div className="rank-price">{rank.price}<span> ₽</span><small> / единовременно</small></div>
    <div className="rank-divider" />
    <p className="feature-caption">{showAll ? "ВОЗМОЖНОСТИ РАНГА" : "НОВЫЕ НА ЭТОМ УРОВНЕ"}</p>
    <ul className="feature-list">{visible.map((feature) => <li key={feature}><span className="feature-check" aria-hidden="true"><Check size={12} /></span><span>{feature}</span></li>)}</ul>
    {collapsed && <details className="rank-details"><summary>Показать ещё {list.length - visible.length}</summary><ul className="feature-list details-list">{list.slice(5).map((feature) => <li key={feature}><span className="feature-check" aria-hidden="true"><Check size={12} /></span><span>{feature}</span></li>)}</ul></details>}
    <button className={`button rank-buy ${rank.featured ? "button-primary" : "button-outline"}`} type="button" onClick={onBuy}>Выбрать {rank.name}</button>
  </article>;
}
