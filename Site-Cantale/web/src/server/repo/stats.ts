import { cachedQuery } from "../cache";
import { query } from "../db";
import {
  publicRankingExcludeFactionSql,
  publicRankingExcludeSql,
} from "../public-ranking-exclusions";
import { SNAPSHOTS_TABLE, parisDateString } from "./snapshots";

/**
 * Agrégats publics de /stats. Lecture seule. Chaque bloc est isolé :
 * une table absente éteint un widget, pas la page.
 *
 * Aucun chiffre n'est inventé. Les séries sans relevé restent à zéro
 * et portent `empty: true` pour que l'UI affiche un état vide explicite.
 */

const EXCLUDE_PLAYERS = publicRankingExcludeSql("username", "uuid");
const EXCLUDE_PLAYERS_P = publicRankingExcludeSql("p.username", "p.uuid");
const EXCLUDE_FACTIONS = publicRankingExcludeFactionSql("f.name", "f.tag");

export const S1_WORLDS = [
  { id: "hub", world: "world_hub", label: "Hub" },
  { id: "build", world: "world_factions", label: "Build" },
  { id: "ressources", world: "world_resources", label: "Ressources" },
  { id: "warzone", world: "world_warzone", label: "Warzone" },
] as const;

export type S1WorldId = (typeof S1_WORLDS)[number]["id"];

export const PLAYER_PRESTIGE_THRESHOLDS = [0, 500, 1_500, 3_500, 7_000, 12_000, 20_000] as const;
export const KINGDOM_PRESTIGE_THRESHOLDS = [0, 200, 600, 1_400, 2_800, 5_000] as const;

export type NamedCount = { name: string; value: number };
export type RankedPlayer = { uuid: string; username: string; value: number };
export type KingdomStat = {
  id: number;
  name: string;
  tag: string;
  members: number;
  claims: number;
  balance: number;
  prestige: number;
};

export type TimeSeries = {
  dates: string[];
  values: number[];
  empty: boolean;
};

export type StatsPayload = {
  generatedAt: string;
  live: {
    available: boolean;
    online: number | null;
    max: number | null;
    tps: number | null;
    updatedAt: string | null;
  };
  players: {
    available: boolean;
    unique: number;
    totalPlaytime: number;
    totalKills: number;
    totalDeaths: number;
    totalChatReactions: number;
    newLast7Days: number;
    lastDeathByWorld: NamedCount[];
  };
  economy: {
    available: boolean;
    cantoxCirculation: number;
    kingdomBanks: number;
    hdvActive: number;
    hdvSold: number;
    hdvListedValue: number;
    shopSoldQty: number;
    shopBoughtQty: number;
    /** null = table Couronnes absente — jamais vendues comme Cantox. */
    couronnes: number | null;
  };
  kingdoms: {
    available: boolean;
    count: number;
    members: number;
    claims: number;
    reinforcedClaims: number;
    heritage: number;
    alliances: number;
    wars: number;
    list: KingdomStat[];
  };
  worlds: {
    id: S1WorldId | "legacy";
    world: string;
    label: string;
    claims: number;
    reinforced: number;
    spawners: number;
    homes: number;
    occupancy: number | null;
  }[];
  votes: {
    available: boolean;
    total: number;
    bySite: NamedCount[];
  };
  discord: {
    available: boolean;
    links: number;
  };
  chat: {
    available: boolean;
    total: number;
    bySource: NamedCount[];
    /** 7 jours × 24 heures, lundi = 0. */
    heatmap: number[][];
    heatmapEmpty: boolean;
  };
  spawners: {
    available: boolean;
    total: number;
    byTier: NamedCount[];
    byMob: NamedCount[];
  };
  prestige: {
    available: boolean;
    playerPoints: number;
    playerByTier: number[];
    kingdomByTier: number[];
  };
  bounties: {
    available: boolean;
    count: number;
    promised: number;
  };
  snapshots: {
    available: boolean;
    playtime: TimeSeries;
    cantox: TimeSeries;
    kills: TimeSeries;
    deaths: TimeSeries;
    votes: TimeSeries;
  };
  tops: {
    playtime: RankedPlayer[] | null;
    cantox: RankedPlayer[] | null;
    kills: RankedPlayer[] | null;
    deaths: RankedPlayer[] | null;
    votes: RankedPlayer[] | null;
  };
  records: {
    killStreak: RankedPlayer | null;
    deaths: RankedPlayer | null;
  };
  sessions: {
    available: boolean;
    count: number | null;
  };
  kingdomBoards: {
    pvp: number | null;
    build: number | null;
    economie: number | null;
    events: number | null;
  };
};

