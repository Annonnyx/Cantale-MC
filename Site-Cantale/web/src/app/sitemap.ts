import type { MetadataRoute } from "next";
import { PUBLIC_ITEMS } from "@/lib/items-data";
import { kingdomPath, SITE_URL } from "@/lib/site-seo";
import { getAllArticles, getArticleHref, WIKI_CATEGORIES } from "@/lib/wiki-content";
import { listFactions } from "@/server/repo/factions";

type ChangeFrequency = MetadataRoute.Sitemap[number]["changeFrequency"];

function entry(path: string, changeFrequency: ChangeFrequency, priority: number) {
  return { url: `${SITE_URL}${path}`, lastModified: new Date(), changeFrequency, priority };
}

/**
 * Sitemap des routes publiques S1. /design (noindex), /connexion et /admin
 * restent hors du plan. Les fiches royaume sont ajoutées si le registre répond.
 */
export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const kingdoms = await listFactions("members", 500).catch(() => []);

  return [
    entry("/", "weekly", 1),
    entry("/a-propos", "weekly", 0.9),
    entry("/wiki", "weekly", 0.8),
    entry("/royaumes", "daily", 0.8),
    entry("/classements", "daily", 0.7),
    entry("/stats", "hourly", 0.7),
    entry("/discord", "hourly", 0.7),
    entry("/carte", "hourly", 0.7),
    entry("/chat", "hourly", 0.7),
    entry("/vote", "weekly", 0.7),
    entry("/saison", "daily", 0.6),
    entry("/actualites", "daily", 0.6),
    entry("/boutique", "weekly", 0.6),
    entry("/reglement", "monthly", 0.6),
    entry("/mentions-legales", "yearly", 0.3),
    entry("/confidentialite", "yearly", 0.3),
    entry("/cookies", "yearly", 0.3),
    entry("/recrutement", "monthly", 0.6),
    entry("/partenariats", "monthly", 0.5),
    entry("/newsletter", "monthly", 0.4),
    ...WIKI_CATEGORIES.map((category) =>
      category.slug === "items"
        ? entry("/wiki/items", "weekly", 0.8)
        : entry(`/wiki/${category.slug}`, "monthly", 0.6),
    ),
    ...getAllArticles().map((ref) => entry(getArticleHref(ref), "monthly", 0.7)),
    ...PUBLIC_ITEMS.map((item) => entry(`/items/${item.slug}`, "monthly", 0.7)),
    ...kingdoms.map((kingdom) => entry(kingdomPath(kingdom.name), "daily", 0.5)),
  ];
}
