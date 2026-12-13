"use client";

import { useCallback, useState } from "react";
import Image from "next/image";
import { ArrowUpRight } from "lucide-react";
import { cases } from "@/config/donate";
import { PurchaseModal, type PurchaseItem } from "@/components/purchase-modal";

export function CaseSection() {
  const [selected, setSelected] = useState<PurchaseItem | null>(null);
  const close = useCallback(() => setSelected(null), []);
  return <section className="section cases-section" id="cases" aria-labelledby="cases-title">
    <div className="container">
      <div className="section-heading cases-heading"><div><span className="eyebrow">Коллекция кейсов</span><h2 id="cases-title">Магические <span className="text-ice">кейсы</span></h2></div><p>Три вида кейсов. Содержимое и вероятности выпадения заранее не заявлены.</p></div>
      <div className="case-grid">{cases.map((item) => <article className={`case-card case-${item.id}`} key={item.id} style={{ "--case": item.color } as React.CSSProperties}>
        <div className="case-art" aria-hidden="true"><span className="case-orbit orbit-one" /><span className="case-orbit orbit-two" /><span className="case-cube"><span /><Image src={`/images/mcicons/${item.icon}.png`} alt="" width={64} height={64} unoptimized /></span></div>
        <div className="case-copy"><h3>{item.name}</h3><p>{item.description}</p><div className="case-bottom"><strong>{item.price}<small> ₽</small></strong><button type="button" onClick={() => setSelected({ name: `кейс «${item.name}»`, price: item.price })} aria-label={`Купить ${item.name} за ${item.price} рублей`}>Купить <ArrowUpRight size={15} /></button></div></div>
      </article>)}</div>
      <p className="case-footnote">Покупка согласовывается с администратором. Информация о содержимом кейсов не предоставлена.</p>
    </div>
    <PurchaseModal item={selected} onClose={close} />
  </section>;
}
