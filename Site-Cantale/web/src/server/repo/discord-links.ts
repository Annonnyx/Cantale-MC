import { isFloodgateUuid } from "@/lib/bedrock";
import { cachedQuery } from "../cache";
import { query } from "../db";

/**
 * Table `discord_links` du plugin CANTALE — lecture seule.
 * Alimentée par la commande Discord /link (SlashCommandManager.handleLink).
 * Java et Bedrock Floodgate partagent cette table : l'UUID stocké est celui
 * du compte en jeu (Floodgate pour Bedrock, jamais un UUID Java hors-ligne).
 */

export type MinecraftLink = {
  discordId: string;
  uuid: string;
  /** Pseudo Minecraft via jointure players — null si le joueur est inconnu. */
  username: string | null;
  /** unix secondes. */
  linkedAt: number;
  /** UUID Floodgate (Bedrock) — même flux /link que Java. */
  bedrock: boolean;
};

type LinkRow = {
  discord_id: string;
  uuid: string;
  username: string | null;
  linked_at: number;
};

/** Liaison Discord → compte Minecraft, si elle existe. */
export async function getMinecraftLinkByDiscordId(discordId: string): Promise<MinecraftLink | null> {
  const id = discordId.trim();
  if (!id) return null;
  return cachedQuery(["mc-link-v2", id], 30, async () => {
    const rows = await query<LinkRow>(
      `SELECT dl.discord_id, dl.uuid, p.username, dl.linked_at
       FROM discord_links dl
       LEFT JOIN players p ON p.uuid = dl.uuid
       WHERE dl.discord_id = :discordId
       LIMIT 1`,
      { discordId: id },
    );
    const row = rows[0];
    if (!row) return null;
    let username = row.username;
    if (!username) {
      try {
        const named = await query<{ player_name: string | null }>(
          `SELECT player_name FROM link_codes
           WHERE uuid = :uuid AND player_name IS NOT NULL AND player_name <> ''
           ORDER BY created_at DESC
           LIMIT 1`,
          { uuid: row.uuid },
        );
        username = named[0]?.player_name ?? null;
      } catch {
        username = null;
      }
    }
    return {
      discordId: row.discord_id,
      uuid: row.uuid,
      username,
      linkedAt: Number(row.linked_at),
      bedrock: isFloodgateUuid(row.uuid),
    };
  });
}
