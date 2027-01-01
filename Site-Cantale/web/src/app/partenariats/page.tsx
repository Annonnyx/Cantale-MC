import type { Metadata } from "next";
import type { ReactNode } from "react";
import { Stamp } from "@/components/ui/stamp";
import { getAlliancesRoster } from "@/server/repo/alliances";
import { getSessionUser } from "@/server/session";
import { AlliancesRoster } from "./alliances-roster";
import { publicPageMetadata } from "@/lib/site-seo";
import { PartnershipForm } from "./partnership-form";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Partenariats",
  description:
    "Propose un partenariat à Cantale pour organiser un tournoi, tourner une vidéo ou présenter ton serveur sur Discord.",
  path: "/partenariats",
});

const DISCORD_URL = "https://discord.gg/65a9upGPHx";

type PartnerType = {
  num: string;
  stamp: "steel" | "gold" | "ember";
  stampLabel: string;
  title: string;
  description: string;
  points: string[];
};

const PARTNER_TYPES: PartnerType[] = [
  {
    num: "01",
    stamp: "steel",
    stampLabel: "Communauté",
    title: "Serveurs & communautés",
    description:
      "On peut présenter ton serveur aux joueurs de Cantale et préparer avec toi une annonce pour ton Discord.",
    points: ["Annonces croisées sur nos Discords", "Lien et présentation mutuels", "Aucune obligation d'exclusivité"],
  },
  {
    num: "02",
    stamp: "gold",
    stampLabel: "Créateur",
    title: "Créateurs de contenu",
    description:
      "Tu veux filmer un siège, visiter un royaume ou diffuser un tournoi en direct ? On peut préparer le tournage avec toi sur Cantale.",
    points: ["Accès anticipé aux nouveautés", "Items de tournage et cadre dédié", "Mise en avant de tes contenus"],
  },
  {
    num: "03",
    stamp: "ember",
    stampLabel: "Event",
    title: "Événementiel",
    description:
      "On peut organiser ensemble un tournoi PvP, une guerre scénarisée entre royaumes ou un événement caritatif. L’équipe prépare la carte et configure le serveur.",
    points: ["Co-organisation avec le staff", "Serveur et configuration dédiés", "Communication conjointe"],
  },
];

type Condition = {
  title: string;
  description: ReactNode;
};

const CONDITIONS: Condition[] = [
  {
    title: "Un projet lié à Minecraft",
    description:
      "Ton projet doit intéresser les joueurs de survie de Cantale, par exemple autour de la construction, du PvP ou du farm.",
  },
  {
    title: "Audience francophone",
    description:
      "La majorité de ton public doit comprendre le français, la langue utilisée sur le serveur.",
  },
  {
    title: "Activité sur Discord",
    description:
      "On regarde la fréquence des échanges et des événements sur ton Discord. Tu peux nous contacter même si ton serveur est petit.",
  },
  {
    title: "Respect des joueurs",
    description:
      "On attend de nos partenaires qu’ils fassent respecter les règles du jeu et qu’ils interviennent en cas d’insultes ou de harcèlement.",
  },
  {
    title: "Achats en jeu",
    description:
      "On refuse les partenariats avec les serveurs qui vendent des avantages décisifs aux joueurs.",
  },
];

type Perk = {
  title: string;
  description: string;
};

const PERKS: Perk[] = [
  {
    title: "Visibilité site & Discord",
    description:
      "On présente ton projet sur le site et sur le Discord de Cantale, où tu disposes d’un salon dédié.",
  },
  {
    title: "Rôle partenaire",
    description:
      "Avec le rôle Partenaire sur Discord, tu peux contacter directement la direction dans le salon réservé aux partenaires.",
  },
  {
    title: "Événements en commun",
    description:
      "On peut préparer un tournoi avec ton équipe ou inviter les joueurs de nos deux serveurs à s’affronter en match amical.",
  },
];

