import type { ResultSetHeader } from "mysql2/promise";
import {
  isNewsletterSource,
  isNewsletterStatus,
  normalizeEmail,
  type NewsletterSource,
  type NewsletterStatus,
} from "@/lib/newsletter";
import { query, type SqlValue } from "../db";

/**
 * Newsletter site — tables web-only, créées paresseusement comme le CMS.
 * Le plugin les recrée aussi au boot MySQL.
 */

const CREATE_SUBSCRIBERS = `
  CREATE TABLE IF NOT EXISTS web_newsletter_subscribers (
    id INT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    status VARCHAR(16) NOT NULL,
    source VARCHAR(32) NOT NULL,
    consent_at INT NOT NULL,
    confirmed_at INT NULL,
    unsubscribed_at INT NULL,
    created_at INT NOT NULL,
    updated_at INT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_newsletter_email (email),
    KEY idx_newsletter_status (status, updated_at)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
`;

const CREATE_SENDS = `
  CREATE TABLE IF NOT EXISTS web_newsletter_sends (
    id INT NOT NULL AUTO_INCREMENT,
    subject VARCHAR(180) NOT NULL,
    body TEXT NOT NULL,
    recipient_count INT NOT NULL,
    sent_count INT NOT NULL,
    failed_count INT NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at INT NOT NULL,
    created_by VARCHAR(32) NULL,
    error_summary VARCHAR(500) NULL,
    PRIMARY KEY (id),
    KEY idx_newsletter_sends_created (created_at)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
`;

const CREATE_MAIL_LOG = `
  CREATE TABLE IF NOT EXISTS web_mail_log (
    id INT NOT NULL AUTO_INCREMENT,
    kind VARCHAR(40) NOT NULL,
    recipient VARCHAR(254) NOT NULL,
    subject VARCHAR(180) NOT NULL,
    ok TINYINT(1) NOT NULL,
    provider_id VARCHAR(80) NULL,
    error VARCHAR(300) NULL,
    created_at INT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_mail_log_created (created_at)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
`;

let tablesReady: Promise<void> | null = null;

async function execute(sql: string, params: Record<string, SqlValue> = {}) {
  return (await query<never>(sql, params)) as unknown as ResultSetHeader;
}

export function ensureNewsletterTables(): Promise<void> {
  if (!tablesReady) {
    tablesReady = (async () => {
      await execute(CREATE_SUBSCRIBERS);
      await execute(CREATE_SENDS);
      await execute(CREATE_MAIL_LOG);
    })().catch((error) => {
      tablesReady = null;
      throw error;
    });
  }
  return tablesReady;
}

export type NewsletterSubscriber = {
  id: number;
  email: string;
  status: NewsletterStatus;
  source: NewsletterSource;
  consentAt: number;
  confirmedAt: number | null;
  unsubscribedAt: number | null;
  createdAt: number;
  updatedAt: number;
};

export type NewsletterSendLog = {
  id: number;
  subject: string;
  recipientCount: number;
  sentCount: number;
  failedCount: number;
  status: string;
  createdAt: number;
  createdBy: string | null;
  errorSummary: string | null;
};

type SubscriberRow = {
  id: number;
  email: string;
  status: string;
  source: string;
  consent_at: number;
  confirmed_at: number | null;
  unsubscribed_at: number | null;
  created_at: number;
  updated_at: number;
};

type SendRow = {
  id: number;
  subject: string;
  recipient_count: number;
  sent_count: number;
  failed_count: number;
  status: string;
  created_at: number;
  created_by: string | null;
  error_summary: string | null;
};

function toSubscriber(row: SubscriberRow): NewsletterSubscriber | null {
  if (!isNewsletterStatus(row.status) || !isNewsletterSource(row.source)) return null;
  return {
    id: Number(row.id),
    email: row.email,
    status: row.status,
    source: row.source,
    consentAt: Number(row.consent_at),
    confirmedAt: row.confirmed_at == null ? null : Number(row.confirmed_at),
    unsubscribedAt: row.unsubscribed_at == null ? null : Number(row.unsubscribed_at),
    createdAt: Number(row.created_at),
    updatedAt: Number(row.updated_at),
  };
}

