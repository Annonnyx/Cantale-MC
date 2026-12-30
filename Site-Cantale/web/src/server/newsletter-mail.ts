import { CONTACT_EMAIL } from "@/lib/site-seo";
import { sendMail, textToHtml, wrapHtml, type MailResult } from "./mail";
import { newsletterConfirmUrl, newsletterUnsubscribeUrl } from "./newsletter-tokens";
import { logMailAttempt } from "./repo/newsletter";

async function record(kind: string, to: string, subject: string, result: MailResult): Promise<void> {
  await logMailAttempt({
    kind,
    recipient: to,
    subject,
    ok: result.ok,
    providerId: result.ok ? result.id : null,
    error: result.ok ? null : result.error,
  }).catch(() => undefined);
}

export async function sendNewsletterConfirmEmail(email: string): Promise<MailResult> {
  const confirmUrl = newsletterConfirmUrl(email);
  const unsubscribeUrl = newsletterUnsubscribeUrl(email);
  if (!confirmUrl || !unsubscribeUrl) {
    return { ok: false, error: "Signature des liens newsletter indisponible." };
  }
  const subject = "Confirme ton inscription à la newsletter CANTALE";
  const text = [
    "Tu as demandé à recevoir la newsletter CANTALE.",
    "",
    "Confirme ton adresse en ouvrant ce lien (valable 48 h) :",
    confirmUrl,
    "",
    "Si tu n'es pas à l'origine de cette demande, ignore ce message.",
    `Pour te désinscrire : ${unsubscribeUrl}`,
    "",
    CONTACT_EMAIL,
  ].join("\n");
  const html = wrapHtml(
    "Confirme ton inscription",
    `${textToHtml("Tu as demandé à recevoir la newsletter CANTALE. Clique pour confirmer ton adresse (lien valable 48 h).")}<p style="padding-top:16px;"><a href="${confirmUrl}" style="color:#d4783a;">Confirmer mon inscription</a></p>`,
    `Si tu n'es pas à l'origine de cette demande, ignore ce message.<br /><a href="${unsubscribeUrl}" style="color:#8d847a;">Se désinscrire</a>`,
  );
  const result = await sendMail({ to: email, subject, html, text });
  await record("newsletter_confirm", email, subject, result);
  return result;
}

export function buildNewsletterCampaign(input: {
  subject: string;
  body: string;
  email: string;
}): { html: string; text: string; headers: Record<string, string> } | null {
  const unsubscribeUrl = newsletterUnsubscribeUrl(input.email);
  if (!unsubscribeUrl) return null;
  const text = [
    input.body.trim(),
    "",
    "—",
    "Tu reçois cet e-mail parce que tu as confirmé ton inscription à la newsletter CANTALE.",
    `Se désinscrire : ${unsubscribeUrl}`,
    CONTACT_EMAIL,
  ].join("\n");
  const html = wrapHtml(
    input.subject,
    textToHtml(input.body.trim()),
    `Tu reçois cet e-mail parce que tu as confirmé ton inscription à la newsletter CANTALE.<br /><a href="${unsubscribeUrl}" style="color:#d4783a;">Se désinscrire</a><br />${CONTACT_EMAIL}`,
  );
  return {
    html,
    text,
    headers: {
      "List-Unsubscribe": `<${unsubscribeUrl}>`,
      "List-Unsubscribe-Post": "List-Unsubscribe=One-Click",
    },
  };
}

export async function sendApplicationMails(input: {
  kind: "partenariat" | "recrutement";
  applicantEmail: string | null;
  applicantName: string;
  summaryLines: string[];
  ticketChannel: string | null;
}): Promise<void> {
  const staffSubject =
    input.kind === "partenariat"
      ? `Partenariat — ${input.applicantName}`
      : `Recrutement — ${input.applicantName}`;
  const staffText = [
    input.kind === "partenariat"
      ? "Nouvelle demande de partenariat depuis le site."
      : "Nouvelle candidature depuis le site.",
    "",
    ...input.summaryLines,
    input.ticketChannel ? `Ticket Discord : ${input.ticketChannel}` : "Ticket Discord : créé",
    "",
    "Répondre depuis le salon Discord du ticket.",
  ].join("\n");
  const staffHtml = wrapHtml(staffSubject, textToHtml(staffText));
  const staffResult = await sendMail({
    to: CONTACT_EMAIL,
    subject: staffSubject,
    html: staffHtml,
    text: staffText,
  });
  await record(`${input.kind}_staff`, CONTACT_EMAIL, staffSubject, staffResult);

  if (!input.applicantEmail) return;

  const applicantSubject =
    input.kind === "partenariat"
      ? "CANTALE — demande de partenariat bien reçue"
      : "CANTALE — candidature bien reçue";
  const applicantText = [
    `Bonjour ${input.applicantName},`,
    "",
    input.kind === "partenariat"
      ? "Ta demande de partenariat a bien été enregistrée. Un ticket Discord a été ouvert avec la direction."
      : "Ta candidature a bien été enregistrée. Un ticket Discord a été ouvert avec la direction.",
    input.ticketChannel ? `Salon : ${input.ticketChannel}` : "",
    "",
    "La suite se passe sur le Discord CANTALE. Tu peux répondre à cet e-mail si besoin.",
    "",
    CONTACT_EMAIL,
  ]
    .filter((line) => line !== "")
    .join("\n");
  const applicantHtml = wrapHtml(applicantSubject, textToHtml(applicantText));
  const applicantResult = await sendMail({
    to: input.applicantEmail,
    subject: applicantSubject,
    html: applicantHtml,
    text: applicantText,
  });
  await record(`${input.kind}_applicant`, input.applicantEmail, applicantSubject, applicantResult);
}

export async function maybeStartNewsletterOptIn(
  email: string | null,
  source: "partenariat" | "recrutement",
  optedIn: boolean,
): Promise<void> {
  if (!optedIn || !email) return;
  const { upsertPendingSubscriber } = await import("./repo/newsletter");
  const subscriber = await upsertPendingSubscriber(email, source);
  if (subscriber.status === "confirmed") return;
  await sendNewsletterConfirmEmail(email);
}