function SectionHeading({
  id,
  num,
  kicker,
  title,
  intro,
}: {
  id: string;
  num: string;
  kicker: string;
  title: string;
  intro?: string;
}) {
  return (
    <div className="flex items-end gap-5 border-b border-iron-line/60 pb-5">
      <span
        aria-hidden="true"
        className="font-display text-5xl font-semibold leading-[0.85] text-ember-glow/80 sm:text-6xl"
      >
        {num}
      </span>
      <div className="min-w-0 pb-0.5">
        <span className="font-tech text-[10px] uppercase tracking-[0.28em] text-steel">
          {kicker}
        </span>
        <h2
          id={id}
          className="mt-1 font-display text-2xl font-semibold leading-tight text-bone sm:text-3xl"
        >
          {title}
        </h2>
        {intro && <p className="mt-2 max-w-2xl text-sm leading-relaxed text-steel">{intro}</p>}
      </div>
    </div>
  );
}

export default async function PartenariatsPage() {
  const [user, allianceGroups] = await Promise.all([
    getSessionUser(),
    getAlliancesRoster().catch(() => []),
  ]);
  const discordName = user.discordUser
    ? (user.discordUser.globalName ?? user.discordUser.username)
    : null;

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      {/* ——— En-tête ——— */}
      <header className="flex flex-col gap-5 pb-12">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Partenariats
        </span>
        <h1 className="max-w-3xl font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Devenir partenaire de Cantale
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          Tu gères un serveur Minecraft, tu fais des vidéos ou tu organises des événements ?
          Dis-nous ce que tu aimerais faire avec les joueurs de Cantale et ce dont tu as besoin
          pour le préparer.
        </p>
        <p className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
          <a href="#allies" className="hover:text-bone">
            Nos partenaires
          </a>
          <span aria-hidden="true" className="mx-2 text-iron-line">
            ·
          </span>
          <a href="#types-title" className="hover:text-bone">
            Formules
          </a>
          <span aria-hidden="true" className="mx-2 text-iron-line">
            ·
          </span>
          <a href="#formulaire-partenariat" className="hover:text-bone">
            Candidater
          </a>
        </p>
      </header>

      <div className="flex flex-col gap-14">
        {/* ——— 01 · Alliés en place ——— */}
        <section id="allies" aria-labelledby="allies-title">
          <SectionHeading
            id="allies-title"
            num="01"
            kicker="Discord"
            title="Partenaires et créateurs"
            intro="Cette liste regroupe les membres qui ont le rôle Partenaires actifs ou Creator sur Discord."
          />
          <div className="reveal pt-8">
            <AlliancesRoster groups={allianceGroups} />
          </div>
        </section>

        {/* ——— 02 · Types de partenariats ——— */}
        <section aria-labelledby="types-title">
          <SectionHeading
            id="types-title"
            num="02"
            kicker="Formules"
            title="Les partenariats possibles"
            intro="Tu peux aussi choisir « Autre » dans le formulaire si ton idée ne rentre dans aucune de ces catégories."
          />
          <div className="reveal reveal-stagger grid gap-4 pt-8 md:grid-cols-3">
            {PARTNER_TYPES.map((type) => (
              <article
                key={type.num}
                className="card-soft flex flex-col gap-4 border border-iron-line bg-iron p-6"
              >
                <div className="flex items-start justify-between gap-4">
                  <span
                    aria-hidden="true"
                    className="font-display text-3xl font-semibold text-ember-glow/80"
                  >
                    {type.num}
                  </span>
                  <Stamp tone={type.stamp}>{type.stampLabel}</Stamp>
                </div>
                <h3 className="font-display text-lg font-semibold text-bone">{type.title}</h3>
                <p className="text-sm leading-relaxed text-steel">{type.description}</p>
                <ul className="mt-auto flex flex-col gap-2 border-t border-iron-line/60 pt-4">
                  {type.points.map((point) => (
                    <li key={point} className="flex items-start gap-2.5 text-sm text-steel">
                      <span
                        aria-hidden="true"
                        className="mt-1.5 h-1.5 w-1.5 shrink-0 bg-ember"
                      />
                      {point}
                    </li>
                  ))}
                </ul>
              </article>
            ))}
          </div>
        </section>

        {/* ——— 03 · Conditions ——— */}
        <section aria-labelledby="conditions-title" className="reveal">
          <SectionHeading
            id="conditions-title"
            num="03"
            kicker="Le cadre"
            title="Nos critères"
            intro="La direction vérifie ces points avant de donner son accord."
          />
          <ul className="divide-y divide-iron-line/60 border-x border-b border-iron-line bg-iron">
            {CONDITIONS.map((condition, index) => (
              <li key={index} className="p-5 sm:p-6">
                <div className="flex items-start gap-4">
                  <span
                    aria-hidden="true"
                    className="mt-2 h-2 w-2 shrink-0 bg-ember"
                  />
                  <div>
                    <h3 className="font-display text-base font-semibold text-bone">
                      {condition.title}
                    </h3>
                    <p className="mt-1.5 max-w-2xl text-sm leading-relaxed text-steel">
                      {condition.description}
                    </p>
                  </div>
                </div>
              </li>
            ))}
          </ul>
        </section>

        {/* ——— 04 · Contreparties ——— */}
        <section aria-labelledby="contreparties-title" className="reveal">
          <SectionHeading
            id="contreparties-title"
            num="04"
            kicker="Ce qu'on apporte"
            title="Ce qu’on peut faire ensemble"
            intro="Précise dans ta demande ce qui t’aiderait le plus, du partage d’une annonce à l’organisation d’un tournoi."
          />
          <div className="reveal reveal-stagger grid gap-4 pt-8 md:grid-cols-3">
            {PERKS.map((perk) => (
              <article
                key={perk.title}
                className="card-soft flex flex-col gap-3 border border-iron-line bg-iron p-6"
              >
                <h3 className="font-display text-lg font-semibold text-bone">{perk.title}</h3>
                <p className="text-sm leading-relaxed text-steel">{perk.description}</p>
              </article>
            ))}
          </div>
        </section>

        {/* ——— 05 · Contact ——— */}
        <section aria-labelledby="contact-title" className="reveal">
          <div className="border border-ember/60 bg-iron p-6 sm:p-10">
            <Stamp tone="gold">Contact</Stamp>
            <h2
              id="contact-title"
              className="mt-5 max-w-xl font-display text-2xl font-semibold leading-tight text-bone sm:text-3xl"
            >
              Proposer un partenariat
            </h2>
            <p className="mt-3 max-w-2xl text-sm leading-relaxed text-steel">
              Présente ton projet, ton public et ce que tu proposes. La direction te répondra
              dans un salon privé sur le Discord de Cantale.
              {discordName
                ? ` Tu y auras accès avec ton compte Discord ${discordName}.`
                : " Connecte-toi avec Discord avant l’envoi pour avoir accès à ce salon."}
            </p>
            <div className="mt-7 flex flex-wrap items-center gap-4">
              <a
                href="#formulaire-partenariat"
                className="pressable bg-ember px-5 py-2.5 font-tech text-[11px] uppercase tracking-[0.22em] text-bone hover:bg-ember-glow"
              >
                Remplir le formulaire
              </a>
              <a
                href={DISCORD_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="pressable border border-iron-line px-5 py-2.5 font-tech text-[11px] uppercase tracking-[0.22em] text-steel hover:border-bone hover:text-bone"
              >
                Rejoindre le Discord
              </a>
            </div>

            <div id="formulaire-partenariat" className="mt-8 scroll-mt-28">
              <PartnershipForm discordName={discordName} />
            </div>
          </div>
        </section>
      </div>
    </main>
  );
}
