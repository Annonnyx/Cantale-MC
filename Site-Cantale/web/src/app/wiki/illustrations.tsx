import Image from "next/image";
import Link from "next/link";
import type { ReactNode } from "react";
import { ArrowUpRight } from "lucide-react";
import type { WikiArticle, WikiCategory } from "@/lib/wiki-content";

// Les textures viennent du pack Saison 1. Les icônes de navigation et
// les scènes sont issues de l'aperçu du pack, hors galerie d'accueil.
export function Pixel({ name, size = 40 }: { name: string; size?: number }) {
  return (
    <Image
      alt=""
      src={`/guide/${name}.png`}
      unoptimized
      width={size}
      height={size}
      className="shrink-0 [image-rendering:pixelated]"
    />
  );
}

export function GuideHero({
  eyebrow,
  title,
  scene = "vallee",
  children,
}: {
  eyebrow: string;
  title: string;
  scene?: "vallee" | "forge";
  children: ReactNode;
}) {
  return (
    <header className="relative isolate z-10 border border-iron-line/20 bg-iron">
      <Image
        src={`/guide/${scene}.webp`}
        alt=""
        fill
        sizes="(min-width: 1280px) 1216px, 100vw"
        loading="eager"
        className="-z-20 object-cover object-[64%_50%]"
      />
      <div
        aria-hidden
        className="absolute inset-0 -z-10 bg-linear-to-t from-ash via-ash/85 to-ash/15 sm:bg-linear-to-r sm:from-ash sm:via-ash/80 sm:to-transparent"
      />
      <div className="max-w-2xl px-5 pt-24 pb-6 sm:px-10 sm:py-11 lg:px-14">
        <p className="flex items-center gap-3 font-tech text-xs uppercase tracking-[.18em] text-[#ffce75] [text-shadow:0_1px_4px_#000]">
          <span aria-hidden className="size-2 rotate-45 bg-gold" />
          {eyebrow}
        </p>
        <h1 className="mt-3 font-display text-[clamp(2.15rem,5.6vw,4.6rem)] leading-[1.02] font-semibold tracking-tight text-bone [overflow-wrap:anywhere]">
          {title}
        </h1>
        {children}
      </div>
    </header>
  );
}

const categories: Record<string, [string, string]> = {
  saison: ["compass", "Choisir un monde et comprendre les classements."],
  commandes: ["write", "Se téléporter, poser un home et retrouver une commande."],
  royaumes: ["shield", "Créer un royaume à deux et protéger sa base."],
  economie: ["coin", "Gagner des Cantox, vendre et échanger."],
  combat: ["cantalame", "Comprendre le butin, les guerres et les sièges."],
  evenements: ["crate_epic", "Participer aux épreuves et suivre ses quêtes."],
  items: [
    "multicantool_diamond",
    "Comparer les objets, leurs effets et les moyens de les obtenir.",
  ],
  autre: ["chest", "Gérer ses coffres et lier son compte Discord."],
};

const articleIcons: Record<string, string> = {
  mondes: "map",
  prestige: "star",
  "classements-saison": "crate_epic",
  teleportation: "pearl",
  "grades-permissions": "book",
  "claims-territoire": "grass",
  "vie-de-royaume": "bed",
  "boutique-admin": "emerald",
  "hotel-des-ventes-echanges": "chest",
  "couronnes-boutique": "gold",
  vote: "crate_vote",
  "mort-respawn": "skull",
  "guerre-siege": "sword",
  "primes-wanted": "gold",
  "reactions-chat": "write",
  "recompenses-regulieres": "crate_vote",
  "quetes-collections": "book",
  metiers: "wheat",
  cantalame: "cantalame",
  "armure-du-garde": "garde_helmet",
  spawners: "skull",
  "caisses-cles": "crate_rare",
  "afk-clearlag": "clock",
  "discord-site": "star",
  "profil-tags": "head0",
};

export function TopicIcon({ category, article }: { category: string; article?: string }) {
  const name = (article && articleIcons[article]) || categories[category]?.[0] || "book";
  return (
    <span className="grid size-16 shrink-0 place-items-center border border-gold/20 bg-[radial-gradient(ellipse_at_bottom,#49311b,#19140f)] shadow-[inset_0_0_0_3px_#110f0d]">
      <Pixel name={name} />
    </span>
  );
}

export function GuideLink({
  category,
  article,
  compact = false,
}: {
  category: WikiCategory;
  article?: WikiArticle;
  compact?: boolean;
}) {
  const href = `/wiki/${category.slug}${article ? "/" + article.slug : ""}`;
  return (
    <Link
      href={href}
      className="group relative flex items-start gap-4 border border-iron-line/20 bg-iron p-4 transition-colors hover:border-gold/70 hover:bg-iron-light sm:p-5"
    >
      <TopicIcon category={category.slug} article={article?.slug} />
      <div className="min-w-0 flex-1">
        <span className="flex items-center justify-between gap-2 font-tech text-[11px] uppercase tracking-[.14em] text-gold">
          {article ? category.name : `${category.articles.length} articles`}
          <ArrowUpRight size={16} aria-hidden className="text-steel group-hover:text-bone" />
        </span>
        <span className="mt-1 block font-display text-xl leading-tight font-semibold text-bone">
          {article?.title ?? category.name}
        </span>
        {!compact && (
          <span className="mt-2 block text-[15px] leading-relaxed text-steel-light">
            {article?.summary ?? categories[category.slug]?.[1] ?? category.description}
          </span>
        )}
      </div>
    </Link>
  );
}
