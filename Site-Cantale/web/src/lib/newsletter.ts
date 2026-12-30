/** Constantes newsletter partagées client / serveur. Aucun secret ici. */

export const NEWSLETTER_EMAIL_MAX = 254;
export const NEWSLETTER_SUBJECT_MAX = 180;
export const NEWSLETTER_SUBJECT_MIN = 3;
export const NEWSLETTER_BODY_MAX = 20_000;
export const NEWSLETTER_BODY_MIN = 10;
export const NEWSLETTER_CONFIRM_TTL_SEC = 48 * 60 * 60;
export const NEWSLETTER_SEND_COOLDOWN_SEC = 10 * 60;
export const NEWSLETTER_SEND_MAX_PER_DAY = 6;
export const NEWSLETTER_BATCH_SIZE = 40;

export const NEWSLETTER_STATUSES = ["pending", "confirmed", "unsubscribed"] as const;
export type NewsletterStatus = (typeof NEWSLETTER_STATUSES)[number];

export const NEWSLETTER_SOURCES = ["newsletter", "partenariat", "recrutement"] as const;
export type NewsletterSource = (typeof NEWSLETTER_SOURCES)[number];

export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

export function normalizeEmail(value: string): string {
  return value.trim().toLowerCase();
}

export function isValidEmail(value: string): boolean {
  const email = normalizeEmail(value);
  return email.length >= 5 && email.length <= NEWSLETTER_EMAIL_MAX && EMAIL_PATTERN.test(email);
}

export function isNewsletterStatus(value: string): value is NewsletterStatus {
  return (NEWSLETTER_STATUSES as readonly string[]).includes(value);
}

export function isNewsletterSource(value: string): value is NewsletterSource {
  return (NEWSLETTER_SOURCES as readonly string[]).includes(value);
}

export function newsletterStatusLabel(status: NewsletterStatus): string {
  switch (status) {
    case "pending":
      return "En attente";
    case "confirmed":
      return "Confirmé";
    case "unsubscribed":
      return "Désinscrit";
  }
}
