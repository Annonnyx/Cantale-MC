import Link from "next/link";
import { CmsSections } from "@/components/cms/cms-sections";
import { listPublishedHomeCmsSections } from "@/server/repo/cms";

/**
 * Rubriques publiées marquées « accueil ». Rien n'est rendu tant que le
 * staff n'a pas publié de contenu — la home S1 reste inchangée.
 */
export async function CmsHome() {
  const sections = await listPublishedHomeCmsSections().catch(() => []);
  if (sections.length === 0) return null;

  return (
    <section aria-labelledby="cms-home-title" className="border-t border-iron-line/60">
      <div className="mx-auto flex w-full max-w-7xl flex-col gap-12 px-5 py-24 sm:px-8 sm:py-32">
        <div className="reveal flex flex-col gap-4">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Actualités
          </span>
          <div className="flex flex-wrap items-end justify-between gap-4">
            <h2
              id="cms-home-title"
              className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl"
            >
              Les annonces de l’équipe
            </h2>
            <Link
              href="/actualites"
              className="font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:text-bone"
            >
              Toutes les actualités
            </Link>
          </div>
        </div>
        <CmsSections sections={sections} />
      </div>
    </section>
  );
}
