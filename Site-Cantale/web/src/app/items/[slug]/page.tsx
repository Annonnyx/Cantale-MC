import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  getItemBySlug,
  PUBLIC_ITEMS,
  CATEGORY_LABELS,
  RARITY_LABELS,
  isDeprecatedItem,
} from "@/lib/items-data";
import { publicPageMetadata } from "@/lib/site-seo";
import { ZonePreview } from "../zone-preview";
import { Pixel } from "../../wiki/illustrations";
import { GameMenu } from "../../wiki/game-menu";
import { ItemStage, ItemVisual, armor, rarityInk } from "../item-visual";

type Params = { slug: string };

export function generateStaticParams(): Params[] {
  return PUBLIC_ITEMS.map((item) => ({ slug: item.slug }));
}

export async function generateMetadata({ params }: { params: Promise<Params> }): Promise<Metadata> {
  const { slug } = await params;
  const item = getItemBySlug(slug);
  if (!item || isDeprecatedItem(slug)) return { title: "Item introuvable" };
  return publicPageMetadata({
    title: item.name,
    description: `${item.tagline} — ${RARITY_LABELS[item.rarity]}, ${CATEGORY_LABELS[item.category].toLowerCase()} forgé sur CANTALE.`,
    path: `/items/${item.slug}`,
  });
}

export default async function ItemDetailPage({ params }: { params: Promise<Params> }) {
  const { slug } = await params;
  const item = getItemBySlug(slug);
  if (!item || isDeprecatedItem(slug)) notFound();

  const blade = item.slug === "cantalame";
  const guard = item.slug === "armure-du-garde";
  const pickaxe = item.slug.startsWith("pickantaxe-");
  const family = item.slug.split("-").slice(0, -1).join("-");
  const peers =
    item.category === "outil"
      ? PUBLIC_ITEMS.filter((entry) => entry.slug.startsWith(family + "-"))
      : [];
  const guide = blade || guard ? item.slug : "items-forges";
  const ink = rarityInk[item.rarity];
  const description = blade
    ? "Chaque adversaire différent vaincu avec cette épée en netherite compte une fois, jusqu’à 100. Si tu meurs avec la lame dans ton inventaire, tu perds une élimination. Elle est interdite en événement."
    : guard
      ? "Réunis les quatre pièces de netherite pour profiter du bonus de l’ensemble. Les avantages de combat sont désactivés hors claim, en guerre et pendant les événements."
      : item.description;
  return (
    <main className="mx-auto w-full max-w-6xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <nav
        aria-label="Fil d’Ariane"
        className="mb-6 flex flex-wrap items-center justify-between gap-3 text-steel-light"
      >
        <Link href="/wiki/items#objets" className="hover:text-gold">
          ← Tous les items
        </Link>
        <Link href={`/wiki/items/${guide}`} className="text-gold hover:underline">
          Règles dans le wiki →
        </Link>
      </nav>
      <article className="space-y-6">
        <header className="grid overflow-hidden border border-iron-line/25 bg-iron md:grid-cols-[36%_1fr]">
          <ItemStage item={item} large />
          <div className="flex flex-col justify-center gap-4 p-6 sm:p-9">
            <p className="flex flex-wrap gap-4 font-tech text-xs uppercase tracking-[.17em] text-steel">
              <span style={{ color: ink }}>◆ {RARITY_LABELS[item.rarity]}</span>
              {CATEGORY_LABELS[item.category]}
            </p>
            <h1 className="font-display text-[clamp(2rem,4vw,3rem)] leading-[1.05] font-semibold [overflow-wrap:anywhere]">
              {item.name}
            </h1>
            <p className="max-w-prose leading-relaxed text-steel-light">{description}</p>
            {peers.length > 1 && (
              <nav aria-label="Comparer les matériaux" className="flex flex-wrap gap-2">
                {peers.map((entry) => (
                  <Link
                    key={entry.slug}
                    href={`/items/${entry.slug}`}
                    aria-current={entry.slug === slug ? "page" : undefined}
                    className="flex items-center gap-2 border border-iron-line/25 px-3 py-2 text-sm hover:border-gold aria-[current=page]:border-gold aria-[current=page]:bg-gold/10"
                  >
                    <ItemVisual item={entry} size={24} />
                    {entry.name.split(" ").at(-1)}
                  </Link>
                ))}
              </nav>
            )}
          </div>
        </header>
        {item.zones?.length ? <ZonePreview zones={item.zones} pickaxe={pickaxe} /> : null}
        {guard && <GameMenu slug={slug} />}
        <div className="grid items-start gap-6 lg:grid-cols-[1.15fr_1fr]">
          <section aria-labelledby="item-effets" className="border border-iron-line/20 bg-iron p-6">
            <h2 id="item-effets" className="font-display text-2xl font-semibold">
              {blade ? "Progression et effets" : "Caractéristiques"}
            </h2>
            <dl className="mt-4 divide-y divide-iron-line/15">
              {item.stats.map((stat) => (
                <div
                  key={stat.label}
                  className="grid gap-1 py-3.5 sm:grid-cols-[9rem_1fr] sm:gap-4"
                >
                  <dt className="font-semibold text-steel">{stat.label}</dt>
                  <dd className="leading-relaxed text-bone">{stat.value}</dd>
                </div>
              ))}
            </dl>
          </section>
          <div className="space-y-6">
            <section
              aria-labelledby="item-obtention"
              className="border border-iron-line/20 bg-iron p-6"
            >
              <h2 id="item-obtention" className="font-display text-2xl font-semibold">
                Comment l’obtenir
              </h2>
              <ul className="my-5 space-y-4">
                {item.obtention.map((source) => (
                  <li
                    key={source}
                    className="flex items-center gap-4 leading-relaxed text-steel-light"
                  >
                    <Pixel name={sourceIcon(source)} size={32} />
                    <span>{source.replaceAll("`", "")}</span>
                  </li>
                ))}
              </ul>
              <Link className="text-gold hover:underline" href="/wiki/items/caisses-cles">
                Voir les caisses et les clés →
              </Link>
            </section>
            {item.variants.length > 1 && (
              <section
                aria-labelledby="item-variantes"
                className="border border-iron-line/20 bg-iron p-6"
              >
                <h2 id="item-variantes" className="font-display text-2xl font-semibold">
                  {guard ? "Les quatre pièces" : "Variantes"}
                </h2>
                <ul className="mt-5 space-y-3">
                  {item.variants.map((variant, i) => (
                    <li key={variant.name} className="flex items-center gap-3">
                      {guard ? (
                        <Pixel name={armor[i]} size={40} />
                      ) : (
                        <ItemVisual item={item} size={32} />
                      )}
                      <div>
                        <p className="font-semibold">{variant.name}</p>
                        {variant.note && <p className="text-sm text-steel">{variant.note}</p>}
                      </div>
                    </li>
                  ))}
                </ul>
              </section>
            )}
          </div>
        </div>
      </article>
    </main>
  );
}

function sourceIcon(source: string) {
  if (source.startsWith("Ticket")) return "crate_legendary";
  if (source.startsWith("Shop")) return "coin";
  if (source.includes("(Vote)")) return "crate_vote";
  if (source.includes("(Épique)")) return "crate_epic";
  if (source.includes("(Mythique)")) return "crate_mythic";
  if (source.includes("(Rare)")) return "crate_rare";
  return "chest";
}
