import { cachedQuery } from "../cache";
import { query } from "../db";
import { isMissingSqlObject } from "../sql-missing";

/**
 * Table `diplomacy` du plugin — lecture seule.
 * Types publics : `alliance` et `war` (permanents). Les propositions en
 * attente restent hors vitrine.
 */

export type DiplomacyKind = "alliance" | "war";

export type DiplomacyRelation = {
  kind: DiplomacyKind;
  factionId: number;
  name: string;
  tag: string;
};

export type KingdomDiplomacy = {
  available: boolean;
  alliances: DiplomacyRelation[];
  wars: DiplomacyRelation[];
};

type DiplomacyRow = {
  other_id: number;
  other_name: string;
  other_tag: string;
  type: string;
};

export async function getKingdomDiplomacy(factionId: number): Promise<KingdomDiplomacy> {
  if (!Number.isFinite(factionId) || factionId <= 0) {
    return { available: true, alliances: [], wars: [] };
  }

  return cachedQuery(["kingdom-diplomacy", String(factionId)], 20, async () => {
    try {
      const rows = await query<DiplomacyRow>(
        `SELECT
           CASE WHEN d.faction_id = :factionId THEN d.target_faction_id ELSE d.faction_id END AS other_id,
           CASE WHEN d.faction_id = :factionId THEN tf.name ELSE f.name END AS other_name,
           CASE WHEN d.faction_id = :factionId THEN tf.tag ELSE f.tag END AS other_tag,
           d.type
         FROM diplomacy d
         INNER JOIN factions f ON f.id = d.faction_id
         INNER JOIN factions tf ON tf.id = d.target_faction_id
         WHERE (d.faction_id = :factionId OR d.target_faction_id = :factionId)
           AND LOWER(d.type) IN ('alliance', 'war')
           AND (d.expires_at = 0 OR d.expires_at > UNIX_TIMESTAMP())`,
        { factionId },
      );

      const alliances = new Map<number, DiplomacyRelation>();
      const wars = new Map<number, DiplomacyRelation>();

      for (const row of rows) {
        const kind = row.type.toLowerCase() === "war" ? "war" : "alliance";
        const relation: DiplomacyRelation = {
          kind,
          factionId: Number(row.other_id),
          name: row.other_name,
          tag: row.other_tag,
        };
        if (kind === "war") wars.set(relation.factionId, relation);
        else alliances.set(relation.factionId, relation);
      }

      const byName = (a: DiplomacyRelation, b: DiplomacyRelation) =>
        a.name.localeCompare(b.name, "fr", { sensitivity: "base" });

      return {
        available: true,
        alliances: [...alliances.values()].sort(byName),
        wars: [...wars.values()].sort(byName),
      };
    } catch (error) {
      if (isMissingSqlObject(error)) {
        return { available: false, alliances: [], wars: [] };
      }
      throw error;
    }
  });
}
