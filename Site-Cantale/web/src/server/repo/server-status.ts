import { cachedQuery } from "../cache";
import { query } from "../db";
import { probeGamePort, type GameReachability } from "./game-reachability";

export type ServerStatus = {
  online: number;
  max: number | null;
  updatedAt: string;
};

export type PublicServerStatus = {
  state: GameReachability;
  online: number | null;
  max: number | null;
  updatedAt: string | null;
};

type Row = {
  online_count: number;
  max_players: number | null;
  updated_at: Date;
};

/**
 * Dernier statut connu du serveur, alimenté par ServerStatusTask côté plugin.
 * Renvoie null si la table n'existe pas encore ou si la donnée est stale (> 3 min).
 */
export async function getServerStatus(): Promise<ServerStatus | null> {
  try {
    return await cachedQuery(["server-status"], 15, async () => {
      const rows = await query<Row>(
        "SELECT online_count, max_players, updated_at FROM server_status ORDER BY updated_at DESC LIMIT 1",
      );
      const row = rows[0];
      if (!row) return null;
      const updatedAt = new Date(row.updated_at);
      if (Date.now() - updatedAt.getTime() > 3 * 60_000) return null;
      return { online: row.online_count, max: row.max_players, updatedAt: updatedAt.toISOString() };
    });
  } catch {
    return null;
  }
}

/**
 * Statut public du jeu : le port Java tranche ouvert / hors ligne / injoignable.
 * Un heartbeat plugin encore frais compte comme ouvert si le site ne peut pas
 * joindre le port (pare-feu sortant), pour ne pas afficher un faux hors-ligne.
 */
export async function getPublicServerStatus(): Promise<PublicServerStatus> {
  const [heartbeat, reach] = await Promise.all([getServerStatus(), probeGamePort()]);

  if (reach === "open") {
    return {
      state: "open",
      online: heartbeat?.online ?? null,
      max: heartbeat?.max ?? null,
      updatedAt: heartbeat?.updatedAt ?? null,
    };
  }

  if (reach === "offline") {
    return { state: "offline", online: null, max: null, updatedAt: heartbeat?.updatedAt ?? null };
  }

  if (heartbeat) {
    return {
      state: "open",
      online: heartbeat.online,
      max: heartbeat.max,
      updatedAt: heartbeat.updatedAt,
    };
  }

  return { state: "unreachable", online: null, max: null, updatedAt: null };
}
