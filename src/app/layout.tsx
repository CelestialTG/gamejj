import type { Metadata, Viewport } from "next";
import "@fontsource-variable/ibm-plex-sans";
import "@fontsource/chakra-petch/400.css";
import "@fontsource/chakra-petch/500.css";
import "@fontsource/chakra-petch/600.css";
import "@fontsource/chakra-petch/700.css";
import "@fontsource/silkscreen/400.css";
import "./globals.css";
import { site } from "@/config/site";
import { SiteHeader } from "@/components/site-header";
import { Snowfall } from "@/components/snowfall";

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
    images: metadataBase ? [{ url: "/images/moonlit-winter-blue.jpg", width: 1365, height: 768, alt: "Заснеженный Minecraft-мир MoonEclips под голубой луной" }] : undefined,
  },
  twitter: { card: metadataBase ? "summary_large_image" : "summary", title: site.title, description: site.description, images: metadataBase ? ["/images/moonlit-winter-blue.jpg"] : undefined },
  robots: { index: true, follow: true },
  icons: { icon: "/images/mooneclips-mark.png", shortcut: "/images/mooneclips-mark.png" },
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: "#07121f",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="ru"><body><Snowfall /><SiteHeader />{children}</body></html>;
}
