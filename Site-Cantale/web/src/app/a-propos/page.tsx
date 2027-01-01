import type { Metadata } from "next";
import Link from "next/link";
import { ChevronDown, ArrowUpRight } from "lucide-react";
import { CopyIp } from "@/components/layout/copy-ip";
import { GuideHero, Pixel } from "../wiki/illustrations";
import { GameMenu } from "../wiki/game-menu";
import { JsonLd } from "@/components/seo/json-ld";
import {
  DISCORD_URL,
  PUBLIC_FAQ,
  BEDROCK_PORT,
  JAVA_PORT,
  SERVER_IP,
  JAVA_VERSION,
  BEDROCK_VERSION,
  faqJsonLd,
  publicPageMetadata,
} from "@/lib/site-seo";

export const metadata: Metadata = publicPageMetadata({
  title: "À propos",
  description:
    "Comment jouer sur Cantale avec Java et Bedrock, créer ton royaume et choisir où construire ta base ou combattre.",
  path: "/a-propos",
});

const worlds = [
  {
    slug: "hub",
    icon: "compass",
    name: "Hub",
    action: "Prendre ses repères",
    text: "Tu reçois ton kit de départ au Hub. Tu peux y suivre le tutoriel et faire tes achats sans te soucier de la faim ou du PvP.",
  },
  {
    slug: "build",
    icon: "grass",
    name: "Monde Build",
    action: "Installer sa base",
    text: "Fonde ton royaume et protège tes terres. Hors des territoires, le PvP est désactivé sauf événement PvP global.",
  },
  {
    slug: "ressources",
    icon: "pickantaxe_diamond",
    name: "Monde Ressources",
    action: "Remplir ses coffres",
    text: "Tu peux miner et récolter sans PvP. Les filons se renouvellent toutes les 6 h et tu ne peux pas poser de claim ici.",
  },
  {
    slug: "warzone",
    icon: "cantalame",
    name: "Warzone",
    action: "Entrer en combat",
    text: "Accède à la zone PvP avec /mondes warzone. Sur ces 528 × 528 blocs, les combats sont ouverts 24 h/24, sans claim.",
  },
];

const activities = [
  {
    icon: "shield",
    name: "Fonder un royaume",
    text: "Dans le monde Build, choisis une parcelle libre puis tape /r create <nom>. Tu peux fonder ton royaume seul et inviter tes amis ensuite. La création est gratuite.",
    href: "/wiki/royaumes/creer-gerer-royaume",
    link: "Protéger ma base",
  },
  {
    icon: "multicantool_diamond",
    name: "Récolter et construire",
    text: "Une Pickantaxe peut miner jusqu’à 49 blocs d’un coup. Compare les outils de la saison pour choisir celui qui convient à ton chantier.",
    href: "/wiki/items#objets",
    link: "Comparer les outils",
  },
  {
    icon: "cantalame",
    name: "Combattre en Warzone",
    text: "En Warzone, le vainqueur récupère le butin de son adversaire. Pour les mini-jeux avec inventaire conservé, utilise /event join.",
    href: "/wiki/saison/mondes#warzone",
    link: "Voir les règles du PvP",
  },
];

const links = [
  ["Wiki", "/wiki"],
  ["Discord", "/discord"],
  ["Saison 1", "/saison"],
  ["Royaumes", "/royaumes"],
  ["Classements", "/classements"],
  ["Boutique", "/boutique"],
  ["Règlement", "/reglement"],
];

