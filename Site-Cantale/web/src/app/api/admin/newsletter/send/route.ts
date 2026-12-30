import {
  NEWSLETTER_BATCH_SIZE,
  NEWSLETTER_BODY_MAX,
  NEWSLETTER_BODY_MIN,
  NEWSLETTER_SEND_COOLDOWN_SEC,
  NEWSLETTER_SEND_MAX_PER_DAY,
  NEWSLETTER_SUBJECT_MAX,
  NEWSLETTER_SUBJECT_MIN,
} from "@/lib/newsletter";
import { isMailConfigured, sendMailBatch } from "@/server/mail";
import { buildNewsletterCampaign } from "@/server/newsletter-mail";
import { asString, newsletterError, readJsonBody } from "@/server/newsletter-http";
import {
  countConfirmedSubscribers,
  countSendsSince,
  insertSendLog,
  lastSendCreatedAt,
  listConfirmedEmails,
  logMailAttempt,
  updateSendLog,
} from "@/server/repo/newsletter";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

export async function POST(request: Request) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });

  const subject = asString(body.subject, NEWSLETTER_SUBJECT_MAX);
  const text = typeof body.body === "string" ? body.body.trim().slice(0, NEWSLETTER_BODY_MAX) : "";
  if (subject.length < NEWSLETTER_SUBJECT_MIN) {
    return Response.json({ error: "Sujet trop court." }, { status: 400 });
  }
  if (text.length < NEWSLETTER_BODY_MIN) {
    return Response.json({ error: "Le message doit faire au moins 10 caractères." }, { status: 400 });
  }
  if (text.length > NEWSLETTER_BODY_MAX) {
    return Response.json({ error: "Le message est trop long." }, { status: 400 });
  }

  let sendId = 0;
  try {
    const confirmedCount = await countConfirmedSubscribers();
    if (body.confirm !== true) {
      return Response.json({
        preview: true,
        confirmedCount,
        subject,
      });
    }

    if (!isMailConfigured()) {
      return Response.json({ error: "RESEND_API_KEY absente : envoi impossible." }, { status: 503 });
    }

    const expectedCount = Number(body.expectedCount);
    if (!Number.isInteger(expectedCount) || expectedCount !== confirmedCount) {
      return Response.json(
        {
          error: `Le nombre d'abonnés confirmés a changé (${confirmedCount}). Recharge puis confirme à nouveau.`,
          confirmedCount,
        },
        { status: 409 },
      );
    }
    if (confirmedCount === 0) {
      return Response.json({ error: "Aucun abonné confirmé à qui envoyer." }, { status: 400 });
    }

    const now = Math.floor(Date.now() / 1000);
    const lastSendAt = await lastSendCreatedAt();
    if (lastSendAt != null && now - lastSendAt < NEWSLETTER_SEND_COOLDOWN_SEC) {
      const wait = NEWSLETTER_SEND_COOLDOWN_SEC - (now - lastSendAt);
      return Response.json(
        { error: `Attends encore ${wait} s avant un nouvel envoi.` },
        { status: 429 },
      );
    }
    const sendsToday = await countSendsSince(now - 24 * 60 * 60);
    if (sendsToday >= NEWSLETTER_SEND_MAX_PER_DAY) {
      return Response.json(
        { error: `Plafond atteint : ${NEWSLETTER_SEND_MAX_PER_DAY} newsletters par 24 h.` },
        { status: 429 },
      );
    }

    const emails = await listConfirmedEmails();
    sendId = await insertSendLog({
      subject,
      body: text,
      recipientCount: emails.length,
      sentCount: 0,
      failedCount: 0,
      status: "sending",
      createdBy: check.user.discordUser?.id ?? null,
      errorSummary: null,
    });
    let sentCount = 0;
    let failedCount = 0;
    const errors: string[] = [];

    for (let i = 0; i < emails.length; i += NEWSLETTER_BATCH_SIZE) {
      const slice = emails.slice(i, i + NEWSLETTER_BATCH_SIZE);
      const messages = slice.map((email) => {
        const campaign = buildNewsletterCampaign({ subject, body: text, email });
        if (!campaign) {
          return null;
        }
        return {
          to: email,
          subject,
          html: campaign.html,
          text: campaign.text,
          headers: campaign.headers,
        };
      });
      if (messages.some((message) => message === null)) {
        await updateSendLog(sendId, {
          sentCount,
          failedCount: emails.length - sentCount,
          status: "failed",
          errorSummary: "Signature des liens de désinscription indisponible.",
        });
        return Response.json({ error: "Signature des liens de désinscription indisponible." }, { status: 503 });
      }
      const results = await sendMailBatch(messages.filter((message) => message !== null));
      for (let j = 0; j < slice.length; j += 1) {
        const result = results[j] ?? { ok: false as const, error: "Réponse d'envoi incomplète." };
        await logMailAttempt({
          kind: "newsletter_campaign",
          recipient: slice[j],
          subject,
          ok: result.ok,
          providerId: result.ok ? result.id : null,
          error: result.ok ? null : result.error,
        }).catch(() => undefined);
        if (result.ok) sentCount += 1;
        else {
          failedCount += 1;
          if (errors.length < 5) errors.push(result.error);
        }
      }
      if (i + NEWSLETTER_BATCH_SIZE < emails.length) await sleep(400);
    }

    const status = failedCount === 0 ? "sent" : sentCount === 0 ? "failed" : "partial";
    await updateSendLog(sendId, {
      sentCount,
      failedCount,
      status,
      errorSummary: errors.length > 0 ? errors.join(" · ").slice(0, 500) : null,
    });

    return Response.json({
      ok: failedCount === 0,
      sendId,
      status,
      recipientCount: emails.length,
      sentCount,
      failedCount,
      errorSummary: errors.length > 0 ? errors.join(" · ") : null,
    });
  } catch (error) {
    if (sendId > 0) {
      await updateSendLog(sendId, {
        sentCount: 0,
        failedCount: 0,
        status: "failed",
        errorSummary: "Envoi interrompu.",
      }).catch(() => undefined);
    }
    return newsletterError(error, "Envoi newsletter impossible.");
  }
}
