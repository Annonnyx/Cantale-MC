import { cachedQuery } from "../cache";
import { query } from "../db";
import { publicRankingExcludeFactionSql } from "../public-ranking-exclusions";
import { isMissingSqlObject } from "../sql-missing";

/**
 * Quatre classements de royaume S1 — lecture seule.
 * Scores alignés sur `KingdomRankingManager` :
 * PvP / Build / Events lus dans `kingdom_rankings`, Économie = banque + membres.
 * Votes d'ambiance plafonnés à 5 % du score de base.
 *
 * Un tableau sans score strictement positif est vide : aucun rang n'est inventé.
 */

const NOT_RANKING_EXCLUDED = publicRankingExcludeFactionSql("f.name", "f.tag");

export const KINGDOM_BOARD_IDS = ["pvp", "build", "economie", "events"] as const;
export type KingdomBoardId = (typeof KINGDOM_BOARD_IDS)[number];

export type KingdomRankingEntry = {
  rank: number;
  factionId: number;
  name: string;
  tag: string;
  score: number;
};

export type KingdomBoard = {
  id: KingdomBoardId;
  /** false = table / base illisible. */
  available: boolean;
  /** true = lisible mais aucun score > 0. */
  empty: boolean;
  entries: KingdomRankingEntry[];
};

export type KingdomRankingsPayload = Record<KingdomBoardId, KingdomBoard>;

const BOARD_LIMIT = 25;

type RankingRow = {
  faction_id: number;
  name: string;
  tag: string;
  pvp: number | string | null;
  build_score: number | string | null;
  events: number | string | null;
  votes_pvp: number | string | null;
  votes_build: number | string | null;
  votes_eco: number | string | null;
  votes_events: number | string | null;
  eco_base: number | string | null;
};

function toNumber(value: number | string | null | undefined): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : 0;
}

/** Miroir de KingdomRankingManager.applyVoteCap. */
export function applyVoteCap(base: number, votes: number): number {
  const safeBase = Math.max(0, base);
  const safeVotes = Math.max(0, votes);
  if (safeBase <= 0) return safeVotes;
  return safeBase + Math.min(safeVotes, safeBase * 0.05);
}

function emptyBoard(id: KingdomBoardId, available: boolean): KingdomBoard {
  return { id, available, empty: true, entries: [] };
}

function rankEntries(
  rows: { factionId: number; name: string; tag: string; score: number }[],
  limit: number,
): KingdomRankingEntry[] {
  return rows
    .filter((row) => row.score > 0)
    .sort((a, b) => b.score - a.score || a.name.localeCompare(b.name, "fr", { sensitivity: "base" }))
    .slice(0, limit)
    .map((row, index) => ({
      rank: index + 1,
      factionId: row.factionId,
      name: row.name,
      tag: row.tag,
      score: row.score,
    }));
}

function boardFromEntries(id: KingdomBoardId, entries: KingdomRankingEntry[]): KingdomBoard {
  return { id, available: true, empty: entries.length === 0, entries };
}

async function readRankingRows(): Promise<RankingRow[] | null> {
  try {
    return await query<RankingRow>(
      `SELECT
         f.id AS faction_id,
         f.name,
         f.tag,
         COALESCE(MAX(kr.pvp), 0) AS pvp,
         COALESCE(MAX(kr.build_score), 0) AS build_score,
         COALESCE(MAX(kr.events), 0) AS events,
         COALESCE(MAX(kr.votes_pvp), 0) AS votes_pvp,
         COALESCE(MAX(kr.votes_build), 0) AS votes_build,
         COALESCE(MAX(kr.votes_eco), 0) AS votes_eco,
         COALESCE(MAX(kr.votes_events), 0) AS votes_events,
         GREATEST(COALESCE(f.balance, 0), 0)
           + COALESCE(SUM(GREATEST(COALESCE(p.balance, 0), 0)), 0) AS eco_base
       FROM factions f
       LEFT JOIN kingdom_rankings kr ON kr.faction_id = f.id
       LEFT JOIN faction_members fm ON fm.faction_id = f.id
       LEFT JOIN players p ON p.uuid = fm.player_uuid
       WHERE ${NOT_RANKING_EXCLUDED}
       GROUP BY f.id`,
    );
  } catch (error) {
    if (!isMissingSqlObject(error)) throw error;
    return null;
  }
}

/** Économie seule si `kingdom_rankings` n'existe pas encore. */
async function readEconomyOnlyRows(): Promise<RankingRow[]> {
  return query<RankingRow>(
    `SELECT
       f.id AS faction_id,
       f.name,
       f.tag,
       0 AS pvp,
       0 AS build_score,
       0 AS events,
       0 AS votes_pvp,
       0 AS votes_build,
       0 AS votes_eco,
       0 AS votes_events,
       GREATEST(COALESCE(f.balance, 0), 0)
         + COALESCE(SUM(GREATEST(COALESCE(p.balance, 0), 0)), 0) AS eco_base
     FROM factions f
     LEFT JOIN faction_members fm ON fm.faction_id = f.id
     LEFT JOIN players p ON p.uuid = fm.player_uuid
     WHERE ${NOT_RANKING_EXCLUDED}
     GROUP BY f.id`,
  );
}

export async function getKingdomRankings(limit = BOARD_LIMIT): Promise<KingdomRankingsPayload> {
  const safeLimit = Math.max(1, Math.min(50, Math.floor(limit)));
  return cachedQuery(["kingdom-rankings", String(safeLimit)], 30, async () => {
    const rankingRows = await readRankingRows();
    const tableReady = rankingRows !== null;
    const rows = rankingRows ?? (await readEconomyOnlyRows().catch(() => [] as RankingRow[]));

    if (rows.length === 0 && !tableReady) {
      return {
        pvp: emptyBoard("pvp", false),
        build: emptyBoard("build", false),
        economie: emptyBoard("economie", false),
        events: emptyBoard("events", false),
      };
    }

    const mapped = rows.map((row) => ({
      factionId: Number(row.faction_id),
      name: row.name,
      tag: row.tag,
      pvp: applyVoteCap(toNumber(row.pvp), toNumber(row.votes_pvp)),
      build: applyVoteCap(toNumber(row.build_score), toNumber(row.votes_build)),
      economie: applyVoteCap(toNumber(row.eco_base), toNumber(row.votes_eco)),
      events: applyVoteCap(toNumber(row.events), toNumber(row.votes_events)),
    }));

    const pvp = rankEntries(
      mapped.map((row) => ({ ...row, score: row.pvp })),
      safeLimit,
    );
    const build = rankEntries(
      mapped.map((row) => ({ ...row, score: row.build })),
      safeLimit,
    );
    const economie = rankEntries(
      mapped.map((row) => ({ ...row, score: row.economie })),
      safeLimit,
    );
    const events = rankEntries(
      mapped.map((row) => ({ ...row, score: row.events })),
      safeLimit,
    );

    return {
      pvp: tableReady ? boardFromEntries("pvp", pvp) : emptyBoard("pvp", false),
      build: tableReady ? boardFromEntries("build", build) : emptyBoard("build", false),
      economie: boardFromEntries("economie", economie),
      events: tableReady ? boardFromEntries("events", events) : emptyBoard("events", false),
    };
  });
}