function toNumber(value: number | string | null | undefined): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : 0;
}

async function safe<T>(read: () => Promise<T>): Promise<T | null> {
  try {
    return await read();
  } catch {
    return null;
  }
}

function emptySeries(days: number): TimeSeries {
  const dates: string[] = [];
  const today = parisDateString();
  const [year, month, day] = today.split("-").map(Number);
  for (let i = days - 1; i >= 0; i -= 1) {
    const shifted = new Date(Date.UTC(year, month - 1, day) - i * 86_400_000);
    const y = shifted.getUTCFullYear();
    const m = String(shifted.getUTCMonth() + 1).padStart(2, "0");
    const d = String(shifted.getUTCDate()).padStart(2, "0");
    dates.push(`${y}-${m}-${d}`);
  }
  return { dates, values: dates.map(() => 0), empty: true };
}

function playerTier(points: number): number {
  let tier = 0;
  for (let i = 0; i < PLAYER_PRESTIGE_THRESHOLDS.length; i += 1) {
    if (points >= PLAYER_PRESTIGE_THRESHOLDS[i]) tier = i;
  }
  return tier;
}

function kingdomTier(points: number): number {
  let tier = 0;
  for (let i = 0; i < KINGDOM_PRESTIGE_THRESHOLDS.length; i += 1) {
    if (points >= KINGDOM_PRESTIGE_THRESHOLDS[i]) tier = i;
  }
  return tier;
}

function emptyHeatmap(): number[][] {
  return Array.from({ length: 7 }, () => Array.from({ length: 24 }, () => 0));
}

async function readLive(): Promise<StatsPayload["live"]> {
  type StatusRow = {
    online_count: number;
    max_players: number | null;
    tps?: number | null;
    updated_at: Date;
  };
  let rows: StatusRow[];
  try {
    rows = await query<StatusRow>(
      "SELECT online_count, max_players, tps, updated_at FROM server_status ORDER BY updated_at DESC LIMIT 1",
    );
  } catch {
    rows = await query<StatusRow>(
      "SELECT online_count, max_players, updated_at FROM server_status ORDER BY updated_at DESC LIMIT 1",
    );
  }
  const row = rows[0];
  if (!row) {
    return { available: false, online: null, max: null, tps: null, updatedAt: null };
  }
  const updatedAt = new Date(row.updated_at);
  const stale = Date.now() - updatedAt.getTime() > 3 * 60_000;
  if (stale) {
    return { available: false, online: null, max: null, tps: null, updatedAt: updatedAt.toISOString() };
  }
  return {
    available: true,
    online: toNumber(row.online_count),
    max: row.max_players == null ? null : toNumber(row.max_players),
    tps: row.tps == null ? null : toNumber(row.tps),
    updatedAt: updatedAt.toISOString(),
  };
}

async function readPlayers(): Promise<StatsPayload["players"]> {
  const weekAgo = Math.floor(Date.now() / 1000) - 7 * 86_400;
  const [agg, deaths] = await Promise.all([
    query<{
      unique_players: number | string | null;
      playtime: number | string | null;
      kills: number | string | null;
      deaths: number | string | null;
      reactions: number | string | null;
      newcomers: number | string | null;
    }>(
      `SELECT COUNT(*) AS unique_players,
              COALESCE(SUM(playtime), 0) AS playtime,
              COALESCE(SUM(kills), 0) AS kills,
              COALESCE(SUM(deaths), 0) AS deaths,
              COALESCE(SUM(chat_reactions), 0) AS reactions,
              COALESCE(SUM(CASE WHEN created_at >= :weekAgo THEN 1 ELSE 0 END), 0) AS newcomers
       FROM players
       WHERE ${EXCLUDE_PLAYERS}`,
      { weekAgo },
    ),
    query<{ world: string | null; total: number | string }>(
      `SELECT COALESCE(last_death_world, 'inconnu') AS world, COUNT(*) AS total
       FROM players
       WHERE last_death > 0 AND ${EXCLUDE_PLAYERS}
       GROUP BY COALESCE(last_death_world, 'inconnu')
       ORDER BY total DESC`,
    ),
  ]);
  const row = agg[0];
  return {
    available: true,
    unique: toNumber(row?.unique_players),
    totalPlaytime: toNumber(row?.playtime),
    totalKills: toNumber(row?.kills),
    totalDeaths: toNumber(row?.deaths),
    totalChatReactions: toNumber(row?.reactions),
    newLast7Days: toNumber(row?.newcomers),
    lastDeathByWorld: deaths.map((entry) => ({
      name: entry.world ?? "inconnu",
      value: toNumber(entry.total),
    })),
  };
}

