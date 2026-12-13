"use client";

import { useCallback, useState } from "react";
import { ArrowUpRight, Box, CircleDollarSign, Gem, Sparkles } from "lucide-react";
import { cases } from "@/config/donate";
import { PurchaseModal, type PurchaseItem } from "@/components/purchase-modal";

const caseIcons = [CircleDollarSign, Sparkles, Gem];

export function CaseSection() {
  const [selected, setSelected] = useState<PurchaseItem | null>(null);
  const close = useCallback(() => setSelected(null), []);
  return <section className="section cases-section" id="cases" aria-labelledby="cases-title">
    <div className="container">
      <div className="section-heading cases-heading"><div><span className="eyebrow">СЮРПРИЗ ВНУТРИ</span><h2 id="cases-title">Магические <span className="text-ice">кейсы</span></h2></div><p>Три вида кейсов. Содержимое и вероятности выпадения заранее не заявлены.</p></div>
      <div className="case-grid">{cases.map((item, index) => {
        const Icon = caseIcons[index];
        return <article className={`case-card case-${item.id}`} key={item.id} style={{ "--case": item.color } as React.CSSProperties}>
          <div className="case-art" aria-hidden="true"><span className="case-orbit orbit-one" /><span className="case-orbit orbit-two" /><span className="case-cube"><span /><Box size={34} strokeWidth={1.2} /></span><span className="case-glyph"><Icon size={18} /></span></div>
          <div className="case-copy"><span className="case-label">MOONECLIPS DROP</span><h3>{item.name}</h3><p>{item.description}</p><div className="case-bottom"><strong>{item.price}<small> ₽</small></strong><button type="button" onClick={() => setSelected({ name: `кейс «${item.name}»`, price: item.price })} aria-label={`Купить ${item.name} за ${item.price} рублей`}>Купить <ArrowUpRight size={15} /></button></div></div>
        </article>;
      })}</div>
      <p className="case-footnote">Покупка согласовывается с администратором. Информация о содержимом кейсов не предоставлена.</p>
    </div>
    <PurchaseModal item={selected} onClose={close} />
  </section>;
}
