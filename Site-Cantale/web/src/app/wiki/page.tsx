import type { Metadata } from "next";
import Link from "next/link";
import { WIKI_CATEGORIES, getAllArticles, getFeaturedArticles } from "@/lib/wiki-content";
import { publicPageMetadata } from "@/lib/site-seo";
import { GuideHero, GuideLink } from "./illustrations";
import { WikiSearch } from "./wiki-search";

export const metadata: Metadata = publicPageMetadata({
  title: "Wiki",
  description:
    "Comment créer ton royaume, protéger ta base ou dépenser tes Cantox ? Le wiki de Cantale regroupe les commandes et les règles de la saison 1.",
  path: "/wiki",
});

export default function WikiPage() {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <GuideHero eyebrow={`Saison 1 · ${getAllArticles().length} articles`} title="Wiki de CANTALE">
        <div className="mt-6">
          <WikiSearch />
        </div>
        <nav
          className="mt-4 flex flex-wrap gap-x-5 gap-y-3 text-sm font-bold text-bone"
          aria-label="Accès rapides"
        >
          <Link className="hover:underline" href="/wiki/saison/identite-saison-1">
            Bien débuter
          </Link>
          <Link className="hover:underline" href="/wiki/royaumes/creer-gerer-royaume">
            Créer un royaume
          </Link>
        </nav>
      </GuideHero>
      <section aria-labelledby="wiki-categories" className="py-10">
        <h2 id="wiki-categories" className="mb-5 font-display text-3xl font-semibold">
          Explorer par thème
        </h2>
        <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
          {WIKI_CATEGORIES.map((category) => (
            <GuideLink key={category.slug} category={category} />
          ))}
        </div>
      </section>
      <section aria-labelledby="wiki-featured">
        <h2 id="wiki-featured" className="mb-5 font-display text-3xl font-semibold">
          Guides à la une
        </h2>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {getFeaturedArticles().map((ref) => (
            <GuideLink key={ref.article.slug} {...ref} compact />
          ))}
        </div>
      </section>
    </main>
  );
}
