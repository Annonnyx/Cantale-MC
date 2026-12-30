import { CONTACT_EMAIL, SITE_NAME } from "@/lib/site-seo";
import { env } from "./env";

/**
 * Envoi transactionnel via l'API Resend. La clé n'est jamais journalisée.
 * From / Reply-To : contact@cantale.world (domaine vérifié, receiving off).
 */

const RESEND_ENDPOINT = "https://api.resend.com/emails";
const RESEND_BATCH_ENDPOINT = "https://api.resend.com/emails/batch";
const FROM = `${SITE_NAME} <${CONTACT_EMAIL}>`;

export type MailMessage = {
  to: string;
  subject: string;
  html: string;
  text: string;
  headers?: Record<string, string>;
};

export type MailResult =
  | { ok: true; id: string | null }
  | { ok: false; error: string };

export function isMailConfigured(): boolean {
  return Boolean(env.resendApiKey);
}

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

export function textToHtml(value: string): string {
  return escapeHtml(value).replace(/\r\n/g, "\n").replace(/\n/g, "<br />");
}

export function wrapHtml(title: string, bodyHtml: string, footerHtml?: string): string {
  return `<!DOCTYPE html>
<html lang="fr">
  <body style="margin:0;padding:0;background:#14110f;color:#e8e0d4;font-family:Georgia,serif;">
    <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background:#14110f;padding:24px 12px;">
      <tr>
        <td align="center">
          <table role="presentation" width="560" cellspacing="0" cellpadding="0" style="max-width:560px;background:#1c1814;border:1px solid #3a322c;padding:28px 24px;">
            <tr>
              <td style="font-family:Arial,sans-serif;letter-spacing:0.18em;font-size:12px;color:#d4783a;text-transform:uppercase;">CANTALE</td>
            </tr>
            <tr>
              <td style="padding-top:16px;font-size:22px;line-height:1.3;color:#f3ece3;">${escapeHtml(title)}</td>
            </tr>
            <tr>
              <td style="padding-top:16px;font-size:15px;line-height:1.6;color:#cfc4b6;">${bodyHtml}</td>
            </tr>
            ${
              footerHtml
                ? `<tr><td style="padding-top:24px;border-top:1px solid #3a322c;font-size:12px;line-height:1.5;color:#8d847a;">${footerHtml}</td></tr>`
                : ""
            }
          </table>
        </td>
      </tr>
    </table>
  </body>
</html>`;
}

function resendPayload(message: MailMessage) {
  return {
    from: FROM,
    to: [message.to],
    reply_to: CONTACT_EMAIL,
    subject: message.subject,
    html: message.html,
    text: message.text,
    headers: message.headers,
  };
}

async function readResendError(res: Response): Promise<string> {
  try {
    const data = (await res.json()) as { message?: string; error?: string };
    return data.message || data.error || `Resend HTTP ${res.status}`;
  } catch {
    return `Resend HTTP ${res.status}`;
  }
}

export async function sendMail(message: MailMessage): Promise<MailResult> {
  const key = env.resendApiKey;
  if (!key) return { ok: false, error: "Envoi e-mail non configuré." };
  try {
    const res = await fetch(RESEND_ENDPOINT, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${key}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(resendPayload(message)),
      cache: "no-store",
    });
    if (!res.ok) {
      return { ok: false, error: await readResendError(res) };
    }
    const data = (await res.json().catch(() => null)) as { id?: string } | null;
    return { ok: true, id: data?.id ?? null };
  } catch {
    return { ok: false, error: "Impossible de joindre le service d'envoi." };
  }
}

export async function sendMailBatch(messages: MailMessage[]): Promise<MailResult[]> {
  if (messages.length === 0) return [];
  const key = env.resendApiKey;
  if (!key) return messages.map(() => ({ ok: false, error: "Envoi e-mail non configuré." }));
  try {
    const res = await fetch(RESEND_BATCH_ENDPOINT, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${key}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(messages.map(resendPayload)),
      cache: "no-store",
    });
    if (!res.ok) {
      const error = await readResendError(res);
      return messages.map(() => ({ ok: false, error }));
    }
    const data = (await res.json().catch(() => null)) as
      | { data?: Array<{ id?: string }> }
      | Array<{ id?: string }>
      | null;
    const rows = Array.isArray(data) ? data : (data?.data ?? []);
    return messages.map((_, index) => ({ ok: true as const, id: rows[index]?.id ?? null }));
  } catch {
    return messages.map(() => ({ ok: false, error: "Impossible de joindre le service d'envoi." }));
  }
}
