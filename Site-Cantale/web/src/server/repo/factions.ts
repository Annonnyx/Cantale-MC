import { cachedQuery, reactCache } from "../cache";
import { query } from "../db";
import { publicRankingExcludeFactionSql } from "../public-ranking-exclusions";
import { isMissingSqlObject } from "../sql-missing";

/**
 * Tables `factions`, `faction_members`, `claims` du plugin CANTALE — lecture seule.
 *
 * RÈGLE /f secret (alignée sur le jeu : /f list et /f info montrent toutes les
 * factions) : une faction secrète (`secret_until > UNIX_TIMESTAMP()`, unix
 * secondes — voir Faction.isSecret() côté plugin) RESTE visible ici — nom, page,
 * membres, stats. SEULE sa position est protégée : ses claims sont exclus de la
 * carte web dans repo/map.ts (le site n'affiche ni f spawn ni warps de faction).
 *
 * Classements / annuaire trié : factions listées dans
 * PUBLIC_RANKING_EXCLUDED_FACTION_NAMES (ex. Ø) sont exclues des listings.
 * getFactionBySlug reste accessible si l'URL est connue.
 */
const NOT_RANKING_EXCLUDED = publicRankingExcludeFactionSql("f.name", "f.tag");

/** Rangs de faction, miroir de FactionRank.java (colonne VARCHAR libre). */
const FACTION_RANKS = ["LEADER", "OFFICER", "VETERAN", "MEMBER", "RECRUIT"] as const;

export type FactionRank = (typeof FACTION_RANKS)[number];

export type Faction = {
  id: number;
  name: string;
  tag: string;
  description: string | null;
  leaderUuid: string;
  balance: number;
  power: number;
  /**
   * Points de prestige royaume S1. `null` si la colonne n'est pas encore
   * lisible — l'UI affiche alors un tiret, jamais un palier inventé.
   */
  prestige: number | null;
  /** "normal" par défaut côté plugin. */
  type: string;
  /** unix secondes. */
  createdAt: number;
};

export type FactionSummary = Faction & {
  memberCount: number;
  claimCount: number;
};

export type FactionMember = {
  uuid: string;
  /** Null si le joueur n'a jamais rejoint depuis la création de la table players. */
  username: string | null;
  rank: FactionRank;
  /** unix secondes, 0 si inconnu. */
  joinedAt: number;
};

type FactionRow = {
  id: number;
  name: string;
  tag: string;
  description: string | null;
  leader_uuid: string;
  balance: number;
  power: number;
  prestige?: number | string | null;
  type: string | null;
  created_at: number;
  member_count: number;
  claim_count: number;
};

const FACTION_SELECT =
  "f.id, f.name, f.tag, f.description, f.leader_uuid, f.balance, f.power, f.type, f.created_at";

const FACTION_SELECT_PRESTIGE = `${FACTION_SELECT}, COALESCE(f.prestige, 0) AS prestige`;

const FACTION_COUNTS = `COUNT(DISTINCT fm.player_uuid) AS member_count,
       COALESCE(MAX(cc.claim_count), 0) AS claim_count`;

const CLAIMS_COUNT_JOIN = `LEFT JOIN (
       SELECT faction_id, COUNT(*) AS claim_count FROM claims GROUP BY faction_id
     ) cc ON cc.faction_id = f.id`;

/**
 * Whitelist stricte des tris — jamais d'interpolation libre.
 * `members` / `claims` trient sur les alias d'agrégats, le reste sur les colonnes.
 */
const FACTION_SORTS = {
  prestige: "prestige DESC",
  power: "f.power DESC",
  balance: "f.balance DESC",
  members: "member_count DESC",
  claims: "claim_count DESC",
  created: "f.created_at DESC",
  name: "f.name ASC",
} as const;

export type FactionSort = keyof typeof FACTION_SORTS;

/** Tri SQL des rangs, du leader vers la recrue (valeurs inconnues en fin). */
const RANK_ORDER = `CASE UPPER(fm.rank)
       WHEN 'LEADER' THEN 0
       WHEN 'OFFICER' THEN 1
       WHEN 'VETERAN' THEN 2
       WHEN 'MEMBER' THEN 3
       ELSE 4 END`;

function toFactionSummary(row: FactionRow): FactionSummary {
  return {
    id: Number(row.id),
    name: row.name,
    tag: row.tag,
    description: row.description,
    leaderUuid: row.leader_uuid,
    balance: Number(row.balance),
    power: Number(row.power),
    prestige:
      row.prestige === undefined || row.prestige === null ? null : Number(row.prestige),
    type: row.type ?? "normal",
    createdAt: Number(row.created_at),
    memberCount: Number(row.member_count),
    claimCount: Number(row.claim_count),
  };
}

/** Le schéma historique mélange 'recruit' (défaut SQL) et 'RECRUIT' (enum Java). */
function normalizeRank(rank: string | null): FactionRank {
  const upper = (rank ?? "").toUpperCase();
  return (FACTION_RANKS as readonly string[]).includes(upper) ? (upper as FactionRank) : "RECRUIT";
}

/** Entier borné, sûr à inliner dans un LIMIT (jamais d'entrée brute). */
function clampLimit(limit: number, fallback = 500, max = 1000): number {
  if (!Number.isFinite(limit)) return fallback;
  return Math.max(1, Math.min(max, Math.floor(limit)));
}