async function readEconomy(): Promise<StatsPayload["economy"]> {
  const [cantox, banks, hdv, shop] = await Promise.all([
    query<{ total: number | string | null }>(
      `SELECT COALESCE(SUM(balance), 0) AS total FROM players WHERE ${EXCLUDE_PLAYERS}`,
    ),
    safe(() =>
      query<{ total: number | string | null }>(
        `SELECT COALESCE(SUM(f.balance), 0) AS total FROM factions f WHERE ${EXCLUDE_FACTIONS}`,
      ),
    ),
    safe(() =>
      query<{
        active_count: number | string | null;
        sold_count: number | string | null;
        listed_value: number | string | null;
      }>(
        `SELECT COALESCE(SUM(CASE WHEN buyer_uuid IS NULL AND expires_at > UNIX_TIMESTAMP() THEN 1 ELSE 0 END), 0) AS active_count,
                COALESCE(SUM(CASE WHEN buyer_uuid IS NOT NULL THEN 1 ELSE 0 END), 0) AS sold_count,
                COALESCE(SUM(CASE WHEN buyer_uuid IS NULL AND expires_at > UNIX_TIMESTAMP() THEN price_per_unit * quantity ELSE 0 END), 0) AS listed_value
         FROM auction_listings`,
      ),
    ),
    safe(() =>
      query<{ sold: number | string | null; bought: number | string | null }>(
        `SELECT COALESCE(SUM(sold_qty), 0) AS sold, COALESCE(SUM(bought_qty), 0) AS bought
         FROM shop_daily_limits`,
      ),
    ),
  ]);

  return {
    available: true,
    cantoxCirculation: toNumber(cantox[0]?.total),
    kingdomBanks: toNumber(banks?.[0]?.total),
    hdvActive: toNumber(hdv?.[0]?.active_count),
    hdvSold: toNumber(hdv?.[0]?.sold_count),
    hdvListedValue: toNumber(hdv?.[0]?.listed_value),
    shopSoldQty: toNumber(shop?.[0]?.sold),
    shopBoughtQty: toNumber(shop?.[0]?.bought),
    couronnes: null,
  };
}

