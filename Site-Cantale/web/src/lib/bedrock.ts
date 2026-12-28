/**
 * Identité Floodgate côté site.
 * UUID Bedrock : bits de poids fort à 0, XUID dans les bits de poids faible.
 * Préfixe de pseudo souvent `.`.
 */

const UUID_RE =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function normalizeUuid(raw: string): string | null {
  const trimmed = raw.trim().toLowerCase();
  if (UUID_RE.test(trimmed)) return trimmed;
  const nodash = trimmed.replace(/-/g, "");
  if (!/^[0-9a-f]{32}$/.test(nodash)) return null;
  return `${nodash.slice(0, 8)}-${nodash.slice(8, 12)}-${nodash.slice(12, 16)}-${nodash.slice(16, 20)}-${nodash.slice(20)}`;
}

/** True si l'UUID suit le format Floodgate (`mostSignificantBits == 0`). */
export function isFloodgateUuid(raw: string): boolean {
  const uuid = normalizeUuid(raw);
  if (!uuid) return false;
  return uuid.replace(/-/g, "").slice(0, 16) === "0000000000000000";
}

/** XUID décimal extrait d'un UUID Floodgate, ou null. */
export function floodgateXuid(raw: string): string | null {
  const uuid = normalizeUuid(raw);
  if (!uuid || !isFloodgateUuid(uuid)) return null;
  const lsb = uuid.replace(/-/g, "").slice(16);
  try {
    return BigInt(`0x${lsb}`).toString(10);
  } catch {
    return null;
  }
}

/** Retire le préfixe Floodgate courant (souvent `.`). */
export function stripBedrockPrefix(username: string): string {
  const name = username.trim();
  if (name.startsWith(".")) return name.slice(1);
  return name;
}

export function bedrockDisplayName(username: string | null | undefined): string {
  const name = username?.trim() ?? "";
  return name || "Joueur Bedrock";
}
