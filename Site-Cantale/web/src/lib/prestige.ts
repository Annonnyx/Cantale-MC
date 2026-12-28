/**
 * Paliers S1 — miroir de `PrestigeRules.java`.
 * Seuils indicatifs, recalibrables en bêta.
 */

export const PLAYER_PRESTIGE_THRESHOLDS = [0, 500, 1_500, 3_500, 7_000, 12_000, 20_000] as const;
export const KINGDOM_PRESTIGE_THRESHOLDS = [0, 200, 600, 1_400, 2_800, 5_000] as const;

function tierFor(points: number, thresholds: readonly number[]): number {
  const value = Math.max(0, points);
  let tier = 0;
  for (let i = 1; i < thresholds.length; i += 1) {
    if (value >= thresholds[i]) tier = i;
  }
  return tier;
}

export function playerPrestigeTier(points: number): number {
  return tierFor(points, PLAYER_PRESTIGE_THRESHOLDS);
}

export function kingdomPrestigeTier(points: number): number {
  return tierFor(points, KINGDOM_PRESTIGE_THRESHOLDS);
}

export function nextKingdomPrestigeThreshold(points: number): number {
  const tier = kingdomPrestigeTier(points);
  if (tier >= KINGDOM_PRESTIGE_THRESHOLDS.length - 1) {
    return KINGDOM_PRESTIGE_THRESHOLDS[KINGDOM_PRESTIGE_THRESHOLDS.length - 1];
  }
  return KINGDOM_PRESTIGE_THRESHOLDS[tier + 1];
}

export function nextPlayerPrestigeThreshold(points: number): number {
  const tier = playerPrestigeTier(points);
  if (tier >= PLAYER_PRESTIGE_THRESHOLDS.length - 1) {
    return PLAYER_PRESTIGE_THRESHOLDS[PLAYER_PRESTIGE_THRESHOLDS.length - 1];
  }
  return PLAYER_PRESTIGE_THRESHOLDS[tier + 1];
}

/** Claims max = prestige royaume S1 (R0 = 40). */
export function kingdomMaxClaims(points: number): number {
  switch (kingdomPrestigeTier(points)) {
    case 1:
      return 60;
    case 2:
      return 80;
    case 3:
      return 100;
    case 4:
      return 130;
    case 5:
      return 160;
    default:
      return 40;
  }
}

export function formatKingdomPrestige(points: number): string {
  const formatted = new Intl.NumberFormat("fr-FR").format(Math.max(0, Math.floor(points)));
  return `R${kingdomPrestigeTier(points)} · ${formatted}`;
}

export function formatPlayerPrestige(points: number): string {
  const formatted = new Intl.NumberFormat("fr-FR").format(Math.max(0, Math.floor(points)));
  return `P${playerPrestigeTier(points)} · ${formatted}`;
}
