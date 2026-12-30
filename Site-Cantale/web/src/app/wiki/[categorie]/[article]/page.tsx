import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  WIKI_CATEGORIES,
  getAllArticles,
  getArticle,
  getArticleHref,
  getRelatedArticles,
  type WikiSection,
} from "@/lib/wiki-content";
import { publicPageMetadata } from "@/lib/site-seo";

import { GuideLink, Pixel, TopicIcon } from "../../illustrations";
import { GameMenu } from "../../game-menu";
import { ArticleItems } from "../../article-items";
import { CopyCommand } from "../../copy-command";

export const dynamicParams = false;

export function generateStaticParams() {
  return getAllArticles().map(({ category, article }) => ({
    categorie: category.slug,
    article: article.slug,
  }));
}

interface ArticlePageProps {
  params: Promise<{ categorie: string; article: string }>;
}

export async function generateMetadata({ params }: ArticlePageProps): Promise<Metadata> {
  const { categorie, article: articleSlug } = await params;
  const ref = getArticle(categorie, articleSlug);
  if (!ref) return {};
  return publicPageMetadata({
    title: ref.article.title,
    description: ref.article.summary,
    path: getArticleHref(ref),
  });
}

const crates: Record<string, string> = {
  Vote: "crate_vote",
  Rare: "crate_rare",
  Épique: "crate_epic",
  Mythique: "crate_mythic",
  Légendaire: "crate_legendary",
};

function InlineText({ text }: { text: string }) {
  return text.split("`").map((part, i) =>
    i % 2 ? (
      <code key={i} className="bg-iron px-1 text-[.92em] text-bone">
        {part}
      </code>
    ) : (
      part
    ),
  );
}

