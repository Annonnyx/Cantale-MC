import type { ResultSetHeader, RowDataPacket } from "mysql2/promise";
import { inTransaction, query, type SqlValue } from "../db";
import { isMissingSqlObject } from "../sql-missing";
import { drawRoulettePrize, parisWeekId, spinsForRank, type RoulettePrize } from "@/lib/roulette";

const CREATE_SPINS = `
  CREATE TABLE IF NOT EXISTS shop_roulette_spins (
    id INT NOT NULL AUTO_INCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    week_id VARCHAR(16) NOT NULL,
    prize_id VARCHAR(32) NOT NULL,
    prize_label VARCHAR(64) NOT NULL,
    created_at INT NOT NULL,
    delivered INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_roulette_week (player_uuid, week_id)
  )
`;

async function execute(sql: string, params: Record<string, SqlValue> = {}): Promise<ResultSetHeader> {
  return (await query<never>(sql, params)) as unknown as ResultSetHeader;
}

async function ensureTable(): Promise<void> {
  await execute(CREATE_SPINS);
}

export type RouletteStatus = {
  weekId: string;
  used: number;
  allowed: number;
  rank: string;
  lastPrize: string | null;
};

type PlayerSubRow = {
  sub_rank: string | null;
  sub_until: number | null;
  roulette_rank: string | null;
  roulette_until: number | null;
};

function activeRank(row: PlayerSubRow | undefined, now: number): string {
  if (!row) return "NONE";
  const paid = (row.sub_until ?? 0) > now ? (row.sub_rank ?? "NONE") : "NONE";
  const roll = (row.roulette_until ?? 0) > now ? (row.roulette_rank ?? "NONE") : "NONE";
  const order = ["NONE", "AVENTURIER", "VIP", "CHEVRE"];
  return order.indexOf(paid.toUpperCase()) >= order.indexOf(roll.toUpperCase()) ? paid : roll;
}

export async function getRouletteStatus(uuid: string): Promise<RouletteStatus> {
  const weekId = parisWeekId();
  const now = Math.floor(Date.now() / 1000);
  try {
    await ensureTable();
    const players = await query<PlayerSubRow>(
      `SELECT sub_rank, sub_until, roulette_rank, roulette_until FROM players WHERE uuid = :uuid LIMIT 1`,
      { uuid },
    );
    const rank = activeRank(players[0], now);
    const counts = await query<{ n: number }>(
      `SELECT COUNT(*) AS n FROM shop_roulette_spins WHERE player_uuid = :uuid AND week_id = :weekId`,
      { uuid, weekId },
    );
    const last = await query<{ prize_label: string }>(
      `SELECT prize_label FROM shop_roulette_spins
       WHERE player_uuid = :uuid AND week_id = :weekId
       ORDER BY id DESC LIMIT 1`,
      { uuid, weekId },
    );
    return {
      weekId,
      used: Number(counts[0]?.n ?? 0),
      allowed: spinsForRank(rank),
      rank,
      lastPrize: last[0]?.prize_label ?? null,
    };
  } catch (error) {
    if (isMissingSqlObject(error)) {
      return { weekId, used: 0, allowed: 1, rank: "NONE", lastPrize: null };
    }
    throw error;
  }
}

export async function spinRoulette(uuid: string): Promise<{ prize: RoulettePrize; status: RouletteStatus }> {
  await ensureTable();
  return inTransaction(async (connection) => {
    const [players] = await connection.execute<(PlayerSubRow & RowDataPacket)[]>({
      sql: "SELECT sub_rank, sub_until, roulette_rank, roulette_until FROM players WHERE uuid = ? FOR UPDATE",
      timeout: 8000,
    }, [uuid]);
    if (!players[0]) throw new Error("Compte de jeu introuvable.");
    const weekId = parisWeekId();
    const now = Math.floor(Date.now() / 1000);
    const rank = activeRank(players[0], now);
    const allowed = spinsForRank(rank);
    const [rows] = await connection.execute<RowDataPacket[]>({
      sql: "SELECT COUNT(*) AS used FROM shop_roulette_spins WHERE player_uuid = ? AND week_id = ?",
      timeout: 8000,
    }, [uuid, weekId]);
    const used = Number(rows[0].used);
    if (used >= allowed) throw new Error("Plus de lancer cette semaine.");
    const prize = drawRoulettePrize(Math.floor(Math.random() * 1_000_000));
    await connection.execute({
      sql: "INSERT INTO shop_roulette_spins (player_uuid, week_id, prize_id, prize_label, created_at, delivered) VALUES (?, ?, ?, ?, ?, 0)",
      timeout: 8000,
    }, [uuid, weekId, prize.id, prize.label, now]);
    return { prize, status: { weekId, used: used + 1, allowed, rank, lastPrize: prize.label } };
  });
}