async function readKingdoms(): Promise<StatsPayload["kingdoms"]> {
  const [listRows, claims, heritage, diplomacy] = await Promise.all([
    safe(() =>
      query<{
        id: number;
        name: string;
        tag: string;
        member_count: number | string;
        claim_count: number | string;
        balance: number | string;
        prestige: number | string | null;
      }>(
        `SELECT f.id, f.name, f.tag, f.balance, COALESCE(f.prestige, 0) AS prestige,
                COUNT(DISTINCT fm.player_uuid) AS member_count,
                COALESCE(MAX(cc.claim_count), 0) AS claim_count
         FROM factions f
         LEFT JOIN faction_members fm ON fm.faction_id = f.id
         LEFT JOIN (
           SELECT faction_id, COUNT(*) AS claim_count FROM claims GROUP BY faction_id
         ) cc ON cc.faction_id = f.id
         WHERE ${EXCLUDE_FACTIONS}
         GROUP BY f.id
         ORDER BY claim_count DESC, f.name ASC
         LIMIT 200`,
      ),
    ).then(async (rows) => {
      if (rows) return rows;
      return query<{
        id: number;
        name: string;
        tag: string;
        member_count: number | string;
        claim_count: number | string;
        balance: number | string;
        prestige: number | string | null;
      }>(
        `SELECT f.id, f.name, f.tag, f.balance, 0 AS prestige,
                COUNT(DISTINCT fm.player_uuid) AS member_count,
                COALESCE(MAX(cc.claim_count), 0) AS claim_count
         FROM factions f
         LEFT JOIN faction_members fm ON fm.faction_id = f.id
         LEFT JOIN (
           SELECT faction_id, COUNT(*) AS claim_count FROM claims GROUP BY faction_id
         ) cc ON cc.faction_id = f.id
         WHERE ${EXCLUDE_FACTIONS}
         GROUP BY f.id
         ORDER BY claim_count DESC, f.name ASC
         LIMIT 200`,
      );
    }),
    safe(() =>
      query<{ claims: number | string | null; reinforced: number | string | null }>(
        `SELECT COUNT(*) AS claims,
                COALESCE(SUM(CASE WHEN pasdic = 1 THEN 1 ELSE 0 END), 0) AS reinforced
         FROM claims`,
      ),
    ),
    safe(() => query<{ total: number | string }>("SELECT COUNT(*) AS total FROM heritage_chunks")),
    safe(() =>
      query<{ kind: string; total: number | string }>(
        `SELECT type AS kind, COUNT(*) AS total FROM diplomacy GROUP BY type`,
      ),
    ),
  ]);

  const list: KingdomStat[] = listRows.map((row) => ({
    id: Number(row.id),
    name: row.name,
    tag: row.tag,
    members: toNumber(row.member_count),
    claims: toNumber(row.claim_count),
    balance: toNumber(row.balance),
    prestige: toNumber(row.prestige),
  }));

  const diplomacyMap = new Map((diplomacy ?? []).map((row) => [row.kind.toLowerCase(), toNumber(row.total)]));

  return {
    available: true,
    count: list.length,
    members: list.reduce((sum, kingdom) => sum + kingdom.members, 0),
    claims: toNumber(claims?.[0]?.claims) || list.reduce((sum, kingdom) => sum + kingdom.claims, 0),
    reinforcedClaims: toNumber(claims?.[0]?.reinforced),
    heritage: toNumber(heritage?.[0]?.total),
    alliances: diplomacyMap.get("alliance") ?? 0,
    wars: diplomacyMap.get("war") ?? 0,
    list,
  };
}

async function readWorlds(): Promise<StatsPayload["worlds"]> {
  const [claims, spawners, homes] = await Promise.all([
    safe(() =>
      query<{ world: string; claims: number | string; reinforced: number | string }>(
        `SELECT world, COUNT(*) AS claims,
                COALESCE(SUM(CASE WHEN pasdic = 1 THEN 1 ELSE 0 END), 0) AS reinforced
         FROM claims GROUP BY world`,
      ),
    ),
    safe(() =>
      query<{ world: string; total: number | string }>(
        `SELECT world, COUNT(*) AS total FROM spawners GROUP BY world`,
      ),
    ),
    safe(() =>
      query<{ world: string; total: number | string }>(
        `SELECT world, COUNT(*) AS total FROM homes GROUP BY world`,
      ),
    ),
  ]);

  const claimMap = new Map((claims ?? []).map((row) => [row.world, row]));
  const spawnerMap = new Map((spawners ?? []).map((row) => [row.world, toNumber(row.total)]));
  const homeMap = new Map((homes ?? []).map((row) => [row.world, toNumber(row.total)]));

  const worlds: StatsPayload["worlds"] = S1_WORLDS.map((entry) => ({
    id: entry.id,
    world: entry.world,
    label: entry.label,
    claims: toNumber(claimMap.get(entry.world)?.claims),
    reinforced: toNumber(claimMap.get(entry.world)?.reinforced),
    spawners: spawnerMap.get(entry.world) ?? 0,
    homes: homeMap.get(entry.world) ?? 0,
    occupancy: null,
  }));

  const known = new Set<string>(S1_WORLDS.map((entry) => entry.world));
  const extras = new Set<string>([
    ...(claims ?? []).map((row) => row.world),
    ...(spawners ?? []).map((row) => row.world),
    ...(homes ?? []).map((row) => row.world),
  ]);
  for (const world of extras) {
    if (known.has(world)) continue;
    worlds.push({
      id: "legacy",
      world,
      label: world.replace(/_/g, " "),
      claims: toNumber(claimMap.get(world)?.claims),
      reinforced: toNumber(claimMap.get(world)?.reinforced),
      spawners: spawnerMap.get(world) ?? 0,
      homes: homeMap.get(world) ?? 0,
      occupancy: null,
    });
  }
  return worlds;
}

