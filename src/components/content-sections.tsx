import { ArrowDown, ArrowUpRight, CalendarDays, Check, CircleHelp, Code2, Gamepad2, TreePine, ExternalLink, MessageCircle, Radio, ShieldCheck, Snowflake, Users } from "lucide-react";
import Image from "next/image";
import { site } from "@/config/site";
import { socials, tiktokVideos } from "@/config/social";
import { getTelegramFeed } from "@/lib/telegram";
import { CopyIpButton } from "@/components/copy-ip-button";

export function HeroSection() {
  return <section className="hero" id="home" aria-labelledby="hero-title">
    <div className="hero-art" aria-hidden="true" />
    <div className="hero-shade" aria-hidden="true" />
    <div className="hero-stars" aria-hidden="true" />
    <div className="hero-content container">
      <p className="hero-kicker"><span className="kicker-line" /> MINECRAFT JAVA SERVER <span className="kicker-year">— MOONLIT WINTER</span></p>
      <h1 id="hero-title">ТВОЙ МИР.<br /><span>ТВОИ ПРАВИЛА.</span></h1>
      <p className="hero-description">Сервер Minecraft Java Edition. Подключайся<br className="desktop-break" /> по адресу ниже и играй.</p>
      <div className="hero-ip"><Snowflake className="ip-snowflake" size={14} aria-hidden="true" /><span>Адрес сервера</span><code>{site.ip}</code></div>
      <div className="hero-actions"><CopyIpButton /><a className="button button-glass" href="#join">Как присоединиться <ArrowDown size={16} /></a></div>
    </div>
    <div className="hero-bottom container"><span className="scroll-cue"><span /> Прокрути вниз</span></div>
  </section>;
}

export function AboutSection() {
  return <section className="section about-section" id="about" aria-labelledby="about-title">
    <div className="container about-layout">
      <div className="about-intro"><h2 id="about-title">Ночь — это<br />только <span className="text-violet">начало.</span></h2><p>Сервер Minecraft Java Edition. Подключайся по адресу {site.ip} и играй.</p><a className="text-link" href="#join">Начать играть <ArrowUpRight size={15} /></a></div>
      <div className="about-specs" aria-label="Информация о сервере">
        <div className="spec-row"><span className="spec-icon"><Gamepad2 size={19} /></span><div><small>Издание</small><strong>{site.edition}</strong></div></div>
        <div className="spec-row"><span className="spec-icon"><Code2 size={19} /></span><div><small>Версии</small><strong>{site.versions}</strong></div></div>
        <div className="spec-row"><span className="spec-icon"><ShieldCheck size={19} /></span><div><small>Создатель и поддержка</small><strong>{site.creator}</strong></div><a className="spec-detail spec-contact" href={socials.admin.href} target="_blank" rel="noreferrer">Связаться <ArrowUpRight size={12} /></a></div>
        <div className="spec-address"><span>Подключение</span><code>{site.ip}</code><CopyIpButton compact /></div>
      </div>
    </div>
  </section>;
}

const steps = [
  "Запусти Minecraft Java Edition.",
  "Открой раздел «Сетевая игра».",
  "Нажми «Добавить сервер».",
  "Введи адрес mooneclips.millida.host.",
  "Сохрани сервер и подключайся.",
];

export function JoinSection() {
  return <section className="section join-section" id="join" aria-labelledby="join-title">
    <div className="container">
      <div className="join-top"><div><span className="eyebrow">Инструкция для Minecraft Java</span><h2 id="join-title">До встречи<br /><span className="text-ice">в игре.</span></h2></div><div className="join-aside"><span className="join-server-icon"><TreePine size={25} /></span><p>Подключение<br />из Minecraft Java Edition</p></div></div>
      <div className="join-content">
        <ol className="join-steps">{steps.map((step, index) => <li key={step}><span className="step-number">0{index + 1}</span><span className="step-text">{step}</span><Check className="step-check" size={16} /></li>)}</ol>
        <div className="join-connect"><div className="join-connect-art" aria-hidden="true"><Image src="/images/moonlit-connect-scene.jpg" alt="" fill sizes="(max-width: 900px) 100vw, 42vw" /></div><div className="join-connect-copy"><span className="eyebrow">Готов подключиться?</span><strong>{site.ip}</strong><CopyIpButton /></div></div>
      </div>
    </div>
  </section>;
}

export async function NewsSection() {
  const { posts, available } = await getTelegramFeed();

  return <section className="section news-section" id="news" aria-labelledby="news-title">
    <div className="container">
      <div className="section-heading news-heading"><div><span className="eyebrow">Сообщество</span><h2 id="news-title">Новости</h2><p className="news-refresh">Публикации из Telegram · обновление каждые 6 часов</p></div><a className="text-link" href={socials.channel.href} target="_blank" rel="noreferrer">Telegram <ArrowUpRight size={15} /></a></div>
      {posts.length > 0 && !available && <p className="news-sync-notice" role="status">Не удалось обновить ленту; показаны сохранённые публикации.</p>}
      {posts.length ? <div className="news-grid">{posts.map((post) => <article className="news-card" key={post.url}>{post.image && <Image src={post.image} alt="" width={800} height={450} loading="lazy" unoptimized />}<div className="news-card-body">{post.date && <span className="news-date"><CalendarDays size={13} />{post.date}</span>}<h3>{post.title}</h3>{post.text && <p>{post.text}</p>}<a href={post.url} target="_blank" rel="noreferrer">Открыть пост <ArrowUpRight size={14} /></a></div></article>)}</div> : <div className="news-empty"><div className="empty-orbit"><Radio size={24} /></div><div><h3>{available ? "В канале пока нет публикаций" : "Лента временно недоступна"}</h3><p><a href={socials.channel.href} target="_blank" rel="noreferrer">Открыть Telegram-канал <ArrowUpRight size={13} /></a></p></div></div>}
    </div>
  </section>;
}