function SectionBody({ section }: { section: WikiSection }) {
  return (
    <section aria-labelledby={section.id} className="flex flex-col gap-5">
      <h2 id={section.id} className="scroll-mt-28 font-display text-2xl font-semibold text-bone">
        {section.title}
      </h2>
      {section.paragraphs?.map((paragraph, index) => (
        <p key={index} className="max-w-3xl text-base leading-relaxed text-steel">
          <InlineText text={paragraph} />
        </p>
      ))}
      {section.list && (
        <ul className="flex max-w-3xl flex-col gap-2.5">
          {section.list.map((item, index) => (
            <li key={index} className="flex gap-3 text-base leading-relaxed text-steel">
              <span aria-hidden="true" className="shrink-0 text-ember-glow">
                —
              </span>
              <span>
                <InlineText text={item} />
              </span>
            </li>
          ))}
        </ul>
      )}
      {section.tables?.map((table, tableIndex) => (
        <div key={tableIndex} className="max-w-4xl overflow-x-auto">
          {table.caption && (
            <p className="mb-2 font-tech text-[10px] uppercase tracking-[0.22em] text-gold">
              {table.caption}
            </p>
          )}
          <table className="w-full min-w-[28rem] [overflow-wrap:normal] border-collapse border border-iron-line/25 text-left text-sm">
            <thead>
              <tr className="bg-iron">
                {table.headers.map((header) => (
                  <th
                    key={header}
                    className="border border-iron-line/25 px-3 py-2.5 font-tech text-xs uppercase tracking-[0.12em] text-gold"
                  >
                    {header}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {table.rows.map((row, rowIndex) => (
                <tr key={rowIndex} className="bg-ash-deep/40">
                  {row.map((cell, cellIndex) => (
                    <td
                      key={cellIndex}
                      className="border border-iron-line/25 px-3 py-2.5 align-top leading-relaxed text-steel"
                    >
                      {cellIndex === 0 && table.headers[0] === "Caisse" && crates[cell] ? (
                        <span className="flex items-center gap-3 font-semibold text-bone">
                          <Pixel name={crates[cell]} size={36} />
                          {cell}
                        </span>
                      ) : (
                        <InlineText text={cell} />
                      )}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ))}
      {section.commands && (
        <div className="flex flex-col gap-3">
          {section.commands.map((command) => (
            <div
              key={command.syntax}
              className="border border-iron-line/25 bg-ash-deep px-4 py-3.5"
            >
              <CopyCommand syntax={command.syntax} />
              <p className="mt-1.5 text-base leading-relaxed text-steel-light">
                <InlineText text={command.description} />
              </p>
              {command.note && <p className="mt-2 text-sm text-gold">{command.note}</p>}
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

export default async function WikiArticlePage({ params }: ArticlePageProps) {
  const { categorie, article: articleSlug } = await params;
  const ref = getArticle(categorie, articleSlug);
  if (!ref) notFound();

  const { category, article } = ref;
  const related = getRelatedArticles(article);

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <nav aria-label="Fil d'Ariane" className="pb-8">
        <ol className="flex flex-wrap items-center gap-x-3 gap-y-1 font-tech text-[10px] uppercase tracking-[0.25em] text-steel">
          <li>
            <Link
              href="/wiki"
              className="transition-colors hover:text-bone motion-reduce:transition-none"
            >
              Wiki
            </Link>
          </li>
          <li aria-hidden="true">/</li>
          <li>
            <Link
              href={`/wiki/${category.slug}`}
              className="transition-colors hover:text-bone motion-reduce:transition-none"
            >
              {category.name}
            </Link>
          </li>
          <li aria-hidden="true">/</li>
          <li aria-current="page" className="text-ember-glow">
            {article.title}
          </li>
        </ol>
      </nav>

      <div className="flex flex-col-reverse gap-12 lg:grid lg:grid-cols-[16rem_minmax(0,1fr)]">
        <aside className="min-w-0">
          <nav
            data-lenis-prevent
            aria-label="Navigation du wiki"
            className="border border-iron-line/25 bg-iron p-5 lg:sticky lg:top-24 lg:max-h-[calc(100vh-7rem)] lg:overflow-y-auto"
          >
            <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
              Explorer le wiki
            </span>
            <ul className="mt-4 flex flex-col gap-4">
              {WIKI_CATEGORIES.map((entry) => (
                <li key={entry.slug}>
                  <Link
                    href={`/wiki/${entry.slug}`}
                    className={`font-tech text-[11px] uppercase tracking-[0.22em] transition-colors motion-reduce:transition-none ${
                      entry.slug === category.slug ? "text-bone" : "text-steel hover:text-bone"
                    }`}
                  >
                    {entry.name}
                  </Link>
                  {entry.slug === category.slug && (
                    <ul className="mt-2 flex flex-col gap-1.5 border-l border-iron-line/25 pl-3">
                      {entry.articles.map((entryArticle) => (
                        <li key={entryArticle.slug}>
                          <Link
                            href={`/wiki/${entry.slug}/${entryArticle.slug}`}
                            aria-current={entryArticle.slug === article.slug ? "page" : undefined}
                            className={`text-sm leading-snug transition-colors motion-reduce:transition-none ${
                              entryArticle.slug === article.slug
                                ? "text-ember-glow"
                                : "text-steel hover:text-bone"
                            }`}
                          >
                            {entryArticle.title}
                          </Link>
                        </li>
                      ))}
                    </ul>
                  )}
                </li>
              ))}
            </ul>
          </nav>
        </aside>

        <article className="min-w-0 [overflow-wrap:anywhere]">
          <header className="flex flex-col items-start gap-5 sm:flex-row">
            <TopicIcon category={category.slug} article={article.slug} />
            <div className="space-y-3">
              <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
                {category.name}
              </span>
              <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
                {article.title}
              </h1>
              <p className="max-w-2xl text-base leading-relaxed text-steel">
                <InlineText text={article.summary} />
              </p>
            </div>
          </header>

          <div className="mt-7 space-y-5">
            <GameMenu slug={article.slug} />
            {category.slug === "items" && <ArticleItems slug={article.slug} />}
          </div>
          {article.sections.length > 1 && (
            <nav
              aria-label="Sommaire de l'article"
              className="mt-8 border border-iron-line/25 bg-iron p-5"
            >
              <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-gold">
                Dans cet article
              </span>
              <ul className="mt-3 grid gap-2 sm:grid-cols-2">
                {article.sections.map((section, index) => (
                  <li key={section.id}>
                    <a
                      href={`#${section.id}`}
                      className="group flex items-baseline gap-3 text-sm text-steel transition-colors hover:text-bone motion-reduce:transition-none"
                    >
                      <span className="font-tech text-[10px] tracking-[0.2em] text-ember-glow">
                        {String(index + 1).padStart(2, "0")}
                      </span>
                      <span className="transition-colors">{section.title}</span>
                    </a>
                  </li>
                ))}
              </ul>
            </nav>
          )}

          <div className="mt-10 flex flex-col gap-12">
            {article.sections.map((section) => (
              <SectionBody key={section.id} section={section} />
            ))}
          </div>

          {related.length > 0 && (
            <section
              aria-labelledby="related-articles"
              className="mt-16 border-t border-iron-line/60 pt-10"
            >
              <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
                À lire ensuite
              </span>
              <h2 id="related-articles" className="sr-only">
                Articles liés
              </h2>
              <div className="mt-6 grid gap-4 sm:grid-cols-2">
                {related.map((relatedRef) => (
                  <GuideLink key={relatedRef.article.slug} {...relatedRef} compact />
                ))}
              </div>
            </section>
          )}
        </article>
      </div>
    </main>
  );
}
