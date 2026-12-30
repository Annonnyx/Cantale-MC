import {
  NEWSLETTER_SEND_COOLDOWN_SEC,
  NEWSLETTER_SEND_MAX_PER_DAY,
} from "@/lib/newsletter";
import { isMailConfigured } from "@/server/mail";
import { newsletterError } from "@/server/newsletter-http";
import {
  countConfirmedSubscribers,
  countSendsSince,
  lastSendCreatedAt,
  listRecentSends,
  listSubscribersForAdmin,
} from "@/server/repo/newsletter";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function GET() {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  try {
    const now = Math.floor(Date.now() / 1000);
    const [subscribers, sends, confirmedCount, lastSendAt, sendsToday] = await Promise.all([
      listSubscribersForAdmin(),
      listRecentSends(20),
      countConfirmedSubscribers(),
      lastSendCreatedAt(),
      countSendsSince(now - 24 * 60 * 60),
    ]);
    const cooldownRemaining =
      lastSendAt == null ? 0 : Math.max(0, lastSendAt + NEWSLETTER_SEND_COOLDOWN_SEC - now);
    return Response.json(
      {
        subscribers,
        sends,
        confirmedCount,
        lastSendAt,
        sendsToday,
        cooldownRemaining,
        maxPerDay: NEWSLETTER_SEND_MAX_PER_DAY,
        mailConfigured: isMailConfigured(),
      },
      { headers: { "Cache-Control": "no-store" } },
    );
  } catch (error) {
    return newsletterError(error, "Newsletter indisponible.");
  }
}
