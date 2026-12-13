import type { MetadataRoute } from "next";
import { getPublicOrigin } from "@/lib/public-origin";

export default async function robots(): Promise<MetadataRoute.Robots> {
  const origin = await getPublicOrigin();
  return { rules: { userAgent: "*", allow: "/" }, sitemap: `${origin}/sitemap.xml` };
}
