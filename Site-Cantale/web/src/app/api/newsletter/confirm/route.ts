import { readNewsletterToken } from "@/server/newsletter-tokens";
import { asString, newsletterError, readJsonBody } from "@/server/newsletter-http";
import { clientIp, isRateLimited } from "@/server/rate-limit";
import { confirmSubscriber, getSubscriberByEmail } from "@/server/repo/newsletter";

export const dynamic = "force-dynamic";

export async function POST(request: Request) {
  const ip = clientIp(request);
  if (isRateLimited(`newsletter-confirm:${ip}`, 60 * 60 * 1000, 20)) {
    return Response.json({ error: "Trop de tentatives. Réessaie plus tard." }, { status: 429 });
  }

  const body = await readJsonBody(request);
  const token = asString(body?.token, 800);
  const parsed = readNewsletterToken(token, "confirm");
  if (!parsed) {
    return Response.json({ error: "Lien de confirmation invalide ou expiré." }, { status: 400 });
  }

  try {
    const existing = await getSubscriberByEmail(parsed.email);
    if (!existing) {
      return Response.json({ error: "Aucune inscription en attente pour ce lien." }, { status: 400 });
    }
    if (existing.status === "confirmed") {
      return Response.json({ ok: true, already: true });
    }
    await confirmSubscriber(parsed.email);
    return Response.json({ ok: true, already: false });
  } catch (error) {
    return newsletterError(error, "Confirmation impossible.");
  }
}
