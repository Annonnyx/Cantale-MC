/* Avatars via /api/minecraft/avatar (proxy serveur) : <img> natif. */
/* eslint-disable @next/next/no-img-element */

import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  getFactionByMemberUuid,
  getFactionBySlug,
  getFactionRoster,
  type FactionMember,
  type FactionRank,
  type FactionSummary,
} from "@/server/repo/factions";
import {
  defaultFactionSettings,
  getFactionSettings,
} from "@/server/repo/faction-settings";
import { getKingdomDiplomacy, type DiplomacyRelation, type KingdomDiplomacy } from "@/server/repo/diplomacy";
import { getPlayerPrestigeMap } from "@/server/repo/prestige";
import { minecraftAvatarUrl } from "@/lib/minecraft-skin";
import { listPendingByFaction } from "@/server/repo/faction-actions";
import { getSessionIdentity } from "@/server/session";
import { Stamp } from "@/components/ui/stamp";
import { PlayerLink } from "@/components/player/player-link";
import { kingdomPath, publicPageMetadata } from "@/lib/site-seo";
import {
  formatKingdomPrestige,
  formatPlayerPrestige,
  kingdomMaxClaims,
  kingdomPrestigeTier,
  nextKingdomPrestigeThreshold,
} from "@/lib/prestige";
import { isFloodgateUuid } from "@/lib/bedrock";
import { ApplyForm } from "../../factions/[slug]/apply-form";
import { LeaderPanel } from "../../factions/[slug]/leader-panel";

export const dynamic = "force-dynamic";

interface FactionPageProps {
  params: Promise<{ slug: string }>;
}

export async function generateMetadata({ params }: FactionPageProps): Promise<Metadata> {
  const { slug } = await params;
  const faction = await getFactionBySlug(slug).catch(() => null);
  if (!faction) return {};
  return publicPageMetadata({
    title: `Royaumes — ${faction.name}`,
    description:
      faction.description ??
      `Le royaume ${faction.name} [${faction.tag}] sur CANTALE : prestige, effectif, claims et diplomatie.`,
    path: kingdomPath(faction.name),
  });
}

/** Grades : symbole + label texte, jamais la couleur seule. */
const RANK_DISPLAY: Record<FactionRank, { symbol: string; label: string; className: string }> = {
  LEADER: { symbol: "★", label: "Chef", className: "text-gold" },
  OFFICER: { symbol: "◆", label: "Officier", className: "text-ember-glow" },
  VETERAN: { symbol: "◆", label: "Vétéran", className: "text-ember-glow/70" },
  MEMBER: { symbol: "●", label: "Membre", className: "text-bone" },
  RECRUIT: { symbol: "○", label: "Recrue", className: "text-steel" },
};

const DATE_FORMATTER = new Intl.DateTimeFormat("fr-FR", {
  day: "numeric",
  month: "long",
  year: "numeric",
  timeZone: "Europe/Paris",
});

const NUMBER_FORMATTER = new Intl.NumberFormat("fr-FR");

function formatDate(unixSeconds: number): string {
  if (unixSeconds <= 0) return "—";
  return DATE_FORMATTER.format(new Date(unixSeconds * 1000));
}

function avatarUrl(uuid: string): string {
  return minecraftAvatarUrl(uuid, 64);
}

function StatCell({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex flex-col gap-1 bg-iron px-4 py-3.5">
      <dt className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">{label}</dt>
      <dd className="font-display text-base font-semibold text-bone">{value}</dd>
    </div>
  );
}

function MemberRow({
  member,
  prestigePoints,
}: {
  member: FactionMember;
  prestigePoints: number | undefined;
}) {
  const rank = RANK_DISPLAY[member.rank];
  return (
    <li className="flex items-center gap-4 border border-iron-line bg-iron px-4 py-3.5">
      <img
        src={avatarUrl(member.uuid)}
        alt={member.username ? `Avatar de ${member.username}` : "Avatar inconnu"}
        width={40}
        height={40}
        loading="lazy"
        className="h-10 w-10 shrink-0 border border-iron-line bg-ash-deep"
      />
      <div className="flex min-w-0 flex-1 flex-col gap-0.5">
        {member.username ? (
          <PlayerLink
            uuid={member.uuid}
            className="truncate font-display text-base font-semibold text-bone hover:text-ember-glow"
          >
            {member.username}
          </PlayerLink>
        ) : (
          <span className="truncate font-display text-base font-semibold text-bone">
            Joueur inconnu
          </span>
        )}
        <span className={`font-tech text-[10px] uppercase tracking-[0.22em] ${rank.className}`}>
          <span aria-hidden="true">{rank.symbol} </span>
          {rank.label}
          {isFloodgateUuid(member.uuid) ? " · Bedrock" : ""}
          {prestigePoints !== undefined ? ` · ${formatPlayerPrestige(prestigePoints)}` : ""}
          <span className="sr-only">(grade : {rank.label})</span>
        </span>
      </div>
      <span className="hidden font-tech text-[10px] uppercase tracking-[0.18em] text-steel sm:block">
        {member.joinedAt > 0 ? `Depuis le ${formatDate(member.joinedAt)}` : "—"}
      </span>
    </li>
  );
}

