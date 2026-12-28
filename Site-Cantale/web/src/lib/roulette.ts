/**
 * Table roulette S1 — identique au plugin (`RouletteRules`).
 * Mêmes chances pour tous. Jamais de Cantox ni de diamants.
 */

export type RoulettePrize = {
  id: string;
  label: string;
  weight: number;
  kind: "couronnes" | "tag" | "cosmetic" | "vote_key" | "rank";
};

export const ROULETTE_TABLE: readonly RoulettePrize[] = [
  { id: "crowns_8", label: "8 Couronnes", weight: 28, kind: "couronnes" },
  { id: "crowns_15", label: "15 Couronnes", weight: 22, kind: "couronnes" },
  { id: "cosmetic_common", label: "Cosmétique commun", weight: 16, kind: "tag" },
  { id: "crowns_25", label: "25 Couronnes", weight: 12, kind: "couronnes" },
  { id: "tag_braise", label: "Tag Braise", weight: 8, kind: "tag" },
  { id: "crowns_45", label: "45 Couronnes", weight: 6, kind: "couronnes" },
  { id: "vote_key", label: "Cadeau du Roi", weight: 4, kind: "vote_key" },
  { id: "aura_forge", label: "Aura de forge", weight: 2, kind: "cosmetic" },
  { id: "aventurier_7", label: "Aventurier 7 jours", weight: 1, kind: "rank" },
  { id: "vip_7", label: "VIP 7 jours", weight: 1, kind: "rank" },
  { id: "mythic_cosmetic", label: "Cosmétique Mythique", weight: 1, kind: "cosmetic" },
];

export function rouletteTotalWeight(): number {
  return ROULETTE_TABLE.reduce((sum, prize) => sum + prize.weight, 0);
}

export function drawRoulettePrize(roll: number): RoulettePrize {
  const total = rouletteTotalWeight();
  let cursor = ((roll % total) + total) % total;
  for (const prize of ROULETTE_TABLE) {
    if (cursor < prize.weight) return prize;
    cursor -= prize.weight;
  }
  return ROULETTE_TABLE[0];
}

export function parisWeekId(now = new Date()): string {
  const paris = new Date(now.toLocaleString("en-US", { timeZone: "Europe/Paris" }));
  const day = paris.getDay();
  const diff = day === 0 ? 6 : day - 1;
  paris.setDate(paris.getDate() - diff);
  const year = paris.getFullYear();
  const month = String(paris.getMonth() + 1).padStart(2, "0");
  const date = String(paris.getDate()).padStart(2, "0");
  return `${year}-${month}-${date}`;
}

export function spinsForRank(rank: string | null | undefined): number {
  const value = (rank ?? "NONE").toUpperCase();
  if (value === "CHEVRE" || value === "GOAT") return 6;
  if (value === "VIP") return 4;
  if (value === "AVENTURIER") return 2;
  return 1;
}

export function formatChance(weight: number): string {
  return `${((weight / rouletteTotalWeight()) * 100).toFixed(1)} %`;
}
