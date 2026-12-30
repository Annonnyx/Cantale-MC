import { readNewsletterToken } from "@/server/newsletter-tokens";
import { asString, newsletterError, readJsonBody } from "@/server/newsletter-http";
import { clientIp, isRateLimited } from "@/server/rate-limit";
import { getSubscriberByEmail, unsubscribeSubscriber } from "@/server/repo/newsletter";

export const dynamic = "force-dynamic";

async function applyUnsubscribe(token: string): Promise<Response> {
  const parsed = readNewsletterToken(token, "unsubscribe");
  if (!parsed) {
    return Response.json({ error: "Lien de désinscription invalide." }, { status: 400 });
  }
  try {
    const existing = await getSubscriberByEmail(parsed.email);
    if (!existing) {
      return Response.json({ ok: true, already: true });
    }
    if (existing.status === "unsubscribed") {
      return Response.json({ ok: true, already: true });
    }
    await unsubscribeSubscriber(parsed.email);
    return Response.json({ ok: true, already: false });
  } catch (error) {
    return newsletterError(error, "Désinscription impossible.");
  }
}

export async function POST(request: Request) {
  const ip = clientIp(request);
  if (isRateLimited(`newsletter-unsub:${ip}`, 60 * 60 * 1000, 20)) {
    return Response.json({ error: "Trop de tentatives. Réessaie plus tard." }, { status: 429 });
  }

  const contentType = request.headers.get("content-type") ?? "";
  if (contentType.includes("application/x-www-form-urlencoded")) {
    const form = await request.formData().catch(() => null);
    const token = asString(form?.get("token") ?? new URL(request.url).searchParams.get("token"), 800);
    return applyUnsubscribe(token);
  }

  const body = await readJsonBody(request);
  const token =
    asString(body?.token, 800) || asString(new URL(request.url).searchParams.get("token"), 800);
  return applyUnsubscribe(token);
}
