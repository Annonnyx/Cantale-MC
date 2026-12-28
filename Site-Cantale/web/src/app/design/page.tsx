import type { Metadata } from "next";
import Link from "next/link";
import { DaLab } from "./da-lab";

export const metadata: Metadata = {
  title: "Directions artistiques",
  description:
    "Sept directions artistiques CANTALE à comparer : couleurs, Fibonacci, boutons et composants. Le hero reste le titre CANTALE seul sur fond sombre.",
  robots: { index: false, follow: false },
};

const FONTS = [
  { name: "Zina", role: "Hero — le mot CANTALE", className: "font-hero text-4xl tracking-[0.12em]" },
  { name: "Clash Display", role: "Titres", className: "font-display text-2xl font-semibold" },
  { name: "Cabinet Grotesk", role: "Texte courant", className: "font-sans text-base" },
  { name: "Nippo", role: "Labels, boutons", className: "font-tech text-[11px] uppercase tracking-[0.28em]" },
] as const;

export default function DesignPage() {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <header className="flex flex-col gap-[21px] pb-[55px]">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Interne — preview DA
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Sept directions, un hero
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          Le hero d’accueil garde son identité : le mot CANTALE, seul, sur fond sombre.
          Ci-dessous, les quatre DA d’origine plus trois évolutions plus éloignées du Registre.
          Direction live : L’Oriflamme, header sombre comme le hero. Aucun dégradé violet, aucune Inter,
          aucune métrique inventée. Les outils Kokonut, React Bits, Watermelon, Anime.js,
          Lenis, GSAP et ECharts sont installés et branchés, pas seulement cités.
        </p>
        <div className="flex flex-wrap gap-[13px]">
          <Link
            href="/"
            className="pressable border border-ember px-[13px] py-[8px] font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone"
          >
            Voir le hero
          </Link>
          <Link
            href="/#rejoindre"
            className="pressable border border-iron-line px-[13px] py-[8px] font-tech text-[11px] uppercase tracking-[0.22em] text-steel hover:border-bone hover:text-bone"
          >
            Rejoindre
          </Link>
        </div>
      </header>

      <section className="flex flex-col gap-[21px] border-t border-iron-line/60 py-[55px]">
        <h2 className="font-display text-2xl font-semibold text-bone">Fontes conservées</h2>
        <div className="grid gap-[13px] md:grid-cols-2">
          {FONTS.map((font) => (
            <div key={font.name} className="flex flex-col gap-[8px] border border-iron-line bg-iron p-[21px]">
              <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
                {font.name} — {font.role}
              </span>
              <p className={`${font.className} text-bone`}>CANTALE</p>
            </div>
          ))}
        </div>
      </section>

      <DaLab />
    </main>
  );
}