export function MomentsSection() {
  if (!tiktokVideos.length) return null;
  return <section className="section moments-section" aria-labelledby="moments-title">
    <div className="container moments-layout"><div><span className="eyebrow">TikTok</span><h2 id="moments-title">MOONECLIPS<br /><span className="text-ice">MOMENTS</span></h2></div>
      <div className="moments-grid">{tiktokVideos.map((video) => <a className="moment-video" key={video.id} href={video.url} target="_blank" rel="noreferrer"><iframe src={`https://www.tiktok.com/player/v1/${encodeURIComponent(video.id)}?music_info=0&description=0`} title={video.title} loading="lazy" allow="fullscreen" /><span>{video.title} <ExternalLink size={14} /></span></a>)}</div>
    </div>
  </section>;
}

const communityItems = [
  { label: "Telegram-канал", detail: "Новости и объявления", href: socials.channel.href, icon: Radio },
  { label: "Telegram-чат", detail: "Общение сообщества", href: socials.chat.href, icon: Users },
  { label: "Администратор", detail: "Вопросы и покупки", href: socials.admin.href, icon: MessageCircle },
];

export function CommunitySection() {
  return <section className="section community-section" id="community" aria-labelledby="community-title">
    <div className="container"><div className="section-heading community-heading"><div><span className="eyebrow">На связи</span><h2 id="community-title">Найди своё <span className="text-violet">место.</span></h2></div><p>Новости, общение и помощь — в Telegram.</p></div>
      <div className="community-list">{communityItems.map(({ label, detail, href, icon: Icon }) => <a className="community-row" href={href} key={label} target="_blank" rel="noreferrer"><span className="community-icon"><Icon size={20} /></span><span className="community-title"><strong>{label}</strong><small>{detail}</small></span><span className="community-domain">t.me</span><span className="community-arrow"><ArrowUpRight size={18} /></span></a>)}</div>
    </div>
  </section>;
}

const questions = [
  ["Как подключиться к MoonEclips?", "Запусти Minecraft Java Edition, открой «Сетевая игра» и добавь сервер."],
  ["Какой IP сервера?", `Подключайся по адресу ${site.ip}.`],
  ["Какие версии поддерживаются?", `Minecraft Java Edition ${site.versions}.`],
  ["Как купить привилегию или кейс?", "Выбери товар, укажи игровой ник и отправь заявку в Telegram."],
  ["Как связаться с администрацией?", "Напиши @Rustdsme в Telegram."],
  ["Где следить за новостями?", "В Telegram-канале MoonEclips."],
  ["Что делать, если не удаётся подключиться?", "Проверь IP и версию игры. Если проблема останется, напиши @Rustdsme."],
];

export function FaqSection() {
  return <section className="section faq-section" id="faq" aria-labelledby="faq-title"><div className="container faq-layout"><div className="faq-intro"><h2 id="faq-title">Спрашивай<br /><span className="text-ice">смело.</span></h2><p>Не нашёл ответ? Напиши администрации напрямую.</p><a className="text-link" href={socials.admin.href} target="_blank" rel="noreferrer">Связаться с @Rustdsme <ArrowUpRight size={15} /></a></div><div className="faq-list">{questions.map(([question, answer]) => <details className="faq-item" key={question}><summary><span>{question}</span><span className="faq-plus" aria-hidden="true" /></summary><p>{answer}</p></details>)}</div></div></section>;
}

export function HowToBuySection() {
  return <section className="how-to-buy" id="how-to-buy" aria-labelledby="how-to-buy-title"><div className="container buy-process"><div className="buy-process-icon"><CircleHelp size={23} /></div><div className="buy-process-copy"><h2 id="how-to-buy-title">Как купить</h2><p>Заявка откроется в Telegram. Оплата — после согласования с администратором.</p></div><div className="buy-process-steps"><span><b>01</b> Выбери товар</span><span><b>02</b> Укажи ник</span><span><b>03</b> Согласуй в Telegram</span><small>Т-Банк · {site.payment}</small></div></div></section>;
}

export function SiteFooter() {
  return <footer className="site-footer"><div className="container footer-main"><a className="brand" href="#home"><span className="brand-mark" aria-hidden="true"><Image src="/images/mooneclips-mark.png" alt="" width={35} height={35} /></span><span className="brand-name">MOON<span>ECLIPS</span></span></a><p>Твой мир. Твои правила.<br /><span>Make the night yours.</span></p><a className="footer-ip" href="#join">{site.ip} <ArrowUpRight size={14} /></a></div><div className="container footer-bottom"><span>© {new Date().getFullYear()} MOONECLIPS</span><span>Неофициальный Minecraft-проект · <a href="/images/mcicons/ASSET-NOTICE.md" target="_blank" rel="noreferrer">иконки и права</a></span><a href={socials.channel.href} target="_blank" rel="noreferrer">TELEGRAM <ArrowUpRight size={12} /></a></div></footer>;
}
