import type { Metadata } from "next";
import Link from "next/link";
import { JsonLd } from "@/components/seo/json-ld";
import {
  DISCORD_URL,
  PUBLIC_FAQ,
  BEDROCK_PORT,
  JAVA_PORT,
  SERVER_IP,
  SITE_URL,
  faqJsonLd,
  publicPageMetadata,
} from "@/lib/site-seo";

export const metadata: Metadata = publicPageMetadata({
  title: "À propos",
  description:
    "Fiche serveur CANTALE : Minecraft français survie et royaumes, chill-compétitif, Java et Bedrock, IP play.cantale.world, quatre mondes, respawn libre, boutique Couronnes.",
  path: "/a-propos",
});

const FACTS = [
  { label: "Nom", value: "CANTALE" },
  { label: "Genre", value: "Survie Minecraft, royaumes, chill-compétitif" },
  { label: "Langue", value: "Français (chat public)" },
  { label: "Saison", value: "Saison 1 — 3 mois, soft reset" },
  { label: "Plateforme", value: "Java 26.3 (Via dès 1.21) et Bedrock (Geyser)" },
  { label: "IP", value: SERVER_IP },
  { label: "Port Java", value: String(JAVA_PORT) },
  { label: "Port Bedrock", value: String(BEDROCK_PORT) },
  { label: "Site", value: SITE_URL.replace("https://", "") },
  { label: "Discord", value: "discord.gg/65a9upGPHx" },
  { label: "Piliers", value: "Build, PvP, farm" },
  { label: "Mondes", value: "Hub, Build, Ressources, Warzone" },
  { label: "Groupes", value: "Royaumes (nom public)" },
  { label: "Respawn", value: "Libre — plus de vies limitées" },
  { label: "Classements", value: "PvP, Build, Économie, Events" },
  { label: "Monnaie", value: "Cantox in-game, jamais vendue" },
  { label: "Boutique", value: "Couronnes — cosmétiques et confort" },
] as const;

const WORLDS = [
  { name: "Hub", text: "Sanctuaire, spawn, shops, tutoriel. Pas de PvP, pas de faim." },
  { name: "Monde Build", text: "Royaumes, claims, bases. PvP coupé hors guerre et fenêtre de siège." },
  { name: "Monde Ressources", text: "Mine et récolte. Aucun claim. Reset périodique annoncé." },
  { name: "Warzone", text: "PvP forcé, minerais rares. Aucun claim." },
] as const;