async function queryFactionRows(
  selectSql: string,
  extraSql: string,
  params: Record<string, string | number> = {},
): Promise<FactionRow[]> {
  try {
    return await query<FactionRow>(
      `SELECT ${selectSql}, ${FACTION_COUNTS}
       FROM factions f
       LEFT JOIN faction_members fm ON fm.faction_id = f.id
       ${CLAIMS_COUNT_JOIN}
       ${extraSql}`,
      params,
    );
  } catch (error) {
    if (!isMissingSqlObject(error) || selectSql === FACTION_SELECT) throw error;
    return query<FactionRow>(
      `SELECT ${FACTION_SELECT}, ${FACTION_COUNTS}
       FROM factions f
       LEFT JOIN faction_members fm ON fm.faction_id = f.id
       ${CLAIMS_COUNT_JOIN}
       ${extraSql}`,
      params,
    );
  }
}

/** Annuaire public des factions — toutes, y compris secrètes (exclusions de classement filtrées en SQL). */
export async function listFactions(sort: FactionSort = "prestige", limit = 500): Promise<FactionSummary[]> {
  const safeLimit = clampLimit(limit);
  return cachedQuery(["factions-list", sort, String(safeLimit)], 30, async () => {
    const orderBy = sort === "prestige" ? FACTION_SORTS.prestige : FACTION_SORTS[sort];
    try {
      const rows = await queryFactionRows(
        FACTION_SELECT_PRESTIGE,
        `WHERE ${NOT_RANKING_EXCLUDED}
       GROUP BY f.id
       ORDER BY ${orderBy}, f.name ASC
       LIMIT ${safeLimit}`,
      );
      return rows.map(toFactionSummary);
    } catch (error) {
      if (sort !== "prestige" || !isMissingSqlObject(error)) throw error;
      const rows = await queryFactionRows(
        FACTION_SELECT,
        `WHERE ${NOT_RANKING_EXCLUDED}
       GROUP BY f.id
       ORDER BY ${FACTION_SORTS.members}, f.name ASC
       LIMIT ${safeLimit}`,
      );
      return rows.map(toFactionSummary);
    }
  });
}

/**
 * Recherche par tag ou nom normalisé (slug : minuscules, espaces → tirets).
 * Faction secrète incluse : sa page reste publique (voir l'en-tête du fichier).
 */
export const getFactionBySlug = reactCache(async (slug: string): Promise<FactionSummary | null> => {
  const normalized = slug.trim().toLowerCase();
  if (!normalized) return null;
  return cachedQuery(["faction-slug", normalized], 20, async () => {
    const rows = await queryFactionRows(
      FACTION_SELECT_PRESTIGE,
      `WHERE (
           LOWER(f.tag) = :slug
           OR LOWER(f.name) = :slug
           OR LOWER(REPLACE(f.name, ' ', '-')) = :slug
         )
       GROUP BY f.id
       LIMIT 1`,
      { slug: normalized },
    );
    const row = rows[0];
    return row ? toFactionSummary(row) : null;
  });
});

/**
 * Roster d'une faction (membres + rang + pseudo via jointure players).
 * Faction secrète incluse : les membres restent publics (comme /f info en jeu).
 */
export async function getFactionRoster(factionId: number): Promise<FactionMember[]> {
  return cachedQuery(["faction-roster", String(factionId)], 20, async () => {
    const rows = await query<MemberRow>(
      `SELECT fm.player_uuid, p.username, fm.rank, fm.joined_at
       FROM faction_members fm
       INNER JOIN factions f ON f.id = fm.faction_id
       LEFT JOIN players p ON p.uuid = fm.player_uuid
       WHERE fm.faction_id = :factionId
       ORDER BY ${RANK_ORDER}, p.username ASC`,
      { factionId },
    );
    return rows.map((row) => ({
      uuid: row.player_uuid,
      username: row.username,
      rank: normalizeRank(row.rank),
      joinedAt: Number(row.joined_at),
    }));
  });
}

type MemberRow = {
  player_uuid: string;
  username: string | null;
  rank: string | null;
  joined_at: number;
};

/**
 * Faction d'un joueur donné, avec son rang — pour les pages de profil.
 * Faction secrète incluse : l'appartenance reste publique (comme /f info en jeu).
 */
export async function getFactionByMemberUuid(
  uuid: string,
): Promise<(FactionSummary & { memberRank: FactionRank }) | null> {
  const key = uuid.trim();
  if (!key) return null;
  return cachedQuery(["faction-by-member", key.toLowerCase()], 20, async () => {
    const load = async (selectSql: string) =>
      query<FactionRow & { member_rank: string | null }>(
        `SELECT ${selectSql},
         (SELECT COUNT(*) FROM faction_members c WHERE c.faction_id = f.id) AS member_count,
         (SELECT COUNT(*) FROM claims c WHERE c.faction_id = f.id) AS claim_count,
         fm.rank AS member_rank
       FROM faction_members fm
       INNER JOIN factions f ON f.id = fm.faction_id
       WHERE fm.player_uuid = :uuid
       LIMIT 1`,
        { uuid: key },
      );
    let rows: (FactionRow & { member_rank: string | null })[];
    try {
      rows = await load(FACTION_SELECT_PRESTIGE);
    } catch (error) {
      if (!isMissingSqlObject(error)) throw error;
      rows = await load(FACTION_SELECT);
    }
    const row = rows[0];
    if (!row) return null;
    return { ...toFactionSummary(row), memberRank: normalizeRank(row.member_rank) };
  });
}
