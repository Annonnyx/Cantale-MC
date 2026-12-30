import { createHmac, timingSafeEqual } from "node:crypto";
import { env } from "./env";
import { NEWSLETTER_CONFIRM_TTL_SEC, normalizeEmail } from "@/lib/newsletter";

export type NewsletterTokenPurpose = "confirm" | "unsubscribe";

function sign(payload: string, secret: string): string {
  return createHmac("sha256", secret).update(payload).digest("base64url");
}

function encodeEmail(email: string): string {
  return Buffer.from(normalizeEmail(email), "utf8").toString("base64url");
}

function decodeEmail(encoded: string): string | null {
  try {
    const email = Buffer.from(encoded, "base64url").toString("utf8");
    return email.includes("@") ? normalizeEmail(email) : null;
  } catch {
    return null;
  }
}

/**
 * Jeton signé HMAC (AUTH_SECRET). Confirmation : 48 h. Désinscription : sans
 * expiration, pour que les anciens e-mails restent utilisables.
 */
export function createNewsletterToken(
  purpose: NewsletterTokenPurpose,
  email: string,
  nowSec: number = Math.floor(Date.now() / 1000),
): string | null {
  const secret = env.authSecret;
  if (!secret) return null;
  const exp = purpose === "confirm" ? nowSec + NEWSLETTER_CONFIRM_TTL_SEC : 0;
  const payload = `${purpose}.${encodeEmail(email)}.${exp}`;
  return `${payload}.${sign(payload, secret)}`;
}

export function readNewsletterToken(
  token: string | null | undefined,
  expected: NewsletterTokenPurpose,
  nowSec: number = Math.floor(Date.now() / 1000),
): { email: string } | null {
  const secret = env.authSecret;
  if (!secret || !token) return null;
  const parts = token.split(".");
  if (parts.length !== 4) return null;
  const [purpose, encodedEmail, expRaw, signature] = parts;
  if (purpose !== expected) return null;
  const payload = `${purpose}.${encodedEmail}.${expRaw}`;
  const expectedSig = sign(payload, secret);
  const a = Buffer.from(signature);
  const b = Buffer.from(expectedSig);
  if (a.length !== b.length || !timingSafeEqual(a, b)) return null;
  const exp = Number.parseInt(expRaw, 10);
  if (!Number.isFinite(exp)) return null;
  if (purpose === "confirm" && exp < nowSec) return null;
  const email = decodeEmail(encodedEmail);
  if (!email) return null;
  return { email };
}

export function publicSiteOrigin(): string {
  return env.authUrl ?? "https://www.cantale.world";
}

export function newsletterConfirmUrl(email: string): string | null {
  const token = createNewsletterToken("confirm", email);
  if (!token) return null;
  return `${publicSiteOrigin()}/newsletter/confirm?token=${encodeURIComponent(token)}`;
}

export function newsletterUnsubscribeUrl(email: string): string | null {
  const token = createNewsletterToken("unsubscribe", email);
  if (!token) return null;
  return `${publicSiteOrigin()}/newsletter/unsubscribe?token=${encodeURIComponent(token)}`;
}