async function readVotes(): Promise<StatsPayload["votes"]> {
  const [total, bySite] = await Promise.all([
    query<{ total: number | string }>("SELECT COUNT(*) AS total FROM votes"),
    query<{ site: string; total: number | string }>(
      `SELECT site, COUNT(*) AS total FROM votes GROUP BY site ORDER BY total DESC`,
    ),
  ]);
  return {
    available: true,
    total: toNumber(total[0]?.total),
    bySite: bySite.map((row) => ({ name: row.site, value: toNumber(row.total) })),
  };
}

async function readDiscord(): Promise<StatsPayload["discord"]> {
  const rows = await query<{ total: number | string }>("SELECT COUNT(*) AS total FROM discord_links");
  return { available: true, links: toNumber(rows[0]?.total) };
}

async function readChat(): Promise<StatsPayload["chat"]> {
  const [total, bySource, heat] = await Promise.all([
    query<{ total: number | string }>("SELECT COUNT(*) AS total FROM web_chat_messages"),
    query<{ source: string; total: number | string }>(
      `SELECT source, COUNT(*) AS total FROM web_chat_messages GROUP BY source ORDER BY total DESC`,
    ),
    query<{ dow: number | string; hour: number | string; total: number | string }>(
      `SELECT WEEKDAY(created_at) AS dow, HOUR(created_at) AS hour, COUNT(*) AS total
       FROM web_chat_messages
       WHERE created_at >= DATE_SUB(NOW(), INTERVAL 28 DAY)
       GROUP BY WEEKDAY(created_at), HOUR(created_at)`,
    ),
  ]);
  const heatmap = emptyHeatmap();
  let filled = 0;
  for (const row of heat) {
    const day = toNumber(row.dow);
    const hour = toNumber(row.hour);
    if (day < 0 || day > 6 || hour < 0 || hour > 23) continue;
    heatmap[day][hour] = toNumber(row.total);
    filled += toNumber(row.total);
  }
  return {
    available: true,
    total: toNumber(total[0]?.total),
    bySource: bySource.map((row) => ({ name: row.source, value: toNumber(row.total) })),
    heatmap,
    heatmapEmpty: filled === 0,
  };
}

async function readSpawners(): Promise<StatsPayload["spawners"]> {
  const [total, byTier, byMob] = await Promise.all([
    query<{ total: number | string }>("SELECT COUNT(*) AS total FROM spawners"),
    query<{ tier: number | string; total: number | string }>(
      `SELECT tier, COUNT(*) AS total FROM spawners GROUP BY tier ORDER BY tier ASC`,
    ),
    query<{ mob_type: string; total: number | string }>(
      `SELECT mob_type, COUNT(*) AS total FROM spawners GROUP BY mob_type ORDER BY total DESC LIMIT 12`,
    ),
  ]);
  return {
    available: true,
    total: toNumber(total[0]?.total),
    byTier: byTier.map((row) => ({ name: `Palier ${toNumber(row.tier)}`, value: toNumber(row.total) })),
    byMob: byMob.map((row) => ({ name: row.mob_type, value: toNumber(row.total) })),
  };
}

async function readPrestige(kingdoms: KingdomStat[]): Promise<StatsPayload["prestige"]> {
  const playerByTier = [0, 0, 0, 0, 0, 0, 0];
  const kingdomByTier = [0, 0, 0, 0, 0, 0];
  let playerPoints = 0;
  const rows = await query<{ points: number | string | null }>(
    `SELECT COALESCE(pp.points, 0) AS points
     FROM players p
     LEFT JOIN player_prestige pp ON pp.uuid = p.uuid
     WHERE ${EXCLUDE_PLAYERS_P}`,
  );
  for (const row of rows) {
    const points = toNumber(row.points);
    playerPoints += points;
    playerByTier[playerTier(points)] += 1;
  }
  for (const kingdom of kingdoms) {
    kingdomByTier[kingdomTier(kingdom.prestige)] += 1;
  }
  return { available: true, playerPoints, playerByTier, kingdomByTier };
}

