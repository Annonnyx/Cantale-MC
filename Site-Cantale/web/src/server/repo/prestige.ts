import { cachedQuery, reactCache } from "../cache";
import { query } from "../db";
import { isMissingSqlObject } from "../sql-missing";

/**
 * Tables `player_prestige` et colonne `factions.prestige` — lecture seule.
 * Si le schéma S1 n'est pas encore là, les lectures renvoient null plutôt
 * que d'inventer un palier.
 */

export type PlayerPrestige = {
  uuid: string;
  points: number;
};

function toPoints(value: number | string | null | undefined): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? Math.max(0, parsed) : 0;
}

export const getPlayerPrestige = reactCache(async (uuid: string): Promise<PlayerPrestige | null> => {
  const key = uuid.trim();
  if (!key) return null;
  return cachedQuery(["player-prestige", key.toLowerCase()], 20, async () => {
    try {
      const rows = await query<{ uuid: string; points: number | string | null }>(
        `SELECT uuid, COALESCE(points, 0) AS points
         FROM player_prestige
         WHERE uuid = :uuid
         LIMIT 1`,
        { uuid: key },
      );
      const row = rows[0];
      if (!row) return { uuid: key, points: 0 };
      return { uuid: row.uuid, points: toPoints(row.points) };
    } catch (error) {
      if (isMissingSqlObject(error)) return null;
      throw error;
    }
  });
});

/**
 * Prestige joueur pour un roster — map uuid → points.
 * Table absente → `null` (l'UI n'invente pas P0).
 */
export async function getPlayerPrestigeMap(
  uuids: string[],
): Promise<Map<string, number> | null> {
  const map = new Map<string, number>();
  const unique = [...new Set(uuids.map((uuid) => uuid.trim()).filter(Boolean))];
  if (unique.length === 0) return map;

  const params: Record<string, string> = {};
  const placeholders = unique.map((uuid, index) => {
    const key = `u${index}`;
    params[key] = uuid;
    return `:${key}`;
  });

  try {
    const rows = await query<{ uuid: string; points: number | string | null }>(
      `SELECT uuid, COALESCE(points, 0) AS points
       FROM player_prestige
       WHERE uuid IN (${placeholders.join(", ")})`,
      params,
    );
    for (const uuid of unique) {
      map.set(uuid.toLowerCase(), 0);
    }
    for (const row of rows) {
      map.set(row.uuid.toLowerCase(), toPoints(row.points));
    }
    return map;
  } catch (error) {
    if (isMissingSqlObject(error)) return null;
    throw error;
  }
}
