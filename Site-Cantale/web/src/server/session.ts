import { createHmac, randomBytes, timingSafeEqual } from "node:crypto";
import { cookies } from "next/headers";
import { env } from "./env";
import {
  getGuildMemberRoles,
  getGuildOwnerId,
  mapDiscordCapabilities,
  type DiscordCapabilities,
  type DiscordUser,
} from "./discord";
import { getMinecraftLinkByDiscordId } from "./repo/discord-links";
import { getStaffMcRoleByUuid, isMcOwnerOrAdmin } from "./repo/staff";

/**
 * Session maison : cookie httpOnly signé en HMAC-SHA256 (AUTH_SECRET).
 * Pas de dépendance externe — le payload ne contient que le profil Discord
 * public (scope identify), jamais de token d'accès.
 */

export const SESSION_COOKIE = "cantale_session";
export const OAUTH_STATE_COOKIE = "cantale_oauth_state";

/** Durée de session : 30 jours. */
const SESSION_TTL_MS = 30 * 24 * 60 * 60 * 1000;
/** Durée de vie du state anti-CSRF OAuth : 10 minutes. */
const OAUTH_STATE_TTL_MS = 10 * 60 * 1000;

type SessionPayload = {
  user: DiscordUser;
  /** Expiration en millisecondes epoch. */
  exp: number;
};

function base64Url(input: Buffer | string): string {
  return Buffer.from(input).toString("base64url");
}

function sign(value: string, secret: string): string {
  return createHmac("sha256", secret).update(value).digest("base64url");
}

/** Sérialise et signe le payload de session. */
export function encodeSession(user: DiscordUser): string | null {
  const secret = env.authSecret;
  if (!secret) return null;
  const payload: SessionPayload = { user, exp: Date.now() + SESSION_TTL_MS };
  const body = base64Url(JSON.stringify(payload));
  return `${body}.${sign(body, secret)}`;
}

/** Vérifie la signature et l'expiration du cookie de session. */
export function decodeSession(value: string | undefined | null): DiscordUser | null {
  const secret = env.authSecret;
  if (!secret || !value) return null;
  const dot = value.lastIndexOf(".");
  if (dot <= 0) return null;
  const body = value.slice(0, dot);
  const signature = value.slice(dot + 1);
  const expected = sign(body, secret);
  const a = Buffer.from(signature);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !timingSafeEqual(a, b)) return null;
  try {
    const payload = JSON.parse(Buffer.from(body, "base64url").toString()) as SessionPayload;
    if (!payload.user?.id || typeof payload.exp !== "number" || payload.exp < Date.now()) {
      return null;
    }
    return payload.user;
  } catch {
    return null;
  }
}

/** Options communes des cookies d'auth. */
function cookieOptions(maxAgeMs: number) {
  return {
    httpOnly: true,
    sameSite: "lax" as const,
    secure: process.env.NODE_ENV === "production",
    path: "/",
    maxAge: Math.floor(maxAgeMs / 1000),
  };
}

export async function setSessionCookie(user: DiscordUser): Promise<void> {
  const encoded = encodeSession(user);
  if (!encoded) return;
  (await cookies()).set(SESSION_COOKIE, encoded, cookieOptions(SESSION_TTL_MS));
}

export async function clearSessionCookie(): Promise<void> {
  (await cookies()).set(SESSION_COOKIE, "", cookieOptions(0));
}

export function generateOAuthState(): string {
  return randomBytes(24).toString("base64url");
}

export async function setOAuthStateCookie(state: string): Promise<void> {
  (await cookies()).set(OAUTH_STATE_COOKIE, state, cookieOptions(OAUTH_STATE_TTL_MS));
}

export async function readOAuthStateCookie(): Promise<string | null> {
  return (await cookies()).get(OAUTH_STATE_COOKIE)?.value ?? null;
}

export async function clearOAuthStateCookie(): Promise<void> {
  (await cookies()).set(OAUTH_STATE_COOKIE, "", cookieOptions(0));
}

export type SessionData = { user: DiscordUser };

/** Extrait la valeur d'un cookie nommé depuis l'en-tête Cookie brut. */
function readNamedCookie(header: string | null | undefined, name: string): string | null {
  if (!header) return null;
  const parts = header.split(";");
  for (const part of parts) {
    const trimmed = part.trim();
    const eq = trimmed.indexOf("=");
    if (eq <= 0) continue;
    if (trimmed.slice(0, eq) !== name) continue;
    return trimmed.slice(eq + 1);
  }
  return null;
}

/** Session brute (profil Discord) ou null si visiteur anonyme. */
export async function getSession(): Promise<SessionData | null> {
  const value = (await cookies()).get(SESSION_COOKIE)?.value;
  const user = decodeSession(value);
  return user ? { user } : null;
}

/**
 * Identité Discord depuis le cookie de session uniquement — sans MySQL ni
 * appels bot. À utiliser pour les tickets web (recrutement / partenariats) :
 * `getSessionUser()` peut échouer (pool DB, rôles Discord) et un `.catch`
 * avalerait alors l'identité alors que le cookie est valide.
 *
 * Fallback : parse l'en-tête `Cookie` de la requête si `cookies()` Next
 * ne renvoie rien (cas rare sur certains handlers POST).
 */
export async function getSessionDiscordUser(request?: Request): Promise<DiscordUser | null> {
  try {
    const session = await getSession();
    if (session?.user) return session.user;
  } catch {
    // cookies() hors contexte → on tente le header
  }
  if (!request) return null;
  const raw = readNamedCookie(request.headers.get("cookie"), SESSION_COOKIE);
  return decodeSession(raw);
}

