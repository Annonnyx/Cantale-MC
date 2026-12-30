import type { Metadata } from "next";
import { CmsSections } from "@/components/cms/cms-sections";
import { publicPageMetadata } from "@/lib/site-seo";
import { listPublishedCmsSections } from "@/server/repo/cms";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Actualités",
  description:
    "Annonces, médias et rubriques publiées par l'équipe CANTALE : textes, images, vidéos et liens.",
  path: "/actualites",
});

export default async function ActualitesPage() {
  const sections = await listPublishedCmsSections().catch(() => []);

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <header className="flex flex-col gap-4 pb-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Registre
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Actualités
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          Annonces, médias et rubriques publiées par l&apos;équipe. Les brouillons restent
          invisibles ici.
        </p>
      </header>

      {sections.length === 0 ? (
        <p className="border border-iron-line bg-iron px-5 py-8 text-sm text-steel">
          Aucune actualité publiée pour le moment.
        </p>
      ) : (
        <CmsSections sections={sections} />
      )}
    </main>
  );
}
