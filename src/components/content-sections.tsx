import { ArrowDown, ArrowUpRight, CalendarDays, Check, CircleHelp, Clock3, Code2, Gamepad2, ExternalLink, MessageCircle, Radio, ShieldCheck, Sparkles, Users } from "lucide-react";
import Image from "next/image";
import { site } from "@/config/site";
import { socials, newsPosts, tiktokVideos } from "@/config/social";
import { CopyIpButton } from "@/components/copy-ip-button";

export function HeroSection() {
  return <section className="hero" id="home" aria-labelledby="hero-title">
    <div className="hero-art" aria-hidden="true" />
    <div className="hero-shade" aria-hidden="true" />
    <div className="hero-stars" aria-hidden="true" />
    <div className="hero-content container">
      <p className="hero-kicker"><span className="kicker-line" /> MINECRAFT JAVA SERVER <span className="kicker-year">— MOONLIT WINTER</span></p>
      <h1 id="hero-title">ТВОЙ МИР.<br /><span>ТВОИ ПРАВИЛА.</span></h1>
      <p className="hero-description">Открой для себя MoonEclips — мир Minecraft,<br className="desktop-break" /> где каждое приключение начинается с тебя.</p>
      <div className="hero-ip"><span className="ip-light" /><span>АДРЕС СЕРВЕРА</span><code>{site.ip}</code></div>
      <div className="hero-actions"><CopyIpButton /><a className="button button-glass" href="#join">Как присоединиться <ArrowDown size={16} /></a></div>
      <div className="hero-side-note"><span>01 / 09</span><span className="side-line" /><span>ЗИМНИЙ МИР · JAVA</span></div>
    </div>
    <div className="hero-bottom container"><span>ВХОДИ В МИР MOONECLIPS</span><span className="scroll-cue"><span /> ПРОКРУТИ ВНИЗ</span><span>MAKE THE NIGHT YOURS</span></div>
  </section>;
}

export function AboutSection() {
  return <section className="section about-section" id="about" aria-labelledby="about-title">
    <div className="container about-layout">
      <div className="about-intro"><span className="eyebrow">НЕ ПРОСТО АДРЕС</span><h2 id="about-title">Ночь — это<br />только <span className="text-violet">начало.</span></h2><p>MoonEclips — Minecraft-мир, который ждёт именно твою историю. Подключайся с Java Edition и отправляйся навстречу своему приключению.</p><a className="text-link" href="#join">Начать играть <ArrowUpRight size={15} /></a></div>
      <div className="about-specs" aria-label="Информация о сервере">
        <div className="spec-row"><span className="spec-icon"><Gamepad2 size={19} /></span><div><small>ИЗДАНИЕ</small><strong>{site.edition}</strong></div><span className="spec-detail">JAVA</span></div>
        <div className="spec-row"><span className="spec-icon"><Code2 size={19} /></span><div><small>ВЕРСИИ</small><strong>{site.versions}</strong></div><span className="spec-detail">SUPPORTED</span></div>
        <div className="spec-row"><span className="spec-icon"><Clock3 size={19} /></span><div><small>РЕЖИМ РАБОТЫ</small><strong>{site.uptime}</strong></div><span className="spec-detail">ЗАЯВЛЕНО</span></div>
        <div className="spec-row"><span className="spec-icon"><ShieldCheck size={19} /></span><div><small>СОЗДАТЕЛЬ И ПОДДЕРЖКА</small><strong>{site.creator}</strong></div><a className="spec-detail spec-contact" href={socials.admin.href} target="_blank" rel="noreferrer">Связаться <ArrowUpRight size={12} /></a></div>
        <div className="spec-address"><span>ПОДКЛЮЧЕНИЕ</span><code>{site.ip}</code><CopyIpButton compact /></div>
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
      <div className="join-top"><div><span className="eyebrow">ПЯТЬ ШАГОВ ДО ПРИКЛЮЧЕНИЯ</span><h2 id="join-title">До встречи<br /><span className="text-ice">в игре.</span></h2></div><div className="join-aside"><span className="join-server-icon"><Gamepad2 size={25} /></span><p>Сервер доступен<br />из Minecraft Java Edition</p></div></div>
      <div className="join-content">
        <ol className="join-steps">{steps.map((step, index) => <li key={step}><span className="step-number">0{index + 1}</span><span className="step-text">{step}</span><Check className="step-check" size={16} /></li>)}</ol>
        <div className="join-connect"><div className="join-connect-art" aria-hidden="true"><div className="pixel-sun" /><div className="pixel-mountain mountain-back" /><div className="pixel-mountain mountain-front" /><div className="pixel-water" /></div><div className="join-connect-copy"><span className="eyebrow">ГОТОВ К ПОДКЛЮЧЕНИЮ?</span><strong>{site.ip}</strong><CopyIpButton /></div></div>
      </div>
    </div>
  </section>;
}