/** Libellé + mention pour les embeds ticket, ou message FR si anonyme. */
export function formatDiscordAccountLabel(user: DiscordUser | null): string {
  if (!user) return "Compte Discord non connecté";
  const display = user.globalName ?? user.username;
  return `${display} (<@${user.id}>)`;
}

/** Pseudo stable pour le nom de salon Discord (handle > display name). */
export function discordChannelNamePart(user: DiscordUser): string {
  return user.username || user.globalName || user.id;
}

export type SessionTier = "anonymous" | "discord" | "linked" | "leader";

export type SessionUser = {
  tier: SessionTier;
  discordUser: DiscordUser | null;
  /** Compte Minecraft lié, si la liaison existe en base. */
  mc: { uuid: string; username: string | null; bedrock: boolean } | null;
  capabilities: DiscordCapabilities;
};

const NO_CAPABILITIES: DiscordCapabilities = {
  isDirection: false,
  isDiscordAdmin: false,
  isLeader: false,
  hasFaction: false,
};

export type SessionIdentity = {
  discordUser: DiscordUser | null;
  mc: { uuid: string; username: string | null; bedrock: boolean } | null;
};

/**
 * Cookie + liaison Minecraft — sans appel API Discord.
 * Pour les pages publiques (classements, profil, header) où les rôles guild
 * ne servent pas : un GET Discord de 2–8 s ne doit pas bloquer le HTML.
 */
export async function getSessionIdentity(): Promise<SessionIdentity> {
  const session = await getSession();
  if (!session) return { discordUser: null, mc: null };
  const link = await getMinecraftLinkByDiscordId(session.user.id).catch(() => null);
  return {
    discordUser: session.user,
    mc: link ? { uuid: link.uuid, username: link.username, bedrock: link.bedrock } : null,
  };
}

/**
 * True si le Discord ID est dans la allowlist env
 * (ADMIN_DISCORD_ID(S) / OWNER_DISCORD_ID(S) / DIRECTION_DISCORD_ID(S)).
 */
export function isSiteAdminDiscordId(discordId: string | null | undefined): boolean {
  if (!discordId) return false;
  const allowed = env.adminDiscordIds;
  return allowed.length > 0 && allowed.includes(discordId);
}

/**
 * Utilisateur courant avec son palier d'accès :
 * anonymous → discord (connecté) → linked (compte MC lié) → leader (rôle leader).
 */
export async function getSessionUser(): Promise<SessionUser> {
  const session = await getSession();
  if (!session) {
    return { tier: "anonymous", discordUser: null, mc: null, capabilities: NO_CAPABILITIES };
  }

  const [link, roles, guildOwnerId] = await Promise.all([
    getMinecraftLinkByDiscordId(session.user.id).catch(() => null),
    getGuildMemberRoles(session.user.id),
    getGuildOwnerId().catch(() => null),
  ]);
  const capabilities = mapDiscordCapabilities(roles);
  if (guildOwnerId && guildOwnerId === session.user.id) {
    capabilities.isDirection = true;
  }
  const mc = link ? { uuid: link.uuid, username: link.username, bedrock: link.bedrock } : null;

  const tier: SessionTier = !mc ? "discord" : capabilities.isLeader ? "leader" : "linked";
  return { tier, discordUser: session.user, mc, capabilities };
}

export type AuthCheck =
  | { ok: true; user: SessionUser }
  | { ok: false; response: Response };

function jsonError(status: number, error: string): Response {
  return Response.json({ error }, { status });
}

/** Garde API : exige un compte Discord connecté ET lié à Minecraft. */
export async function requireLinked(): Promise<AuthCheck> {
  const user = await getSessionUser();
  if (user.tier === "anonymous") {
    return { ok: false, response: jsonError(401, "Connexion Discord requise.") };
  }
  if (!user.mc) {
    return { ok: false, response: jsonError(403, "Compte Minecraft non lié.") };
  }
  return { ok: true, user };
}

/** Garde API : exige le palier leader (compte lié + rôle leader Discord). */
export async function requireLeader(): Promise<AuthCheck> {
  const check = await requireLinked();
  if (!check.ok) return check;
  if (check.user.tier !== "leader") {
    return { ok: false, response: jsonError(403, "Rôle leader requis.") };
  }
  return check;
}

/**
 * Garde API / page : mêmes personnes que /admin —
 * allowlist env, Direction Discord, Admin Discord, Owner/Admin Minecraft.
 * Pas les modos ni le reste du staff.
 */
export async function requireSiteAdmin(): Promise<AuthCheck> {
  const user = await getSessionUser();
  if (user.tier === "anonymous" || !user.discordUser) {
    return { ok: false, response: jsonError(401, "Connexion Discord requise.") };
  }
  if (!(await canAccessSiteAdmin(user))) {
    return { ok: false, response: jsonError(403, "Accès admin refusé.") };
  }
  return { ok: true, user };
}

/**
 * Accès /admin + PASDIC carte (sans aller-retour DB).
 * Env IDs, Direction (fondateur / co-fondateur / directeur / owner guilde),
 * rôle Discord Admin. Pas modo / support / builder.
 */
export function isSiteAdmin(user: SessionUser | null | undefined): boolean {
  if (!user?.discordUser) return false;
  if (isSiteAdminDiscordId(user.discordUser.id)) return true;
  if (user.capabilities.isDirection) return true;
  if (user.capabilities.isDiscordAdmin) return true;
  return false;
}

/** isSiteAdmin + grade Minecraft OWNER ou ADMIN (player_permissions). */
export async function canAccessSiteAdmin(
  user: SessionUser | null | undefined,
): Promise<boolean> {
  if (isSiteAdmin(user)) return true;
  const uuid = user?.mc?.uuid;
  if (!uuid) return false;
  const role = await getStaffMcRoleByUuid(uuid).catch(() => null);
  return isMcOwnerOrAdmin(role);
}
