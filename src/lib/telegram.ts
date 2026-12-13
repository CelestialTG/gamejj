import { socials } from "@/config/social";

export const TELEGRAM_REVALIDATE_SECONDS = 6 * 60 * 60;

export type TelegramPost = {
  title: string;
  text: string;
  date?: string;
  url: string;
  image?: string;
};

type TelegramFeed = { posts: TelegramPost[]; available: boolean };

// Latest channel entries captured as a graceful fallback; live Telegram data replaces these when available.
const BACKUP_POSTS: TelegramPost[] = [
  {
    title: "Нам важно ваше мнение!",
    text: "Хотим узнать ваше мнение о сервере MoonEclips: что вам не нравится, почему вы перестали заходить, чего не хватает и какие изменения вы хотели бы увидеть. Предложения и проблемы можно отправить в поддержку.",
    date: "8 дек.",
    url: "https://t.me/moonEclipsr/99",
  },
  {
    title: "MOONECLIPS — НОВАЯ ЭПОХА",
    text: "Команда объявила о смене направления: вместо анархии проект переходит к VANILLA++. В публикации рассказали о планах на обновление, новые механики и дальнейшее развитие сервера.",
    date: "6 дек.",
    url: "https://t.me/moonEclipsr/97",
  },
  {
    title: "Вы хотите ванильный сервер?",
    text: "В итогах опроса: 60% проголосовали «Да», 40% — «Нет» (5 голосов).",
    date: "6 дек.",
    url: "https://t.me/moonEclipsr/95",
  },
];

function fallbackFeed(): TelegramFeed {
  return { posts: BACKUP_POSTS, available: false };
}

function decodeHtml(value: string) {
  const namedEntities: Record<string, string> = {
    amp: "&",
    apos: "'",
    gt: ">",
    lt: "<",
    nbsp: " ",
    quot: '"',
    laquo: "«",
    raquo: "»",
    ndash: "–",
    mdash: "—",
    hellip: "…",
    rsquo: "’",
    lsquo: "‘",
    rdquo: "”",
    ldquo: "“",
  };

  return value.replace(/&(#x[\da-f]+|#\d+|[a-z]+);/gi, (entity, name: string) => {
    if (name[0] === "#") {
      const codePoint = name[1]?.toLowerCase() === "x"
        ? Number.parseInt(name.slice(2), 16)
        : Number.parseInt(name.slice(1), 10);
      return Number.isFinite(codePoint) && codePoint > 0 && codePoint <= 0x10ffff
        ? String.fromCodePoint(codePoint)
        : entity;
    }
    return namedEntities[name.toLowerCase()] ?? entity;
  });
}

function plainText(html: string) {
  return decodeHtml(
    html
      .replace(/<(script|style)\b[^>]*>[\s\S]*?<\/\1>/gi, "")
      .replace(/<br\s*\/?\s*>/gi, "\n")
      .replace(/<\/(?:p|div|li|blockquote)\s*>/gi, "\n")
      .replace(/<[^>]*>/g, ""),
  )
    .replace(/\r/g, "")
    .replace(/[\t\f\v ]+\n/g, "\n")
    .replace(/\n[\t ]+/g, "\n")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

function postImage(block: string) {
  const match = block.match(/background-image:\s*url\((?:&quot;|["']?)(https:\/\/[^)'"\s]+)(?:&quot;|["']?)\)/i);
  if (!match) return undefined;

  try {
    const image = new URL(match[1]);
    return image.hostname.endsWith(".telesco.pe") ? image.href : undefined;
  } catch {
    return undefined;
  }
}

function formatDate(rawDate?: string) {
  if (!rawDate) return undefined;
  const date = new Date(rawDate);
  if (Number.isNaN(date.getTime())) return undefined;

  return new Intl.DateTimeFormat("ru-RU", {
    day: "numeric",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "Europe/Warsaw",
  }).format(date);
}

export function parseTelegramPosts(html: string, username: string): TelegramPost[] {
  const starts = [...html.matchAll(/<div class="tgme_widget_message_wrap\b/gi)].map((match) => match.index ?? -1);
  const posts: TelegramPost[] = [];
  const safeUsername = username.replace(/[^a-z\d_]/gi, "");

  for (let index = 0; index < starts.length; index += 1) {
    const block = html.slice(starts[index], starts[index + 1] ?? html.length);
    const postId = block.match(/\bdata-post="([a-z\d_]+)\/(\d+)"/i);
    const message = block.match(/<div\b[^>]*class="[^"]*\btgme_widget_message_text\b[^"]*"[^>]*>([\s\S]*?)<\/div>/i);
    if (!postId || postId[1].toLowerCase() !== safeUsername.toLowerCase() || !message) continue;

    const text = plainText(message[1]);
    if (!text) continue;

    const lines = text.split("\n");
    const firstLineIndex = lines.findIndex((line) => line.trim().length > 0);
    const firstLine = lines[firstLineIndex] ?? "Публикация MoonEclips";
    const title = firstLine.replace(/\s+/g, " ").slice(0, 90);
    const body = lines.slice(firstLineIndex + 1).join("\n").trim();
    const time = block.match(/<time\b[^>]*\bdatetime="([^"]+)"/i)?.[1];
    posts.push({
      title,
      text: body.slice(0, 640),
      date: formatDate(time),
      url: `https://t.me/${safeUsername}/${postId[2]}`,
      image: postImage(block),
    });
  }

  return posts
    .sort((a, b) => Number(b.url.split("/").pop()) - Number(a.url.split("/").pop()))
    .slice(0, 3);
}

export async function getTelegramFeed(): Promise<TelegramFeed> {
  let username: string;
  try {
    username = new URL(socials.channel.href).pathname.split("/").filter(Boolean)[0] ?? "";
  } catch {
    return fallbackFeed();
  }

  if (!/^[a-z\d_]+$/i.test(username)) return fallbackFeed();

  try {
    const response = await fetch(`https://t.me/s/${username}`, {
      headers: { "accept-language": "ru-RU,ru;q=0.9,en;q=0.7" },
      next: { revalidate: TELEGRAM_REVALIDATE_SECONDS },
      signal: AbortSignal.timeout(8_000),
    });
    if (!response.ok) return fallbackFeed();

    const html = await response.text();
    const posts = parseTelegramPosts(html, username);
    return posts.length ? { posts, available: true } : fallbackFeed();
  } catch {
    return fallbackFeed();
  }
}