export function NewsSection() {
  return <section className="section news-section" id="news" aria-labelledby="news-title">
    <div className="container">
      <div className="section-heading news-heading"><div><span className="eyebrow">СООБЩЕНИЯ И ОБНОВЛЕНИЯ</span><h2 id="news-title">С луны — <span className="text-violet">в ленту.</span></h2></div><a className="text-link" href={socials.channel.href} target="_blank" rel="noreferrer">Открыть канал <ArrowUpRight size={15} /></a></div>
      {newsPosts.length ? <div className="news-grid">{newsPosts.map((post, i) => <article className="news-card" key={`${post.url}-${i}`}>{post.image && <Image src={post.image} alt="" width={800} height={450} loading="lazy" unoptimized />}<div className="news-card-body">{post.date && <span className="news-date"><CalendarDays size={13} />{post.date}</span>}<h3>{post.title ?? "Публикация MoonEclips"}</h3><p>{post.text}</p><a href={post.url} target="_blank" rel="noreferrer">Читать в Telegram <ArrowUpRight size={14} /></a></div></article>)}</div> : <div className="news-empty"><div className="empty-orbit"><Radio size={24} /></div><div><span className="eyebrow">ЛЕНТА ПОКА ПУСТА</span><h3>Новых публикаций здесь пока нет.</h3><p>Мы не показываем вымышленные новости. Последние сообщения — в официальном Telegram-канале.</p></div><a className="button button-outline" href={socials.channel.href} target="_blank" rel="noreferrer">Перейти в канал <ArrowUpRight size={15} /></a></div>}
      <a className="telegram-banner" href={socials.channel.href} target="_blank" rel="noreferrer"><span className="telegram-banner-icon"><MessageCircle size={21} /></span><span><strong>MoonEclips в Telegram</strong><small>Новости и сообщения администрации</small></span><ArrowUpRight className="banner-arrow" size={18} /></a>
    </div>
  </section>;
}

export function MomentsSection() {
  return <section className="section moments-section" aria-labelledby="moments-title">
    <div className="container moments-layout"><div><span className="eyebrow">КОРОТКИЕ ИСТОРИИ</span><h2 id="moments-title">MOONECLIPS<br /><span className="text-ice">MOMENTS</span></h2><p>Короткие видео из мира MoonEclips — когда появятся официальные ролики, они будут здесь.</p></div>
      {tiktokVideos.length ? <div className="moments-grid">{tiktokVideos.map((video) => <a className="moment-video" key={video.id} href={video.url} target="_blank" rel="noreferrer"><iframe src={`https://www.tiktok.com/player/v1/${encodeURIComponent(video.id)}?music_info=0&description=0`} title={video.title} loading="lazy" allow="fullscreen" /><span>{video.title} <ExternalLink size={14} /></span></a>)}</div> : <div className="moments-empty"><Sparkles size={22} /><strong>Видео скоро появятся</strong><p>Профиль и ролики TikTok пока не предоставлены. Здесь будут только официальные ссылки.</p></div>}
    </div>
  </section>;
}

const communityItems = [
  { label: "Telegram-канал", detail: "Новости и объявления", href: socials.channel.href, icon: Radio, number: "01" },
  { label: "Telegram-чат", detail: "Общение сообщества", href: socials.chat.href, icon: Users, number: "02" },
  { label: "Администратор", detail: "Вопросы и покупки", href: socials.admin.href, icon: MessageCircle, number: "03" },
];

export function CommunitySection() {
  return <section className="section community-section" id="community" aria-labelledby="community-title">
    <div className="container"><div className="section-heading community-heading"><div><span className="eyebrow">МИР РЯДОМ</span><h2 id="community-title">Найди своё <span className="text-violet">место.</span></h2></div><p>Три официальные точки связи — выбирай, что тебе ближе.</p></div>
      <div className="community-list">{communityItems.map(({ label, detail, href, icon: Icon, number }) => <a className="community-row" href={href} key={label} target="_blank" rel="noreferrer"><span className="community-number">{number}</span><span className="community-icon"><Icon size={20} /></span><span className="community-title"><strong>{label}</strong><small>{detail}</small></span><span className="community-domain">t.me</span><span className="community-arrow"><ArrowUpRight size={18} /></span></a>)}</div>
    </div>
  </section>;
}

