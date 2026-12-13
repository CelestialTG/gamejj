"use client";

import { useCallback, useEffect, useState } from "react";
import Image from "next/image";
import { Activity, Clock3, CloudOff, Gamepad2, Gauge, RefreshCw, Users, Wifi, WifiOff } from "lucide-react";
import type { ServerStatus } from "@/lib/minecraft-status";
import { site } from "@/config/site";
import { CopyIpButton } from "@/components/copy-ip-button";

type LoadState = "checking" | "ready";

function since(iso: string | null) {
  if (!iso) return "Пока нет успешной проверки";
  return new Intl.DateTimeFormat("ru-RU", { hour: "2-digit", minute: "2-digit", second: "2-digit" }).format(new Date(iso));
}

export function ServerMonitor() {
  const [data, setData] = useState<ServerStatus | null>(null);
  const [lastAttemptAt, setLastAttemptAt] = useState<string | null>(null);
  const [lastSuccessAt, setLastSuccessAt] = useState<string | null>(null);
  const [load, setLoad] = useState<LoadState>("checking");
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  const refresh = useCallback(async (manual = false) => {
    const requestedAt = new Date().toISOString();
    setLastAttemptAt(requestedAt);
    if (manual) setRefreshing(true);
    try {
      const response = await fetch(manual ? "/api/server-status?refresh=1" : "/api/server-status", { cache: "no-store" });
      if (!response.ok) throw new Error("Ответ мониторинга недоступен.");
      const next = await response.json() as ServerStatus;
      setData(next);
      setLastAttemptAt(next.checkedAt ?? requestedAt);
      if (next.state !== "unknown" && next.checkedAt) setLastSuccessAt(next.checkedAt);
      setError(next.state === "unknown" ? next.error ?? "Статус временно не определён." : "");
    } catch {
      setError("Сервис мониторинга временно не отвечает. Это не подтверждает отключение игрового сервера.");
      setData((current) => current ? { ...current, state: "unknown", playersOnline: null, playersMax: null, version: null, latency: null, motd: null } : null);
    } finally {
      setLoad("ready");
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    const initial = window.setTimeout(() => void refresh(), 0);
    const timer = window.setInterval(() => void refresh(), 45_000);
    return () => { window.clearTimeout(initial); window.clearInterval(timer); };
  }, [refresh]);

  const state = load === "checking" ? "checking" : data?.state ?? "unknown";
  const stateLabel = state === "online" ? "Сервер онлайн" : state === "offline" ? "Сервер офлайн" : state === "checking" ? "Проверяем связь" : "Нет данных";
  const stateIcon = state === "online" ? <Wifi size={17} /> : state === "offline" ? <WifiOff size={17} /> : state === "checking" ? <RefreshCw size={17} className="spin" /> : <CloudOff size={17} />;

  return <section className="section status-section" id="status" aria-labelledby="status-title">
    <div className="container">
      <div className="section-heading status-heading">
        <div><span className="eyebrow">Проверка сервера</span><h2 id="status-title">Серверный <span className="text-ice">радар</span></h2></div>
        <p>Данные запрашиваются у Minecraft Status API. Автообновление каждые 45 секунд.</p>
      </div>
      <div className="monitor-shell">
        <div className="monitor-topline"><div className="monitor-brand"><span className="monitor-mark">{data?.icon ? <Image src={data.icon} alt="" width={28} height={28} unoptimized /> : <Activity size={17} />}</span><div><strong>SERVER STATUS</strong><span>JAVA EDITION · {site.ip}</span></div></div>
          <button className="icon-button refresh-button" type="button" onClick={() => void refresh(true)} disabled={refreshing} aria-label="Обновить статус сервера" title="Обновить статус"><RefreshCw size={17} className={refreshing ? "spin" : ""} /><span>Обновить</span></button>
        </div>
        <div className="monitor-main">
          <div className={`status-state state-${state}`} aria-live="polite"><span className="state-indicator">{stateIcon}</span><div><strong>{stateLabel}</strong><span>{state === "online" ? "Подключение отвечает" : state === "offline" ? "API подтвердил недоступность" : state === "checking" ? "Получаем свежие данные" : "Не удалось подтвердить состояние"}</span></div></div>
          <div className="monitor-stats">
            <div className="monitor-stat"><Users size={17} /><span>Игроки</span><strong>{data?.playersOnline == null ? "—" : <>{data.playersOnline}<small> / {data.playersMax ?? "—"}</small></>}</strong></div>
            <div className="monitor-stat"><Gamepad2 size={17} /><span>Версия</span><strong className="stat-text">{data?.version ?? "—"}</strong></div>
            <div className="monitor-stat"><Gauge size={17} /><span>Отклик</span><strong>{data?.latency == null ? "—" : <>{Math.round(data.latency)}<small> мс</small></>}</strong></div>
          </div>
        </div>
        <div className="monitor-bottom"><div className="monitor-timestamps"><span><Clock3 size={14} /> {state === "unknown" ? "Последняя попытка:" : "Последняя проверка:"} {load === "checking" ? "проверяем…" : since(lastAttemptAt)}</span>{state === "unknown" && lastSuccessAt && <span>Последний подтверждённый ответ: {since(lastSuccessAt)}</span>}</div><CopyIpButton compact /></div>
        {data?.motd && <div className="server-motd"><span>Сообщение сервера</span><p>{data.motd}</p></div>}
        {error && <p className="monitor-message" role="status">{error}</p>}
      </div>
      <p className="status-footnote">Статус «Нет данных» означает, что мониторинг не получил ответ; он не равен подтверждённому офлайн-статусу сервера.</p>
    </div>
  </section>;
}
