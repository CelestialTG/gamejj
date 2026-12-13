export type Privilege = {
  id: string;
  name: string;
  price: number;
  color: string;
  icon: string;
  features: string[];
  newFeatures: string[];
  featured?: boolean;
};

export const privileges: Privilege[] = [
  {
    id: "stone", name: "STONE", icon: "cobblestone", price: 49, color: "#a9a6b4",
    features: ["2 точки дома", "Аукцион: 7 слотов", "Скупщик: x1.25", "/workbench — виртуальный верстак", "Алиасы /wb, /craft"],
    newFeatures: ["2 точки дома", "Аукцион: 7 слотов", "Скупщик: x1.25", "/workbench — виртуальный верстак", "Алиасы /wb, /craft"],
  },
  {
    id: "silver", name: "SILVER", icon: "iron_ingot", price: 79, color: "#b8e6ff",
    features: ["3 точки дома", "Аукцион: 8 слотов", "Скупщик: x1.5", "/workbench — виртуальный верстак", "Алиасы /wb, /craft", "/ec — виртуальный эндер-сундук", "Алиас /enderchest"],
    newFeatures: ["3 точки дома", "Аукцион: 8 слотов", "Скупщик: x1.5", "/ec — виртуальный эндер-сундук", "Алиас /enderchest"],
  },
  {
    id: "gold", name: "GOLD", icon: "gold_ingot", price: 129, color: "#f4ce79",
    features: ["5 точек дома", "Аукцион: 9 слотов", "Скупщик: x1.75", "/workbench — виртуальный верстак", "Алиасы /wb, /craft", "/ec — виртуальный эндер-сундук", "Алиас /enderchest", "/feed — утоление голода", "/anvil — виртуальная наковальня"],
    newFeatures: ["5 точек дома", "Аукцион: 9 слотов", "Скупщик: x1.75", "/feed — утоление голода", "/anvil — виртуальная наковальня"],
  },
  {
    id: "diamond", name: "DIAMOND", icon: "diamond", price: 159, color: "#76d9f4",
    features: ["7 точек дома", "Аукцион: 10 слотов", "Скупщик: x2.5", "/workbench — виртуальный верстак", "Алиасы /wb, /craft", "/ec — виртуальный эндер-сундук", "Алиас /enderchest", "/feed — утоление голода", "/anvil — виртуальная наковальня", "/fly — полёт в мирных зонах, включая полёт с элитрами", "/heal — лечение и очистка, раз в 5 минут", "/fix (/repair) — починка, раз в 5 минут"],
    newFeatures: ["7 точек дома", "Аукцион: 10 слотов", "Скупщик: x2.5", "/fly — полёт в мирных зонах, включая полёт с элитрами", "/heal — лечение и очистка, раз в 5 минут", "/fix (/repair) — починка, раз в 5 минут"],
  },
  {
    id: "crystal", name: "CRYSTAL", icon: "amethyst_shard", price: 179, color: "#c5a6ff",
    features: ["10 точек дома", "Аукцион: 11 слотов", "Скупщик: x3.0", "/workbench — виртуальный верстак", "Алиасы /wb, /craft", "/ec — виртуальный эндер-сундук", "Алиас /enderchest", "/feed — утоление голода", "/anvil — виртуальная наковальня", "/fly — полёт в мирных зонах, включая полёт с элитрами", "/heal — ускоренное восстановление здоровья", "/fix — ускоренная починка, кулдаун 3 минуты"],
    newFeatures: ["10 точек дома", "Аукцион: 11 слотов", "Скупщик: x3.0", "/heal — ускоренное восстановление здоровья", "/fix — ускоренная починка, кулдаун 3 минуты"],
  },
  {
    id: "eclipse", name: "ECLIPSE", icon: "ender_eye", price: 249, color: "#bca6ff", featured: true,
    features: ["15 точек дома", "Аукцион: 12 слотов", "Скупщик: x4.0", "/workbench — виртуальный верстак", "Алиасы /wb, /craft", "/ec — виртуальный эндер-сундук", "Алиас /enderchest", "/feed — утоление голода", "/anvil — виртуальная наковальня", "/fly — полёт в мирных зонах, включая полёт с элитрами", "/heal — ускоренное восстановление здоровья", "/fix — починка без кулдауна", "/near — поиск игроков поблизости", "Обход кулдауна глобального чата"],
    newFeatures: ["15 точек дома", "Аукцион: 12 слотов", "Скупщик: x4.0", "/fix — починка без кулдауна", "/near — поиск игроков поблизости", "Обход кулдауна глобального чата"],
  },
];

export const cases = [
  { id: "coins", name: "Кейс с монетами", description: "Кейс с игровой валютой для приключения.", price: 35, color: "#f0c66e", icon: "gold_nugget" },
  { id: "eclipses", name: "Кейс с эклипсами", description: "Кейс с эклипсами.", price: 50, color: "#a78bfa", icon: "end_crystal" },
  { id: "donate", name: "Донат-кейс", description: "Кейс с шансом получения донат-привилегии.", price: 70, color: "#85dfff", icon: "totem_of_undying" },
] as const;