function toSend(row: SendRow): NewsletterSendLog {
  return {
    id: Number(row.id),
    subject: row.subject,
    recipientCount: Number(row.recipient_count),
    sentCount: Number(row.sent_count),
    failedCount: Number(row.failed_count),
    status: row.status,
    createdAt: Number(row.created_at),
    createdBy: row.created_by,
    errorSummary: row.error_summary,
  };
}

export async function getSubscriberByEmail(email: string): Promise<NewsletterSubscriber | null> {
  await ensureNewsletterTables();
  const rows = await query<SubscriberRow>(
    `SELECT id, email, status, source, consent_at, confirmed_at, unsubscribed_at, created_at, updated_at
     FROM web_newsletter_subscribers WHERE email = :email LIMIT 1`,
    { email: normalizeEmail(email) },
  );
  return rows[0] ? toSubscriber(rows[0]) : null;
}

/**
 * Enregistre un opt-in. Ne confirme jamais tout seul : le statut passe à
 * `pending` et un e-mail de confirmation doit être cliqué.
 * Un abonné déjà confirmé n'est pas rétrogradé.
 */
export async function upsertPendingSubscriber(
  email: string,
  source: NewsletterSource,
): Promise<NewsletterSubscriber> {
  await ensureNewsletterTables();
  const normalized = normalizeEmail(email);
  const existing = await getSubscriberByEmail(normalized);
  if (existing?.status === "confirmed") return existing;

  await execute(
    `INSERT INTO web_newsletter_subscribers
      (email, status, source, consent_at, confirmed_at, unsubscribed_at, created_at, updated_at)
     VALUES
      (:email, 'pending', :source, UNIX_TIMESTAMP(), NULL, NULL, UNIX_TIMESTAMP(), UNIX_TIMESTAMP())
     ON DUPLICATE KEY UPDATE
      status = 'pending',
      source = :source,
      consent_at = UNIX_TIMESTAMP(),
      confirmed_at = NULL,
      unsubscribed_at = NULL,
      updated_at = UNIX_TIMESTAMP()`,
    { email: normalized, source },
  );
  const saved = await getSubscriberByEmail(normalized);
  if (!saved) throw new Error("Inscription newsletter impossible.");
  return saved;
}

export async function confirmSubscriber(email: string): Promise<NewsletterSubscriber | null> {
  await ensureNewsletterTables();
  const normalized = normalizeEmail(email);
  await execute(
    `UPDATE web_newsletter_subscribers
     SET status = 'confirmed', confirmed_at = UNIX_TIMESTAMP(), unsubscribed_at = NULL, updated_at = UNIX_TIMESTAMP()
     WHERE email = :email`,
    { email: normalized },
  );
  return getSubscriberByEmail(normalized);
}

export async function unsubscribeSubscriber(email: string): Promise<NewsletterSubscriber | null> {
  await ensureNewsletterTables();
  const normalized = normalizeEmail(email);
  await execute(
    `UPDATE web_newsletter_subscribers
     SET status = 'unsubscribed', unsubscribed_at = UNIX_TIMESTAMP(), updated_at = UNIX_TIMESTAMP()
     WHERE email = :email`,
    { email: normalized },
  );
  return getSubscriberByEmail(normalized);
}

export async function listSubscribersForAdmin(): Promise<NewsletterSubscriber[]> {
  await ensureNewsletterTables();
  const rows = await query<SubscriberRow>(
    `SELECT id, email, status, source, consent_at, confirmed_at, unsubscribed_at, created_at, updated_at
     FROM web_newsletter_subscribers
     ORDER BY updated_at DESC, id DESC
     LIMIT 2000`,
  );
  return rows.map(toSubscriber).filter((row): row is NewsletterSubscriber => row !== null);
}

