import { requireLinked, getSessionUser } from "@/server/session";
import { getRouletteStatus, spinRoulette } from "@/server/repo/roulette";
import { ROULETTE_TABLE, formatChance } from "@/lib/roulette";

export const dynamic = "force-dynamic";

export async function GET() {
  const user = await getSessionUser();
  const table = ROULETTE_TABLE.map((prize) => ({
    ...prize,
    chance: formatChance(prize.weight),
  }));
  if (!user.mc) {
    return Response.json({
      linked: false,
      loggedIn: user.tier !== "anonymous",
      table,
    });
  }
  const status = await getRouletteStatus(user.mc.uuid);
  return Response.json({
    linked: true,
    loggedIn: true,
    username: user.mc.username,
    table,
    ...status,
  });
}

export async function POST() {
  const auth = await requireLinked();
  if (!auth.ok) return auth.response;
  try {
    const result = await spinRoulette(auth.user.mc!.uuid);
    return Response.json({
      ok: true,
      prize: result.prize,
      ...result.status,
    });
  } catch (error) {
    const message = error instanceof Error ? error.message : "Lancer impossible.";
    return Response.json({ error: message }, { status: 409 });
  }
}