function RelationList({
  title,
  empty,
  relations,
}: {
  title: string;
  empty: string;
  relations: DiplomacyRelation[];
}) {
  return (
    <div className="flex flex-col gap-3 border border-iron-line bg-iron p-5">
      <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">{title}</span>
      {relations.length > 0 ? (
        <ul className="flex flex-col gap-2">
          {relations.map((relation) => (
            <li key={`${relation.kind}-${relation.factionId}`}>
              <Link
                href={kingdomPath(relation.name)}
                className="font-display text-base font-semibold text-bone hover:text-ember-glow"
              >
                {relation.name}
              </Link>
              <span className="ml-2 font-tech text-[10px] uppercase tracking-[0.2em] text-steel">
                [{relation.tag}]
              </span>
            </li>
          ))}
        </ul>
      ) : (
        <p className="text-sm leading-relaxed text-steel">{empty}</p>
      )}
    </div>
  );
}

export default async function KingdomPage({ params }: FactionPageProps) {
  const { slug } = await params;

  let faction: FactionSummary | null = null;
  let available = true;
  try {
    faction = await getFactionBySlug(slug);
  } catch {
    available = false;
  }

  if (!available) {
    return (
      <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
        <div className="flex flex-col items-start gap-4 border border-iron-line bg-iron p-8 sm:p-10">
          <p className="font-display text-xl font-semibold text-bone">
            Les archives ne répondent pas.
          </p>
          <p className="max-w-xl text-sm leading-relaxed text-steel">
            Le registre des royaumes est injoignable pour l&apos;instant. Recharge la
            page dans un instant — rien n&apos;est perdu, seulement indisponible.
          </p>
        </div>
      </main>
    );
  }

  if (!faction) notFound();

  const [roster, settings, identity, diplomacy] = await Promise.all([
    getFactionRoster(faction.id).catch(() => [] as FactionMember[]),
    getFactionSettings(faction.id).catch(() => defaultFactionSettings(faction.id)),
    getSessionIdentity().catch(() => null),
    getKingdomDiplomacy(faction.id).catch(
      (): KingdomDiplomacy => ({ available: false, alliances: [], wars: [] }),
    ),
  ]);

  const prestigeMap = await getPlayerPrestigeMap(roster.map((member) => member.uuid)).catch(
    () => null,
  );

  const membership = identity?.mc
    ? ((await getFactionByMemberUuid(identity.mc.uuid).catch(() => "error" as const)) ??
      null)
    : null;

  const canApply = Boolean(
    identity?.mc && membership === null && settings.recruitmentOpen,
  );

  const isLeader = identity?.mc?.uuid === faction.leaderUuid;

  const applications = isLeader
    ? await listPendingByFaction(faction.id).catch(() => [])
    : [];

  const description =
    settings.customDescription?.trim() ||
    faction.description?.trim() ||
    "Ce royaume n'a pas encore dicté sa parole au registre.";

  const slugParam = encodeURIComponent(faction.name.toLowerCase().replace(/\s+/g, "-"));
  const prestigeValue =
    faction.prestige === null ? "—" : formatKingdomPrestige(faction.prestige);
  const prestigeNote =
    faction.prestige === null
      ? "Le prestige de ce royaume n'est pas encore lisible dans le registre."
      : kingdomPrestigeTier(faction.prestige) >= 5
        ? `Palier maximal R5. Claims autorisés : ${kingdomMaxClaims(faction.prestige)}.`
        : `Prochain palier à ${NUMBER_FORMATTER.format(nextKingdomPrestigeThreshold(faction.prestige))} points. Claims autorisés : ${kingdomMaxClaims(faction.prestige)}.`;

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <nav aria-label="Fil d'Ariane" className="pb-8">
        <Link
          href="/royaumes"
          className="font-tech text-[10px] uppercase tracking-[0.25em] text-steel transition-colors hover:text-bone"
        >
          ← Royaumes
        </Link>
      </nav>

      <header className="flex flex-col gap-5 pb-12">
        <div className="flex flex-wrap items-center gap-4">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Royaume [{faction.tag}]
          </span>
          {settings.recruitmentOpen ? (
            <Stamp tone="ember">Recrute</Stamp>
          ) : (
            <Stamp tone="steel" rotation={2}>
              Fermée
            </Stamp>
          )}
          {faction.prestige !== null && (
            <Stamp tone="gold">R{kingdomPrestigeTier(faction.prestige)}</Stamp>
          )}
          {faction.type !== "normal" && <Stamp tone="gold">{faction.type}</Stamp>}
        </div>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          {faction.name}
        </h1>
        <p className="max-w-2xl whitespace-pre-line text-base leading-relaxed text-steel">
          {description}
        </p>
      </header>

      <section aria-label="Statistiques du royaume" className="pb-10">
        <dl className="grid grid-cols-2 gap-px border border-iron-line bg-iron-line sm:grid-cols-3 lg:grid-cols-6">
          <StatCell label="Prestige" value={prestigeValue} />
          <StatCell label="Membres" value={String(faction.memberCount)} />
          <StatCell label="Claims" value={String(faction.claimCount)} />
          <StatCell label="Cantox" value={NUMBER_FORMATTER.format(faction.balance)} />
          <StatCell label="Créé le" value={formatDate(faction.createdAt)} />
          <StatCell label="Tag" value={faction.tag} />
        </dl>
        <p className="mt-4 text-sm leading-relaxed text-steel">{prestigeNote}</p>
      </section>

      <section aria-label="Diplomatie du royaume" className="pb-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Diplomatie
        </span>
        <h2 className="mt-3 font-display text-3xl font-semibold text-bone">Alliances et guerres</h2>
        {!diplomacy.available ? (
          <p className="mt-6 border border-iron-line bg-iron p-6 text-sm leading-relaxed text-steel">
            La diplomatie n&apos;est pas encore lisible dans le registre.
          </p>
        ) : (
          <div className="mt-6 grid gap-4 md:grid-cols-2">
            <RelationList
              title="Alliances"
              empty="Aucune alliance active."
              relations={diplomacy.alliances}
            />
            <RelationList
              title="Guerres"
              empty="Aucune guerre active."
              relations={diplomacy.wars}
            />
          </div>
        )}
      </section>

      {canApply && (
        <section aria-label="Postuler" className="pb-14">
          <ApplyForm slug={slugParam} factionName={faction.name} />
        </section>
      )}

      <section aria-labelledby="roster-title" className="border-t border-iron-line/60 py-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Effectif — {roster.length} membre{roster.length > 1 ? "s" : ""}
        </span>
        <h2 id="roster-title" className="mt-3 font-display text-3xl font-semibold text-bone">
          Le roster
        </h2>
        {roster.length > 0 ? (
          <ul className="mt-8 flex flex-col gap-2">
            {roster.map((member) => (
              <MemberRow
                key={member.uuid}
                member={member}
                prestigePoints={
                  prestigeMap ? (prestigeMap.get(member.uuid.toLowerCase()) ?? 0) : undefined
                }
              />
            ))}
          </ul>
        ) : (
          <p className="mt-8 border border-iron-line bg-iron p-6 text-sm leading-relaxed text-steel">
            Aucun membre lisible pour l&apos;instant — les archives ne répondent peut-être plus.
          </p>
        )}
      </section>

      {isLeader && (
        <section aria-label="Panneau du chef" className="border-t border-iron-line/60 pt-14">
          <LeaderPanel
            slug={slugParam}
            initialRecruitmentOpen={settings.recruitmentOpen}
            initialDescription={settings.customDescription ?? faction.description ?? ""}
            initialMembers={roster
              .filter((member) => member.rank !== "LEADER")
              .map((member) => ({
                uuid: member.uuid,
                username: member.username,
                rank: member.rank,
              }))}
            initialApplications={applications.map((application) => ({
              id: application.id,
              applicantUuid: application.applicantUuid,
              username: application.applicantUsername,
              message: application.message,
              createdAt: application.createdAt,
            }))}
          />
        </section>
      )}
    </main>
  );
}
