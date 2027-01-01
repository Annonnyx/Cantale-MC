import type { Metadata } from "next";
import type { ReactNode } from "react";
import { Stamp } from "@/components/ui/stamp";
import { publicPageMetadata } from "@/lib/site-seo";

export const metadata: Metadata = publicPageMetadata({
  title: "Règlement",
  description:
    "Consulte les règles de Cantale sur le chat, les royaumes, le PvP et les échanges. Tu peux aussi y retrouver les sanctions et la procédure de signalement.",
  path: "/reglement",
});

type SeverityTone = "ember" | "gold" | "steel";

type Severity = {
  tone: SeverityTone;
  label: string;
};

type Rule = {
  title: ReactNode;
  description: ReactNode;
  severity?: Severity;
};

type RuleSection = {
  id: string;
  num: string;
  label: string;
  title: string;
  nav: string;
  rules: Rule[];
};

const LAST_UPDATE = "Décembre 2026";

function Cmd({ children }: { children: ReactNode }) {
  return (
    <code className="inline-block bg-ash px-1.5 py-0.5 font-tech text-[11px] font-bold tracking-[0.06em] text-ember-glow">
      {children}
    </code>
  );
}

const SECTIONS: RuleSection[] = [
  {
    id: "general",
    num: "01",
    label: "Savoir-vivre",
    title: "Règles générales",
    nav: "Général",
    rules: [
      {
        title: "Respecte tous les joueurs",
        description:
          "Insultes, harcèlement, racisme, homophobie ou tout comportement toxique entraînent une sanction immédiate, sans avertissement préalable.",
        severity: { tone: "gold", label: "Sanction immédiate" },
      },
      {
        title: "La triche est interdite",
        description:
          "Les clients modifiés — x-ray, fly hack, kill aura et assimilés — sont strictement interdits, en toutes circonstances.",
        severity: { tone: "ember", label: "Bannissement permanent" },
      },
      {
        title: "Pas d’exploitation de bugs",
        description:
          "Si tu trouves un bug, signale-le au staff. L’exploiter à ton avantage entraîne une sanction — les duplications d’items sont particulièrement visées.",
        severity: { tone: "gold", label: "Sanction sévère" },
      },
      {
        title: "Pas de spam ni de flood",
        description:
          "Le chat doit rester lisible pour tout le monde. La publicité pour d’autres serveurs vaut un bannissement immédiat.",
        severity: { tone: "ember", label: "Bannissement" },
      },
      {
        title: "Langue française",
        description:
          "Les messages du chat public doivent être en français.",
        severity: { tone: "gold", label: "Avertissement" },
      },
    ],
  },
  {
    id: "gameplay",
    num: "02",
    label: "Survie & royaumes",
    title: "Gameplay",
    nav: "Gameplay",
    rules: [
      {
        title: "Respawn libre",
        description:
          "Tu peux réapparaître autant de fois que tu veux. Tu gardes ton inventaire au Hub et pendant les mini-jeux. En PvP, le butin revient au tueur en Warzone ou dans un claim belligérant pendant un siège. Ailleurs, il tombe au sol.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Où le PvP est-il autorisé ?",
        description:
          "Le PvP est interdit au Hub et dans le Monde Ressources. En Warzone, il est ouvert 24 h/24. Dans le Monde Build, il faut un événement PvP global ou une guerre dans les territoires concernés entre 18 h et 22 h, heure de Paris.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Jouer sur Bedrock",
        description:
          "Sur Bedrock, utilise /r map pour repérer les territoires. Tu reçois aussi un message à l’entrée d’un claim. La mini-carte du mod Fabric est réservée à Java.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Minimaps tierces interdites",
        description:
          "JourneyMap, Xaero, VoxelMap et toute autre minimap tierce sont interdites. Le mod Fabric Cantale est optionnel.",
        severity: { tone: "gold", label: "Sanction" },
      },
      {
        title: "Fabrication des objets personnalisés",
        description: (
          <>
            Tu ne peux pas fabriquer ces objets. Selon l’objet, tu peux l’obtenir dans une caisse,
            pendant un événement ou avec <Cmd>/shop custom</Cmd>. Tu peux aussi passer par{" "}
            <Cmd>/ah</Cmd> ou <Cmd>/trade</Cmd>.
          </>
        ),
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Falsification d’items interdite",
        description:
          "Si tu renommes un objet pour le faire passer pour un objet personnalisé, tu risques une sanction immédiate.",
        severity: { tone: "gold", label: "Sanction immédiate" },
      },
      {
        title: "Le système /wanted est légal",
        description:
          "Tu peux mettre une prime sur la tête d’un joueur ou te lancer à sa recherche pour toucher la récompense.",
        severity: { tone: "steel", label: "Info" },
      },
    ],
  },
  {
    id: "factions",
    num: "03",
    label: "Territoire & alliances",
    title: "Royaumes & territoire",
    nav: "Royaumes",
    rules: [
      {
        title: "Noms de royaume appropriés",
        description:
          "Le staff dissout sans avertissement les royaumes dont le nom est offensant, raciste ou à connotation illégale.",
        severity: { tone: "gold", label: "Dissolution de royaume" },
      },
      {
        title: "Les claims protègent le monde Build",
        description: (
          <>
            Protège ton terrain avec <Cmd>/r claim</Cmd> ou <Cmd>/f claim</Cmd>. Hors guerre,
            les joueurs extérieurs au royaume ne peuvent ni poser de blocs, ni en casser, ni ouvrir tes coffres.
          </>
        ),
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Claim renforcé",
        description: (
          <>
            Renforce ton terrain avec <Cmd>/r reinforce</Cmd>. En guerre, il faut un kit de siège
            pour y casser des blocs, entre 18 h et 22 h. Les constructions classées au patrimoine
            par le staff restent indestructibles.
          </>
        ),
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Banques gérées par les officiers",
        description: (
          <>
            Le retrait des fonds de royaume est soumis aux permissions de grade. Voir{" "}
            <Cmd>/r bank</Cmd>.
          </>
        ),
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Guerre déclarée par les joueurs",
        description:
          "Un officier déclare la guerre et l’autre royaume accepte. Le staff intervient en cas de litige. Tu n’as pas besoin de son accord préalable.",
        severity: { tone: "steel", label: "Info" },
      },
    ],
  },
  {
    id: "economie",
    num: "04",
    label: "Cantox & échanges",
    title: "Économie & échanges",
    nav: "Économie",
    rules: [
      {
        title: "Les Cantox sont la monnaie officielle",
        description: (
          <>
            Utilise <Cmd>/pay</Cmd> pour payer un joueur et <Cmd>/balance</Cmd> pour consulter tes
            soldes. Les Cantox restent la monnaie de jeu. Les Couronnes servent aux cosmétiques,
            au confort et aux objets de <Cmd>/shop custom</Cmd>.
          </>
        ),
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "L’hôtel des ventes est régulé",
        description:
          "Les annonces abusives ou trompeuses sont interdites. Les administrateurs peuvent retirer des annonces sans préavis.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Les arnaques sont interdites",
        description: (
          <>
            Tromper un joueur lors d’un échange <Cmd>/trade</Cmd> est passible de sanction
            immédiate.
          </>
        ),
        severity: { tone: "gold", label: "Sanction immédiate" },
      },
      {
        title: "Pas de commerce IRL",
        description:
          "Vendre des items ou des Cantox contre de l’argent réel en dehors de la boutique officielle entraîne un bannissement permanent.",
        severity: { tone: "ember", label: "Bannissement permanent" },
      },
    ],
  },
  {
    id: "grades",
    num: "05",
    label: "Couronnes & prestige",
    title: "Boutique & confort",
    nav: "Couronnes",
    rules: [
      {
        title: "Utiliser ses Couronnes et ses Cantox",
        description:
          "Les Couronnes ne se convertissent pas en Cantox. Les spawners et le matériel de siège se paient en Cantox. Consulte /shop custom pour les outils et la Cantalame.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Paliers boutique",
        description:
          "Le prix dépend de la rareté. Compte 10 Couronnes pour un article commun, 45 pour un rare, 250 pour un épique et 1 000 pour un mythique. Pour un article légendaire, contacte le staff sur Discord avec ton ticket d’or.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Avantages du prestige P6",
        description:
          "Le prestige joueur P6 permet de voler dans les claims de son royaume et de proposer jusqu’à 22 types d’objets à l’hôtel des ventes.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Vol QoL — claims du royaume uniquement",
        description:
          "Le vol de confort ne fonctionne que dans les claims de ton royaume. Hors claims, la chute est normale. Il se coupe en combat ou pendant une guerre active.",
        severity: { tone: "steel", label: "Info" },
      },
    ],
  },
  {
    id: "moderation",
    num: "06",
    label: "Staff & sanctions",
    title: "Modération",
    nav: "Modération",
    rules: [
      {
        title: "Les décisions du staff sont finales",
        description:
          "Tu peux contester une sanction uniquement sur Discord. Une fois ta demande examinée, la décision du staff est définitive.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Sanctions progressives",
        description:
          "Avertissement → mute → kick → bannissement temporaire → bannissement permanent. Selon la gravité des faits, des étapes peuvent être sautées.",
        severity: { tone: "steel", label: "Info" },
      },
      {
        title: "Signalements via /moderation",
        description: (
          <>
            Signale un joueur avec <Cmd>/moderation</Cmd> ou sur Discord. Pour que le staff puisse
            traiter ton signalement, joins une preuve, par exemple une capture d’écran ou une vidéo.
          </>
        ),
        severity: { tone: "gold", label: "Preuves requises" },
      },
    ],
  },
];