export default function AboutPage() {
  return (
    <main className="mx-auto w-full max-w-7xl space-y-14 px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <JsonLd data={faqJsonLd()} />
      <GuideHero eyebrow="Minecraft · Survie et royaumes" title="À propos de CANTALE">
        <p className="mt-4 max-w-lg text-lg leading-relaxed text-bone">
          Sur Cantale, tu peux jouer dans le même royaume que tes amis, que vous soyez
          sur Java ou sur Bedrock. Pour commencer, tu peux créer ton royaume gratuitement
          ou en rejoindre un sur invitation.
        </p>
        <div className="mt-6 flex flex-wrap items-center gap-5">
          <CopyIp />
          <a
            className="flex items-center gap-1 font-semibold text-bone hover:text-gold"
            href={DISCORD_URL}
            target="_blank"
            rel="noopener noreferrer"
          >
            Rejoindre le Discord <ArrowUpRight aria-hidden size={18} />
          </a>
        </div>
      </GuideHero>

      <section aria-labelledby="faits-title">
        <h2 id="faits-title" className="scroll-mt-24 font-display text-3xl font-semibold">
          Que faire sur CANTALE ?
        </h2>
        <div className="mt-6 grid gap-4 md:grid-cols-3">
          {activities.map((activity) => (
            <article
              key={activity.name}
              className="flex flex-col items-start gap-4 border border-iron-line/20 bg-iron p-6"
            >
              <Pixel name={activity.icon} size={64} />
              <h3 className="font-display text-xl font-semibold">{activity.name}</h3>
              <p className="leading-relaxed text-steel-light">{activity.text}</p>
              <Link className="mt-auto text-gold hover:underline" href={activity.href}>
                {activity.link} →
              </Link>
            </article>
          ))}
        </div>
        <div className="mt-4 grid gap-4 md:grid-cols-2">
          <div className="flex flex-col items-start gap-3 border-l-2 border-gold bg-gold/5 p-6">
            <h3 className="font-display text-xl font-semibold">
              Que se passe-t-il quand tu meurs ?
            </h3>
            <p className="leading-relaxed text-steel-light">
              Tu peux réapparaître après chaque mort. Au Hub et pendant les mini-jeux, tu gardes
              ton inventaire. Ailleurs, ton butin dépend du lieu et des circonstances de ta mort.
            </p>
            <Link className="mt-auto text-gold hover:underline" href="/wiki/combat/mort-respawn">
              Comprendre le butin →
            </Link>
          </div>
          <div className="flex flex-col items-start gap-3 border-l-2 border-gold bg-gold/5 p-6">
            <h3 id="pas-title" className="scroll-mt-24 font-display text-xl font-semibold">
              Une saison de 90 jours
            </h3>
            <p className="leading-relaxed text-steel-light">
              Ton royaume progresse dans quatre classements, PvP, Build, Économie et Events. À la
              clôture, ton solde revient à 10 000 Cantox et les prestiges repartent à zéro.
              Tu gardes tes cosmétiques et tes Couronnes.
            </p>
            <Link
              className="mt-auto text-gold hover:underline"
              href="/wiki/saison/classements-saison"
            >
              Voir les règles de saison →
            </Link>
          </div>
        </div>
      </section>

      <section aria-labelledby="rejoindre-title" className="grid gap-6 lg:grid-cols-[.8fr_1.2fr]">
        <div>
          <h2 id="rejoindre-title" className="scroll-mt-24 font-display text-3xl font-semibold">
            Ta première connexion
          </h2>
          <p className="mt-4 leading-relaxed text-steel-light">
            Dans Minecraft, ajoute un serveur à l’adresse{" "}
            <strong className="text-bone">{SERVER_IP}</strong>. Choisis le port de ton édition.
          </p>
          <dl className="my-4 divide-y divide-iron-line/20 border-y border-iron-line/20">
            {[
              [JAVA_VERSION, JAVA_PORT],
              [BEDROCK_VERSION, BEDROCK_PORT],
            ].map(([edition, port]) => (
              <div key={edition} className="flex flex-wrap justify-between gap-2 py-3">
                <dt>{edition}</dt>
                <dd className="text-steel-light">
                  Port <strong className="text-gold">{port}</strong>
                </dd>
              </div>
            ))}
          </dl>
          <p className="mb-4 leading-relaxed text-steel-light">
            Au Hub, lance <code className="text-bone">/guide</code> pour le tutoriel, puis choisis
            ta destination avec <code className="text-bone">/mondes</code>.
          </p>
          <Link
            className="text-gold hover:underline"
            href="/wiki/saison/identite-saison-1#connexion"
          >
            Toutes les versions compatibles →
          </Link>
        </div>
        <GameMenu slug="mondes" />
      </section>
      <section aria-labelledby="mondes-title">
        <h2 id="mondes-title" className="scroll-mt-24 font-display text-3xl font-semibold">
          Quel monde choisir ?
        </h2>
        <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {worlds.map((world) => (
            <Link
              key={world.slug}
              id={world.slug}
              href={`/wiki/saison/mondes#${world.slug}`}
              className="group border border-iron-line/20 bg-iron p-5 hover:border-gold"
            >
              <span className="flex items-center gap-3 font-tech text-xs uppercase tracking-widest text-gold">
                <Pixel name={world.icon} />
                {world.name}
                <ArrowUpRight className="ml-auto" size={16} aria-hidden />
              </span>
              <h3 className="mt-4 font-display text-xl font-semibold">{world.action}</h3>
              <p className="mt-2 leading-relaxed text-steel-light">{world.text}</p>
            </Link>
          ))}
        </div>
      </section>

      <section aria-labelledby="ethique-title">
        <h2 id="ethique-title" className="scroll-mt-24 font-display text-3xl font-semibold">
          Cantox ou Couronnes ?
        </h2>
        <div className="mt-6 grid gap-4 sm:grid-cols-2">
          {[
            [
              "coin",
              "Cantox",
              "Tu gagnes des Cantox en jouant, par exemple en vendant tes récoltes. Tu peux les dépenser au /shop ou les échanger avec d’autres joueurs.",
              "cantox",
            ],
            [
              "gold",
              "Couronnes",
              "Les Couronnes servent aux cosmétiques, aux options de confort et aux objets de /shop custom. Elles ne se convertissent pas en Cantox.",
              "couronnes-boutique",
            ],
          ].map(([icon, name, text, slug]) => (
            <Link
              key={slug}
              href={`/wiki/economie/${slug}`}
              className="flex items-start gap-4 border border-iron-line/20 bg-iron p-5 hover:border-gold"
            >
              <Pixel name={icon} size={48} />
              <div>
                <h3 className="font-display text-xl font-semibold text-gold">{name} →</h3>
                <p className="mt-2 leading-relaxed text-steel-light">{text}</p>
              </div>
            </Link>
          ))}
        </div>
      </section>

      <section
        aria-labelledby="faq-title"
        className="grid items-start gap-6 lg:grid-cols-[1fr_2fr]"
      >
        <h2 id="faq-title" className="scroll-mt-24 font-display text-3xl font-semibold">
          Questions fréquentes
        </h2>
        <div className="divide-y divide-iron-line/20 border-y border-iron-line/20">
          {PUBLIC_FAQ.map((item) => (
            <details key={item.question} className="group">
              <summary className="flex cursor-pointer list-none items-center justify-between gap-4 py-5 text-lg font-semibold hover:text-gold">
                {item.question}
                <ChevronDown
                  aria-hidden
                  className="shrink-0 text-gold group-open:rotate-180"
                  size={20}
                />
              </summary>
              <p className="max-w-prose pb-5 leading-relaxed text-steel-light">{item.answer}</p>
            </details>
          ))}
        </div>
      </section>

      <nav aria-labelledby="sources-title" className="border-t border-iron-line/20 pt-6">
        <h2 id="sources-title" className="scroll-mt-24 font-display text-2xl font-semibold">
          Pour aller plus loin
        </h2>
        <div className="mt-4 flex flex-wrap gap-x-6 gap-y-3 text-steel-light">
          {links.map(([label, href]) => (
            <Link key={href} href={href} className="hover:text-gold">
              {label}
            </Link>
          ))}
          <a href="/llms.txt" className="hover:text-gold">
            llms.txt
          </a>
          <a href="/llms-full.txt" className="hover:text-gold">
            llms-full.txt
          </a>
        </div>
      </nav>
    </main>
  );
}