export default function AboutPage() {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <JsonLd data={faqJsonLd()} />

      <header className="flex flex-col gap-4 pb-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Fiche serveur
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          À propos de CANTALE
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          CANTALE est un serveur Minecraft français, survie et royaumes, chill-compétitif.
          On construit, on farme, on se bat en warzone, et on grimpe quatre classements
          de royaume. Java et Bedrock. Adresse : {SERVER_IP}.
        </p>
      </header>

      <section aria-labelledby="faits-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          01 — Identité
        </span>
        <h2 id="faits-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Faits serveur
        </h2>
        <dl className="mt-8 grid gap-px bg-ash sm:grid-cols-2 lg:grid-cols-3">
          {FACTS.map((fact) => (
            <div key={fact.label} className="flex flex-col gap-1 bg-iron px-4 py-3.5">
              <dt className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
                {fact.label}
              </dt>
              <dd className="font-display text-base font-semibold text-bone">{fact.value}</dd>
            </div>
          ))}
        </dl>
      </section>

      <section aria-labelledby="rejoindre-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          02 — Connexion
        </span>
        <h2 id="rejoindre-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Comment rejoindre
        </h2>
        <ol className="mt-6 max-w-2xl list-decimal space-y-3 pl-5 text-base leading-relaxed text-steel">
          <li>Ouvre Minecraft Java ou Bedrock.</li>
          <li>
            Ajoute le serveur <span className="text-bone">{SERVER_IP}</span>.
          </li>
          <li>À la première connexion : Hub, kit, tutoriel via /guide.</li>
          <li>
            Lis le{" "}
            <Link href="/reglement" className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone">
              règlement
            </Link>{" "}
            et le{" "}
            <Link href="/wiki/saison/identite-saison-1" className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone">
              wiki Saison 1
            </Link>
            .
          </li>
        </ol>
        <p className="mt-6 text-sm leading-relaxed text-steel">
          Communauté :{" "}
          <a
            href={DISCORD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone"
          >
            Discord CANTALE
          </a>
          .
        </p>
      </section>

      <section aria-labelledby="mondes-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          03 — Territoire
        </span>
        <h2 id="mondes-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Quatre mondes
        </h2>
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          {WORLDS.map((world) => (
            <article key={world.name} className="border border-iron-line bg-iron p-6">
              <h3 className="font-display text-xl font-semibold text-bone">{world.name}</h3>
              <p className="mt-2 text-sm leading-relaxed text-steel">{world.text}</p>
            </article>
          ))}
        </div>
      </section>

      <section aria-labelledby="ethique-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          04 — Économie
        </span>
        <h2 id="ethique-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Cantox et Couronnes
        </h2>
        <ul className="mt-6 max-w-2xl list-disc space-y-2 pl-5 text-base leading-relaxed text-steel">
          <li>La Cantox se gagne en jeu. Elle n’est jamais vendue.</li>
          <li>Les Couronnes servent aux cosmétiques et au confort.</li>
          <li>Aucun article boutique ne donne d’avantage PvP ou d’event.</li>
          <li>Les Couronnes ne se convertissent jamais en Cantox.</li>
        </ul>
      </section>

      <section aria-labelledby="pas-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          05 — Clarifications
        </span>
        <h2 id="pas-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Ce que CANTALE n’est pas
        </h2>
        <ul className="mt-6 max-w-2xl list-disc space-y-2 pl-5 text-base leading-relaxed text-steel">
          <li>Pas un serveur hardcore.</li>
          <li>Pas un serveur à trois vies, ni un deathban à la dernière mort.</li>
          <li>Le nom public des groupes est royaume.</li>
          <li>La Saison 1 n’est plus présentée comme une course aux vies.</li>
        </ul>
      </section>

      <section aria-labelledby="faq-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          06 — Questions
        </span>
        <h2 id="faq-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Questions fréquentes
        </h2>
        <div className="mt-8 flex flex-col gap-4">
          {PUBLIC_FAQ.map((item) => (
            <article key={item.question} className="border border-iron-line bg-iron p-6">
              <h3 className="font-display text-lg font-semibold text-bone">{item.question}</h3>
              <p className="mt-2 text-sm leading-relaxed text-steel">{item.answer}</p>
            </article>
          ))}
        </div>
      </section>

      <section aria-labelledby="sources-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          07 — Sources
        </span>
        <h2 id="sources-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Pour aller plus loin
        </h2>
        <ul className="mt-6 flex flex-col gap-2 text-sm text-steel-light">
          <li>
            <Link href="/wiki" className="hover:text-bone">
              Wiki
            </Link>
          </li>
          <li>
            <Link href="/saison" className="hover:text-bone">
              Saison 1
            </Link>
          </li>
          <li>
            <Link href="/royaumes" className="hover:text-bone">
              Royaumes
            </Link>
          </li>
          <li>
            <Link href="/classements" className="hover:text-bone">
              Classements
            </Link>
          </li>
          <li>
            <Link href="/boutique" className="hover:text-bone">
              Boutique Couronnes
            </Link>
          </li>
          <li>
            <a href="/llms.txt" className="hover:text-bone">
              llms.txt
            </a>
            {" · "}
            <a href="/llms-full.txt" className="hover:text-bone">
              llms-full.txt
            </a>
          </li>
        </ul>
      </section>
    </main>
  );
}
