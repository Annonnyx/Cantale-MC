import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { PUBLIC_ITEMS } from "@/lib/items-data";
import { WIKI_CATEGORIES, getCategory } from "@/lib/wiki-content";
import { publicPageMetadata } from "@/lib/site-seo";
import { ItemsCatalog } from "../../items/items-catalog";
import { GuideHero, GuideLink } from "../illustrations";
import { WikiSearch } from "../wiki-search";

export const dynamicParams = false;

export function generateStaticParams() {
  return WIKI_CATEGORIES.map((category) => ({ categorie: category.slug }));
}

interface CategoryPageProps {
  params: Promise<{ categorie: string }>;
}

export async function generateMetadata({ params }: CategoryPageProps): Promise<Metadata> {
  const { categorie } = await params;
  const category = getCategory(categorie);
  if (!category) return {};
  return publicPageMetadata({
    title: `Wiki — ${category.name}`,
    description:
      category.slug === "items"
        ? "Compare les items de CANTALE en images, découvre où les obtenir et consulte les guides des outils, de la Cantalame, de l’armure, des spawners et des caisses."
        : category.description,
    path: `/wiki/${category.slug}`,
  });
}

export default async function WikiCategoryPage({ params }: CategoryPageProps) {
  const { categorie } = await params;
  const category = getCategory(categorie);
  if (!category) notFound();
  const isItems = category.slug === "items";

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <nav aria-label="Fil d'Ariane" className="pb-8">
        <Link
          href="/wiki"
          className="font-tech text-[10px] uppercase tracking-[0.25em] text-steel transition-colors hover:text-bone motion-reduce:transition-none"
        >
          ← Wiki
        </Link>
      </nav>

      {isItems ? (
        <>
          <GuideHero
            title="Items"
            eyebrow={`Wiki · Saison 1 · ${PUBLIC_ITEMS.length} objets`}
            scene="forge"
          >
            <p className="mt-3 max-w-md text-lg leading-snug text-bone">
              Compare les équipements. Ouvre une fiche pour voir ses effets et savoir où l’obtenir.
            </p>
            <div className="mt-5 flex flex-wrap gap-x-6 gap-y-2 font-semibold text-[#ffce75]">
              <a href="#guides" className="hover:underline">
                Voir les {category.articles.length} guides ↓
              </a>
              <Link href="/wiki/items/caisses-cles" className="hover:underline">
                Caisses et clés →
              </Link>
            </div>
          </GuideHero>
          <ItemsCatalog items={PUBLIC_ITEMS} />
        </>
      ) : (
        <GuideHero
          title={category.name}
          eyebrow={`Wiki · ${category.articles.length} articles`}
          scene={["combat", "economie"].includes(category.slug) ? "forge" : "vallee"}
        >
          <p className="mt-4 text-base leading-relaxed text-bone">{category.description}</p>
          <div className="mt-5">
            <WikiSearch />
          </div>
        </GuideHero>
      )}
      <section
        id="guides"
        aria-label={`Articles de la catégorie ${category.name}`}
        className="scroll-mt-24 py-8"
      >
        {isItems && (
          <div className="mb-5 flex flex-wrap items-baseline justify-between gap-3">
            <h2 className="font-display text-3xl font-semibold">Guides des items</h2>
            <a href="#objets" className="text-gold hover:underline">
              Revenir aux objets ↑
            </a>
          </div>
        )}
        <div className="grid gap-4 md:grid-cols-2">
          {category.articles.map((article) => (
            <GuideLink key={article.slug} category={category} article={article} />
          ))}
        </div>
      </section>

      <nav aria-label="Autres catégories" className="border-t border-iron-line/60 pt-10">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-steel">
          Autres catégories
        </span>
        <div className="mt-4 flex flex-wrap gap-x-6 gap-y-3">
          {WIKI_CATEGORIES.filter((entry) => entry.slug !== category.slug).map((entry) => (
            <Link
              key={entry.slug}
              href={`/wiki/${entry.slug}`}
              className="font-tech text-[11px] uppercase tracking-[0.22em] text-steel transition-colors hover:text-bone motion-reduce:transition-none"
            >
              {entry.name}
            </Link>
          ))}
        </div>
      </nav>
    </main>
  );
}
