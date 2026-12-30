import type { Metadata } from "next";
import Link from "next/link";
import { publicPageMetadata } from "@/lib/site-seo";

export const metadata: Metadata = publicPageMetadata({
  title: "Saison 1",
  description:
    "Saison 1 de CANTALE : survie et royaumes, respawn libre, quatre mondes, quatre classements. Plus de vies limitées.",
  path: "/saison",
});

/**
 * Ancienne route /la-liste — le mémorial des bannis 0 vie n'est plus la vitrine.
 * Le client historique reste sur disque (la-liste-client.tsx), non rendu.
 */
export default function SaisonPage() {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <header className="flex flex-col gap-4 pb-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Saison 1
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Saison 1
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          La Saison 1 n&apos;est plus un serveur à vies limitées. Le respawn est libre.
          On forme un royaume, on construit, on farme, on se bat hors claim dans le Monde Build, et on
          grimpe les quatre classements.
        </p>
      </header>

      <div className="grid gap-4 md:grid-cols-3">
        {[
          { title: "Respawn libre", text: "Plus de bannissement à la dernière mort. Le stuff suit les règles du lieu." },
          { title: "Quatre mondes", text: "Hub, Monde Build, Monde Ressources, Monde Event. Le monde historique n'est plus jouable." },
          { title: "Quatre tableaux", text: "PvP, Build, Économie, Events — des scores de royaume, pas de mémorial." },
        ].map((card) => (
          <article key={card.title} className="border border-iron-line bg-iron p-6">
            <h2 className="font-display text-xl font-semibold text-bone">{card.title}</h2>
            <p className="mt-2 text-sm leading-relaxed text-steel">{card.text}</p>
          </article>
        ))}
      </div>

      <div className="mt-10 flex flex-wrap gap-4">
        <Link
          href="/classements"
          className="pressable border border-ember px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone"
        >
          Voir les classements
        </Link>
        <Link
          href="/royaumes"
          className="pressable border border-iron-line px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-steel-light hover:border-ember hover:text-bone"
        >
          Les royaumes
        </Link>
      </div>
    </main>
  );
}