async function readBounties(): Promise<StatsPayload["bounties"]> {
  const rows = await query<{ total: number | string; promised: number | string | null }>(
    `SELECT COUNT(*) AS total, COALESCE(SUM(reward), 0) AS promised FROM wanted WHERE active = 1`,
  );
  return {
    available: true,
    count: toNumber(rows[0]?.total),
    promised: toNumber(rows[0]?.promised),
  };
}

async function readSnapshots(): Promise<StatsPayload["snapshots"]> {
  const empty = emptySeries(14);
  const rows = await query<{
    snapshot_date: string;
    playtime: number | string | null;
    cantox: number | string | null;
    kills: number | string | null;
    deaths: number | string | null;
    votes: number | string | null;
  }>(
    `SELECT DATE_FORMAT(snapshot_date, '%Y-%m-%d') AS snapshot_date,
            COALESCE(SUM(playtime), 0) AS playtime,
            COALESCE(SUM(balance), 0) AS cantox,
            COALESCE(SUM(kills), 0) AS kills,
            COALESCE(SUM(deaths), 0) AS deaths,
            COALESCE(SUM(total_votes), 0) AS votes
     FROM ${SNAPSHOTS_TABLE}
     GROUP BY snapshot_date
     ORDER BY snapshot_date ASC
     LIMIT 90`,
  );
  if (rows.length === 0) {
    return {
      available: false,
      playtime: empty,
      cantox: empty,
      kills: empty,
      deaths: empty,
      votes: empty,
    };
  }
  const dates = rows.map((row) => row.snapshot_date);
  const series = (pick: (row: (typeof rows)[number]) => number): TimeSeries => {
    const values = rows.map(pick);
    return { dates, values, empty: values.every((value) => value === 0) };
  };
  return {
    available: true,
    playtime: series((row) => toNumber(row.playtime)),
    cantox: series((row) => toNumber(row.cantox)),
    kills: series((row) => toNumber(row.kills)),
    deaths: series((row) => toNumber(row.deaths)),
    votes: series((row) => toNumber(row.votes)),
  };
}

async function readTop(
  column: "playtime" | "balance" | "kills" | "deaths",
): Promise<RankedPlayer[]> {
  const rows = await query<{ uuid: string; username: string; value: number | string }>(
    `SELECT uuid, username, ${column} AS value FROM players
     WHERE ${EXCLUDE_PLAYERS}
     ORDER BY ${column} DESC, username ASC LIMIT 10`,
  );
  return rows.map((row) => ({
    uuid: row.uuid,
    username: row.username,
    value: toNumber(row.value),
  }));
}

async function readTopVotes(): Promise<RankedPlayer[]> {
  const rows = await query<{ uuid: string; username: string; value: number | string }>(
    `SELECT player_uuid AS uuid, player_name AS username, total_votes AS value
     FROM vote_stats
     WHERE ${publicRankingExcludeSql("player_name", "player_uuid")}
     ORDER BY total_votes DESC, player_name ASC LIMIT 10`,
  );
  return rows.map((row) => ({
    uuid: row.uuid,
    username: row.username,
    value: toNumber(row.value),
  }));
}

async function readRecord(column: "kill_streak" | "deaths"): Promise<RankedPlayer | null> {
  const rows = await query<{ uuid: string; username: string; value: number | string }>(
    `SELECT uuid, username, ${column} AS value FROM players
     WHERE ${EXCLUDE_PLAYERS}
     ORDER BY ${column} DESC, username ASC LIMIT 1`,
  );
  const row = rows[0];
  return row ? { uuid: row.uuid, username: row.username, value: toNumber(row.value) } : null;
}

