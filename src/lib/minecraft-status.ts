import { z } from "zod";
import { site } from "@/config/site";

const statusSchema = z.object({
  online: z.boolean(),
  host: z.string().optional(),
  port: z.number().optional(),
  version: z.object({ name_clean: z.string().nullable().optional(), name: z.string().nullable().optional() }).nullable().optional(),
  players: z.object({ online: z.number().int().nonnegative().nullable().optional(), max: z.number().int().nonnegative().nullable().optional(), list: z.array(z.object({ name_clean: z.string().optional() })).optional() }).nullable().optional(),
  motd: z.object({ clean: z.union([z.string(), z.array(z.string())]).nullable().optional() }).nullable().optional(),
  icon: z.string().nullable().optional(),
  latency: z.number().nullable().optional(),
}).passthrough();

export type ServerStatus = {
  state: "online" | "offline" | "unknown";
  host: string;
  playersOnline: number | null;
  playersMax: number | null;
  version: string | null;
  latency: number | null;
  motd: string | null;
  icon: string | null;
  checkedAt: string | null;
  error?: string;
};

let cached: { value: ServerStatus; expiresAt: number } | null = null;
let inflight: Promise<ServerStatus> | null = null;
const CACHE_TTL = 30_000;
const FORCE_REFRESH_COOLDOWN = 15_000;
let lastForcedAt = 0;

export function normalizeMcstatusPayload(payload: unknown, checkedAt = new Date().toISOString()): ServerStatus {
  const parsed = statusSchema.safeParse(payload);
  if (!parsed.success) throw new Error("Status API returned an unexpected response");
  const data = parsed.data;
  const motd = Array.isArray(data.motd?.clean) ? data.motd.clean.join("\n") : data.motd?.clean;
  return {
    state: data.online ? "online" : "offline",
    host: site.ip,
    playersOnline: data.online ? data.players?.online ?? null : null,
    playersMax: data.online ? data.players?.max ?? null : null,
    version: data.online ? data.version?.name_clean ?? data.version?.name ?? null : null,
    latency: data.online ? data.latency ?? null : null,
    motd: data.online ? motd?.trim() || null : null,
    icon: data.online ? data.icon ?? null : null,
    checkedAt,
  };
}

export async function getServerStatus(force = false): Promise<ServerStatus> {
  if (cached && cached.expiresAt > Date.now()) {
    if (!force || Date.now() - lastForcedAt < FORCE_REFRESH_COOLDOWN) return cached.value;
  }
  if (inflight) return inflight;
  if (force) lastForcedAt = Date.now();

  inflight = (async () => {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 7_000);
    try {
      const response = await fetch(`https://api.mcstatus.io/v2/status/java/${encodeURIComponent(site.ip)}`, {
        signal: controller.signal,
        headers: { Accept: "application/json" },
        cache: "no-store",
      });
      if (!response.ok) throw new Error(`Status API returned ${response.status}`);
      const value = normalizeMcstatusPayload(await response.json());
      cached = { value, expiresAt: Date.now() + CACHE_TTL };
      return value;
    } catch (error) {
      const value: ServerStatus = {
        state: "unknown",
        host: site.ip,
        playersOnline: null,
        playersMax: null,
        version: null,
        latency: null,
        motd: null,
        icon: null,
        checkedAt: null,
        error: error instanceof Error && error.name === "AbortError" ? "Проверка превысила время ожидания." : "Не удалось получить ответ от сервиса мониторинга.",
      };
      cached = { value, expiresAt: Date.now() + 10_000 };
      return value;
    } finally {
      clearTimeout(timer);
      inflight = null;
    }
  })();
  return inflight;
}
