import type { MetadataRoute } from "next";
import { getPublicOrigin } from "@/lib/public-origin";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const origin = await getPublicOrigin();
  return [{ url: origin, lastModified: new Date(), changeFrequency: "weekly", priority: 1 }];
}