export async function listConfirmedEmails(): Promise<string[]> {
  await ensureNewsletterTables();
  const rows = await query<{ email: string }>(
    `SELECT email FROM web_newsletter_subscribers WHERE status = 'confirmed' ORDER BY id ASC`,
  );
  return rows.map((row) => row.email);
}

export async function countConfirmedSubscribers(): Promise<number> {
  await ensureNewsletterTables();
  const rows = await query<{ n: number }>(
    `SELECT COUNT(*) AS n FROM web_newsletter_subscribers WHERE status = 'confirmed'`,
  );
  return Number(rows[0]?.n ?? 0);
}

export async function listRecentSends(limit = 20): Promise<NewsletterSendLog[]> {
  await ensureNewsletterTables();
  const safeLimit = Math.min(50, Math.max(1, limit));
  const rows = await query<SendRow>(
    `SELECT id, subject, recipient_count, sent_count, failed_count, status, created_at, created_by, error_summary
     FROM web_newsletter_sends
     ORDER BY id DESC
     LIMIT :limit`,
    { limit: safeLimit },
  );
  return rows.map(toSend);
}

export async function lastSendCreatedAt(): Promise<number | null> {
  await ensureNewsletterTables();
  const rows = await query<{ created_at: number }>(
    `SELECT created_at FROM web_newsletter_sends ORDER BY id DESC LIMIT 1`,
  );
  return rows[0] ? Number(rows[0].created_at) : null;
}

export async function countSendsSince(sinceUnix: number): Promise<number> {
  await ensureNewsletterTables();
  const rows = await query<{ n: number }>(
    `SELECT COUNT(*) AS n FROM web_newsletter_sends WHERE created_at >= :sinceUnix`,
    { sinceUnix },
  );
  return Number(rows[0]?.n ?? 0);
}

export async function insertSendLog(input: {
  subject: string;
  body: string;
  recipientCount: number;
  sentCount: number;
  failedCount: number;
  status: string;
  createdBy: string | null;
  errorSummary: string | null;
}): Promise<number> {
  await ensureNewsletterTables();
  const result = await execute(
    `INSERT INTO web_newsletter_sends
      (subject, body, recipient_count, sent_count, failed_count, status, created_at, created_by, error_summary)
     VALUES
      (:subject, :body, :recipientCount, :sentCount, :failedCount, :status, UNIX_TIMESTAMP(), :createdBy, :errorSummary)`,
    {
      subject: input.subject,
      body: input.body,
      recipientCount: input.recipientCount,
      sentCount: input.sentCount,
      failedCount: input.failedCount,
      status: input.status,
      createdBy: input.createdBy,
      errorSummary: input.errorSummary,
    },
  );
  return Number(result.insertId);
}

export async function updateSendLog(
  id: number,
  input: {
    sentCount: number;
    failedCount: number;
    status: string;
    errorSummary: string | null;
  },
): Promise<void> {
  await ensureNewsletterTables();
  await execute(
    `UPDATE web_newsletter_sends
     SET sent_count = :sentCount, failed_count = :failedCount, status = :status, error_summary = :errorSummary
     WHERE id = :id`,
    {
      id,
      sentCount: input.sentCount,
      failedCount: input.failedCount,
      status: input.status,
      errorSummary: input.errorSummary,
    },
  );
}

export async function logMailAttempt(input: {
  kind: string;
  recipient: string;
  subject: string;
  ok: boolean;
  providerId: string | null;
  error: string | null;
}): Promise<void> {
  await ensureNewsletterTables();
  await execute(
    `INSERT INTO web_mail_log (kind, recipient, subject, ok, provider_id, error, created_at)
     VALUES (:kind, :recipient, :subject, :ok, :providerId, :error, UNIX_TIMESTAMP())`,
    {
      kind: input.kind.slice(0, 40),
      recipient: input.recipient.slice(0, 254),
      subject: input.subject.slice(0, 180),
      ok: input.ok ? 1 : 0,
      providerId: input.providerId,
      error: input.error ? input.error.slice(0, 300) : null,
    },
  );
}
