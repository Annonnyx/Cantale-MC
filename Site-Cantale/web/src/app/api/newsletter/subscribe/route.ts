import { isValidEmail, normalizeEmail } from "@/lib/newsletter";
import { sendNewsletterConfirmEmail } from "@/server/newsletter-mail";
import { asString, newsletterError, readJsonBody } from "@/server/newsletter-http";
import { clientIp, isRateLimited } from "@/server/rate-limit";
import { getSubscriberByEmail, upsertPendingSubscriber } from "@/server/repo/newsletter";
import { isMailConfigured } from "@/server/mail";

export const dynamic = "force-dynamic";

const WINDOW_MS = 60 * 60 * 1000;
const MAX_PER_IP = 5;

export async function POST(request: Request) {
  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });

  if (asString(body.website, 200)) {
    return Response.json({ error: "Requête invalide." }, { status: 400 });
  }

  const ip = clientIp(request);
  if (isRateLimited(`newsletter-sub:${ip}`, WINDOW_MS, MAX_PER_IP)) {
    return Response.json(
      { error: "Trop d'inscriptions depuis cette adresse. Réessaie dans une heure." },
      { status: 429 },
    );
  }

  const email = normalizeEmail(asString(body.email, 254));
  if (!isValidEmail(email)) {
    return Response.json({ error: "Adresse e-mail invalide." }, { status: 400 });
  }
  if (body.consent !== true) {
    return Response.json(
      { error: "Le consentement est requis pour s'inscrire à la newsletter." },
      { status: 400 },
    );
  }
  if (!isMailConfigured()) {
    return Response.json({ error: "L'inscription newsletter est temporairement indisponible." }, { status: 503 });
  }

  try {
    const existing = await getSubscriberByEmail(email);
    if (existing?.status === "confirmed") {
      return Response.json({
        ok: true,
        message: "Si cette adresse peut recevoir la newsletter, un e-mail de confirmation a été envoyé.",
      });
    }
    await upsertPendingSubscriber(email, "newsletter");
    const sent = await sendNewsletterConfirmEmail(email);
    if (!sent.ok) {
      return Response.json(
        { error: "L'e-mail de confirmation n'a pas pu être envoyé. Réessaie dans un instant." },
        { status: 503 },
      );
    }
    return Response.json({
      ok: true,
      message: "Vérifie ta boîte mail : un lien de confirmation vient d'être envoyé.",
    });
  } catch (error) {
    return newsletterError(error, "Inscription newsletter impossible.");
  }
}
