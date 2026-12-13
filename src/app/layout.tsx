import type { Metadata, Viewport } from "next";
import "@fontsource-variable/manrope";
import "@fontsource/unbounded/400.css";
import "@fontsource/unbounded/500.css";
import "@fontsource/unbounded/600.css";
import "@fontsource/unbounded/700.css";
import "./globals.css";
import { site } from "@/config/site";
import { SiteHeader } from "@/components/site-header";

const publicSiteUrl = process.env.NEXT_PUBLIC_SITE_URL;
const metadataBase = publicSiteUrl ? new URL(publicSiteUrl) : undefined;

export const metadata: Metadata = {
  metadataBase,
  title: site.title,
  description: site.description,
  applicationName: site.name,
  openGraph: {
    title: site.title,
    description: site.description,
    siteName: site.name,
    locale: "ru_RU",
    type: "website",
    images: metadataBase ? [{ url: "/images/moonlit-winter.jpg", width: 1536, height: 1024, alt: "Фиолетовая луна над зимним Minecraft-миром MoonEclips" }] : undefined,
  },
  twitter: { card: metadataBase ? "summary_large_image" : "summary", title: site.title, description: site.description, images: metadataBase ? ["/images/moonlit-winter.jpg"] : undefined },
  robots: { index: true, follow: true },
  icons: { icon: "/favicon.svg", shortcut: "/favicon.svg" },
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: "#080714",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="ru"><body><SiteHeader />{children}</body></html>;
}
