export const site = {
  name: "MoonEclips",
  title: "MoonEclips — Minecraft Java Edition сервер",
  description:
    "MoonEclips — сервер Minecraft Java Edition. Адрес подключения: mooneclips.millida.host. Поддерживаемые версии: 1.12.1–26.2.",
  ip: "mooneclips.millida.host",
  edition: "Minecraft Java Edition",
  versions: "1.12.1–26.2",
  creator: "@Rustdsme",
  support: "@Rustdsme",
  payment: "+7 978 468-55-26",
  tagline: "MAKE THE NIGHT YOURS",
} as const;

export const navigation = [
  { label: "Главная", href: "#home" },
  { label: "О сервере", href: "#about" },
  { label: "Мониторинг", href: "#status" },
  { label: "Как играть", href: "#join" },
  { label: "Донат", href: "#donate" },
  { label: "Кейсы", href: "#cases" },
  { label: "Новости", href: "#news" },
  { label: "Сообщество", href: "#community" },
  { label: "FAQ", href: "#faq" },
] as const;