const LEGEND: { tone: SeverityTone; label: string; description: string }[] = [
  { tone: "steel", label: "Info", description: "Règle de fonctionnement, sans sanction directe" },
  { tone: "gold", label: "Avertissement", description: "Sanction graduée ou immédiate possible" },
  { tone: "ember", label: "Bannissable", description: "Bannissement direct, souvent permanent" },
];

function SommaireLinks() {
  return (
    <nav aria-label="Sommaire du règlement" className="flex flex-col gap-1">
      {SECTIONS.map((section) => (
        <a
          key={section.id}
          href={`#${section.id}`}
          className="group flex items-baseline gap-3 border border-transparent px-3 py-2 transition-colors hover:border-iron-line hover:bg-iron-light"
        >
          <span className="font-display text-sm font-semibold text-steel-light transition-colors group-hover:text-bone">
            {section.num}
          </span>
          <span className="font-tech text-[11px] uppercase tracking-[0.18em] text-steel transition-colors group-hover:text-bone">
            {section.nav}
          </span>
        </a>
      ))}
    </nav>
  );
}

export default function ReglementPage() {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      {/* ——— En-tête ——— */}
      <header className="flex flex-col gap-5 pb-12">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Cantale
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Règlement
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          En jouant sur Cantale, tu acceptes l’ensemble de ce règlement. Les règles s’appliquent
          à tous les joueurs. Selon la gravité de l’infraction, la sanction peut aller du mute
          au bannissement définitif.
        </p>
        <div className="flex flex-wrap items-center gap-x-6 gap-y-3 border-t border-iron-line/60 pt-5">
          <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">
            Dernière mise à jour — <span className="text-bone">{LAST_UPDATE}</span>
          </span>
          <span className="hidden h-3 w-px bg-iron-line sm:block" aria-hidden="true" />
          <div className="flex flex-wrap items-center gap-x-5 gap-y-2">
            {LEGEND.map((item) => (
              <span key={item.tone} className="flex items-center gap-2" title={item.description}>
                <Stamp tone={item.tone} rotation={0}>
                  {item.label}
                </Stamp>
              </span>
            ))}
          </div>
        </div>
      </header>

      {/* ——— Sommaire mobile ——— */}
      <details className="group mb-10 border border-iron-line bg-iron lg:hidden">
        <summary className="flex cursor-pointer list-none items-center justify-between px-5 py-4 [&::-webkit-details-marker]:hidden">
          <span className="font-tech text-[11px] uppercase tracking-[0.24em] text-bone">
            Sommaire
          </span>
          <span
            aria-hidden="true"
            className="font-display text-lg leading-none text-ember-glow transition-transform duration-200 group-open:rotate-45"
          >
            +
          </span>
        </summary>
        <div className="border-t border-iron-line/60 px-2 py-3">
          <SommaireLinks />
        </div>
      </details>

      {/* ——— Layout sidebar + contenu ——— */}
      <div className="grid gap-10 lg:grid-cols-[240px_1fr] lg:gap-14">
        <aside className="hidden lg:block">
          <div className="sticky top-24 border border-iron-line bg-iron p-4">
            <span className="mb-3 block px-3 font-tech text-[10px] uppercase tracking-[0.28em] text-steel">
              Sommaire
            </span>
            <SommaireLinks />
            <div className="mt-4 border-t border-iron-line/60 px-3 pt-4">
              <span className="font-tech text-[10px] uppercase tracking-[0.2em] text-steel">
                Mise à jour
              </span>
              <span className="mt-1 block font-display text-sm font-semibold text-bone">
                {LAST_UPDATE}
              </span>
            </div>
          </div>
        </aside>

        <div className="flex min-w-0 flex-col gap-14">
          {SECTIONS.map((section) => (
            <section
              key={section.id}
              id={section.id}
              aria-labelledby={`${section.id}-title`}
              className="reveal scroll-mt-24"
            >
              <div className="flex items-end gap-5 border-b border-iron-line/60 pb-5">
                <span
                  aria-hidden="true"
                  className="font-display text-5xl font-semibold leading-[0.85] text-ember-glow/80 sm:text-6xl"
                >
                  {section.num}
                </span>
                <div className="min-w-0 pb-0.5">
                  <span className="font-tech text-[10px] uppercase tracking-[0.28em] text-steel">
                    {section.label}
                  </span>
                  <h2
                    id={`${section.id}-title`}
                    className="mt-1 font-display text-2xl font-semibold leading-tight text-bone sm:text-3xl"
                  >
                    {section.title}
                  </h2>
                </div>
              </div>

              <ul className="divide-y divide-iron-line/60 border-x border-b border-iron-line bg-iron">
                {section.rules.map((rule, index) => (
                  <li key={index} className="p-5 sm:p-6">
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between sm:gap-8">
                      <div className="min-w-0">
                        <h3 className="font-display text-base font-semibold text-bone">
                          {rule.title}
                        </h3>
                        <p className="mt-1.5 max-w-2xl text-sm leading-relaxed text-steel">
                          {rule.description}
                        </p>
                      </div>
                      {rule.severity && (
                        <div className="shrink-0 sm:pt-0.5">
                          <Stamp tone={rule.severity.tone}>{rule.severity.label}</Stamp>
                        </div>
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            </section>
          ))}

          {/* ——— Avertissement final ——— */}
          <section className="reveal border border-ember/60 bg-iron p-6 sm:p-10">
            <Stamp tone="ember">Avertissement</Stamp>
            <h2 className="mt-5 max-w-xl font-display text-2xl font-semibold leading-tight text-bone sm:text-3xl">
              Ces règles peuvent évoluer.
            </h2>
            <p className="mt-3 max-w-2xl text-sm leading-relaxed text-steel">
              Tout changement est annoncé sur le{" "}
              <a
                href="https://discord.gg/65a9upGPHx"
                target="_blank"
                rel="noopener noreferrer"
                className="text-steel-light underline decoration-iron-line underline-offset-4 transition-colors hover:text-bone"
              >
                Discord
              </a>{" "}
              avec un préavis minimum de 48 h. L’ignorance des règles n’est pas une excuse
              valable : en jouant sur Cantale, tu acceptes ce règlement dans son intégralité, y
              compris ses révisions futures.
            </p>
          </section>
        </div>
      </div>
    </main>
  );
}
