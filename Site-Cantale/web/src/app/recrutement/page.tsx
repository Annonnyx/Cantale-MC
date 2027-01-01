import type { Metadata } from "next";
import { Stamp } from "@/components/ui/stamp";
import { getEquipeRoster } from "@/server/repo/equipe";
import { getSessionIdentity } from "@/server/session";
import { EquipeRoster } from "./equipe-roster";
import { RecruitmentForm } from "./recruitment-form";
import { publicPageMetadata } from "@/lib/site-seo";
import { RECRUITMENT_ROLES } from "./roles";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Recrutement",
  description:
    "Consulte les postes ouverts sur Cantale et envoie ta candidature à l’équipe. Tu recevras une réponse sur Discord.",
  path: "/recrutement",
});

const PROCESS_STEPS = [
  {
    num: "01",
    title: "Tu postules",
    text: "Présente-toi et explique ce que tu aimerais faire sur Cantale. Si tu as déjà travaillé sur un projet similaire, montre-nous un exemple.",
  },
  {
    num: "02",
    title: "Un ticket s'ouvre",
    text: "À l’envoi, un salon privé s’ouvre sur le Discord de Cantale. Si tu es connecté avec Discord, tu y as accès avec la direction.",
  },
  {
    num: "03",
    title: "La direction répond",
    text: "La direction te répond dans ce salon, en général sous sept jours. Elle peut aussi te poser quelques questions sur ta candidature.",
  },
] as const;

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

export default async function RecrutementPage() {
  const [identity, equipeGroups] = await Promise.all([
    getSessionIdentity(),
    getEquipeRoster().catch(() => []),
  ]);
  const discordName = identity.discordUser
    ? (identity.discordUser.globalName ?? identity.discordUser.username)
    : null;

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      {/* ——— En-tête ——— */}
      <header className="flex flex-col gap-5 pb-12">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Recrutement
        </span>
        <h1 className="max-w-3xl font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Rejoindre l’équipe de Cantale
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          On cherche des modérateurs, des builders et des développeurs. Tu peux aussi
          nous aider à préparer les événements, à créer les visuels du serveur ou à
          publier des vidéos sur les réseaux.
        </p>
        <p className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
          <a href="#equipe" className="text-ember-glow hover:text-bone">
            Voir l&apos;équipe
          </a>
          <span aria-hidden="true" className="mx-2 text-iron-line">
            ·
          </span>
          <a href="#postes" className="hover:text-bone">
            Postes ouverts
          </a>
          <span aria-hidden="true" className="mx-2 text-iron-line">
            ·
          </span>
          <a href="#candidature" className="hover:text-bone">
            Candidater
          </a>
        </p>
      </header>

      <div className="flex flex-col gap-14">
        {/* ——— 01 · Équipe ——— */}
        <section id="equipe" aria-labelledby="equipe-title">
          <SectionHeading
            id="equipe-title"
            num="01"
            kicker="Minecraft et Discord"
            title="L'équipe"
            intro="Les membres de l’équipe sont regroupés par grade en jeu et par rôle sur Discord."
          />
          <div className="reveal pt-8">
            <EquipeRoster groups={equipeGroups} />
          </div>
        </section>

        {/* ——— 02 · Postes ouverts ——— */}
        <section id="postes" aria-labelledby="postes-title">
          <SectionHeading
            id="postes-title"
            num="02"
            kicker="Recrutement"
            title="Postes ouverts"
            intro="Choisis le poste qui t’intéresse. Les questions du formulaire dépendent de ton choix."
          />
          <div className="reveal reveal-stagger grid gap-4 pt-8 md:grid-cols-2 lg:grid-cols-3">
            {RECRUITMENT_ROLES.map((role) => (
              <article
                key={role.id}
                className="card-soft flex flex-col gap-4 border border-iron-line bg-iron p-6"
              >
                <div className="flex items-start justify-between gap-4">
                  <span
                    aria-hidden="true"
                    className="font-display text-3xl font-semibold text-ember-glow/80"
                  >
                    {role.num}
                  </span>
                  <Stamp tone="ember">Ouvert</Stamp>
                </div>
                <h3 className="font-display text-lg font-semibold text-bone">{role.title}</h3>
                <p className="text-sm leading-relaxed text-steel">{role.description}</p>
                <span className="mt-auto border-t border-iron-line/60 pt-3 font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
                  {role.tagline}
                </span>
              </article>
            ))}
          </div>
        </section>

        {/* ——— 03 · Déroulé ——— */}
        <section aria-labelledby="deroule-title">
          <SectionHeading
            id="deroule-title"
            num="03"
            kicker="Candidature"
            title="Comment postuler"
            intro="On utilise Discord pour échanger avec toi en privé et te donner notre réponse."
          />
          <ol className="reveal reveal-stagger grid gap-4 pt-8 md:grid-cols-3">
            {PROCESS_STEPS.map((item) => (
              <li
                key={item.num}
                className="card-soft flex flex-col gap-3 border border-iron-line bg-iron p-6"
              >
                <span
                  aria-hidden="true"
                  className="font-display text-2xl font-semibold text-ember-glow/80"
                >
                  {item.num}
                </span>
                <h3 className="font-display text-base font-semibold text-bone">{item.title}</h3>
                <p className="text-sm leading-relaxed text-steel">{item.text}</p>
              </li>
            ))}
          </ol>
        </section>

        {/* ——— 04 · Candidature ——— */}
        <section id="candidature" aria-labelledby="candidature-title" className="reveal">
          <SectionHeading
            id="candidature-title"
            num="04"
            kicker="À toi"
            title="Déposer ta candidature"
            intro={
              discordName
                ? `Tu auras accès au ticket avec ton compte Discord ${discordName}.`
                : "Pour accéder à ton ticket, connecte-toi avec Discord avant d’envoyer ta candidature."
            }
          />
          <div className="pt-8">
            <RecruitmentForm
              discordName={discordName}
              linkedMinecraftPseudo={identity.mc?.username ?? null}
            />
          </div>
        </section>
      </div>
    </main>
  );
}