export function emptyStatsPayload(): StatsPayload {
  const series = emptySeries(14);
  return {
    generatedAt: new Date().toISOString(),
    live: { available: false, online: null, max: null, tps: null, updatedAt: null },
    players: {
      available: false,
      unique: 0,
      totalPlaytime: 0,
      totalKills: 0,
      totalDeaths: 0,
      totalChatReactions: 0,
      newLast7Days: 0,
      lastDeathByWorld: [],
    },
    economy: {
      available: false,
      cantoxCirculation: 0,
      kingdomBanks: 0,
      hdvActive: 0,
      hdvSold: 0,
      hdvListedValue: 0,
      shopSoldQty: 0,
      shopBoughtQty: 0,
      couronnes: null,
    },
    kingdoms: {
      available: false,
      count: 0,
      members: 0,
      claims: 0,
      reinforcedClaims: 0,
      heritage: 0,
      alliances: 0,
      wars: 0,
      list: [],
    },
    worlds: S1_WORLDS.map((entry) => ({
      id: entry.id,
      world: entry.world,
      label: entry.label,
      claims: 0,
      reinforced: 0,
      spawners: 0,
      homes: 0,
      occupancy: null,
    })),
    votes: { available: false, total: 0, bySite: [] },
    discord: { available: false, links: 0 },
    chat: {
      available: false,
      total: 0,
      bySource: [],
      heatmap: emptyHeatmap(),
      heatmapEmpty: true,
    },
    spawners: { available: false, total: 0, byTier: [], byMob: [] },
    prestige: {
      available: false,
      playerPoints: 0,
      playerByTier: [0, 0, 0, 0, 0, 0, 0],
      kingdomByTier: [0, 0, 0, 0, 0, 0],
    },
    bounties: { available: false, count: 0, promised: 0 },
    snapshots: {
      available: false,
      playtime: series,
      cantox: series,
      kills: series,
      deaths: series,
      votes: series,
    },
    tops: { playtime: null, cantox: null, kills: null, deaths: null, votes: null },
    records: { killStreak: null, deaths: null },
    sessions: { available: false, count: null },
    kingdomBoards: { pvp: null, build: null, economie: null, events: null },
  };
}

export async function getStatsPayload(): Promise<StatsPayload> {
  try {
    return await cachedQuery(["stats-payload"], 20, loadStatsPayload);
  } catch {
    return emptyStatsPayload();
  }
}

async function loadStatsPayload(): Promise<StatsPayload> {
    const payload = emptyStatsPayload();
    payload.generatedAt = new Date().toISOString();

    const [
      live,
      players,
      economy,
      kingdoms,
      worlds,
      votes,
      discord,
      chat,
      spawners,
      bounties,
      snapshots,
      topPlaytime,
      topCantox,
      topKills,
      topDeaths,
      topVotes,
      streak,
      deathsRecord,
    ] = await Promise.all([
      safe(() => readLive()),
      safe(() => readPlayers()),
      safe(() => readEconomy()),
      safe(() => readKingdoms()),
      safe(() => readWorlds()),
      safe(() => readVotes()),
      safe(() => readDiscord()),
      safe(() => readChat()),
      safe(() => readSpawners()),
      safe(() => readBounties()),
      safe(() => readSnapshots()),
      safe(() => readTop("playtime")),
      safe(() => readTop("balance")),
      safe(() => readTop("kills")),
      safe(() => readTop("deaths")),
      safe(() => readTopVotes()),
      safe(() => readRecord("kill_streak")),
      safe(() => readRecord("deaths")),
    ]);

    if (live) payload.live = live;
    if (players) payload.players = players;
    if (economy) payload.economy = economy;
    if (kingdoms) payload.kingdoms = kingdoms;
    if (worlds) payload.worlds = worlds;
    if (votes) payload.votes = votes;
    if (discord) payload.discord = discord;
    if (chat) payload.chat = chat;
    if (spawners) payload.spawners = spawners;
    if (bounties) payload.bounties = bounties;
    if (snapshots) payload.snapshots = snapshots;
    payload.tops = {
      playtime: topPlaytime,
      cantox: topCantox,
      kills: topKills,
      deaths: topDeaths,
      votes: topVotes,
    };
    payload.records = {
      killStreak: streak,
      deaths: deathsRecord,
    };

    const prestige = kingdoms ? await safe(() => readPrestige(kingdoms.list)) : null;
    if (prestige) payload.prestige = prestige;

    return payload;
}