const questions = [
  ["Как подключиться к MoonEclips?", "Запусти Minecraft Java Edition, открой «Сетевая игра», добавь сервер и укажи адрес mooneclips.millida.host."],
  ["Какой IP сервера?", `Основной адрес сервера: ${site.ip}. Старый адрес не используйте как подтверждённый альтернативный IP.`],
  ["Какие версии поддерживаются?", `По информации администрации, поддерживаются версии ${site.versions}.`],
  ["Как приобрести привилегию?", "Выбери привилегию или кейс, укажи игровой ник — сайт откроет подготовленное сообщение администратору в Telegram. Покупки согласовываются вручную."],
  ["Как работает магазин?", "Автоматической оплаты на сайте нет. Свяжись с @Rustdsme в Telegram и согласуй покупку и оплату. Для оплаты указан Т-Банк: +7 978 468-55-26."],
  ["Как связаться с администрацией?", "Напиши создателю и технической поддержке @Rustdsme в Telegram."],
  ["Где следить за новостями?", "Официальный канал MoonEclips: t.me/moonEclipsr. Новостная лента сайта будет наполняться только опубликованными материалами."],
  ["Что делать, если сервер не отображается онлайн?", "Проверь адрес и поддерживаемую версию игры, затем обнови статус мониторинга. Если мониторинг сообщает «Нет данных», это означает сбой проверки, а не подтверждённое отключение сервера. По вопросам подключения напиши администратору."],
];

export function FaqSection() {
  return <section className="section faq-section" id="faq" aria-labelledby="faq-title"><div className="container faq-layout"><div className="faq-intro"><span className="eyebrow">БЫСТРЫЕ ОТВЕТЫ</span><h2 id="faq-title">Спрашивай<br /><span className="text-ice">смело.</span></h2><p>Не нашёл ответ? Напиши администрации напрямую.</p><a className="text-link" href={socials.admin.href} target="_blank" rel="noreferrer">Связаться с @Rustdsme <ArrowUpRight size={15} /></a></div><div className="faq-list">{questions.map(([question, answer], index) => <details className="faq-item" key={question}><summary><span className="faq-number">{String(index + 1).padStart(2, "0")}</span><span>{question}</span><span className="faq-plus" aria-hidden="true" /></summary><p>{answer}</p></details>)}</div></div></section>;
}

export function HowToBuySection() {
  return <section className="how-to-buy" id="how-to-buy" aria-labelledby="how-to-buy-title"><div className="container buy-process"><div className="buy-process-icon"><CircleHelp size={23} /></div><div className="buy-process-copy"><span className="eyebrow">БЕЗОПАСНАЯ ПОКУПКА</span><h2 id="how-to-buy-title">Как купить</h2><p>Выбери товар и укажи игровой ник. Мы откроем Telegram с готовым сообщением администратору. Все покупки согласуются вручную; сайт не принимает оплату.</p></div><div className="buy-process-steps"><span><b>01</b> Выбери товар</span><span><b>02</b> Укажи ник</span><span><b>03</b> Согласуй в Telegram</span><small>Т-Банк · {site.payment}</small></div></div></section>;
}

export function SiteFooter() {
  return <footer className="site-footer"><div className="container footer-main"><a className="brand" href="#home"><span className="brand-mark" aria-hidden="true"><svg viewBox="0 0 42 42"><path d="M27.5 5.7A16.3 16.3 0 1 0 36.2 28 13.9 13.9 0 0 1 27.5 5.7Z"/><path d="M29.2 8.1v7m-3.5-3.5h7"/></svg></span><span className="brand-name">MOON<span>ECLIPS</span></span></a><p>Твой мир. Твои правила.<br /><span>Make the night yours.</span></p><a className="footer-ip" href="#join">{site.ip} <ArrowUpRight size={14} /></a></div><div className="container footer-bottom"><span>© {new Date().getFullYear()} MOONECLIPS</span><span>MINECRAFT JAVA SERVER</span><a href={socials.channel.href} target="_blank" rel="noreferrer">TELEGRAM <ArrowUpRight size={12} /></a></div></footer>;
}
