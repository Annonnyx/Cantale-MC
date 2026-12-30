import { readNewsletterToken } from "./newsletter-tokens";
import { getSubscriberByEmail } from "./repo/newsletter";

export type NewsletterConfirmView =
  | { kind: "invalid" }
  | { kind: "unavailable" }
  | { kind: "pending"; token: string }
  | { kind: "subscribed" };

function firstQueryValue(value: string | string[] | undefined): string | undefined {
  if (Array.isArray(value)) return value[0];
  return value;
}

/**
 * Vue de /newsletter/confirm. Le jeton signé reste valable 48 h après
 * confirmation : on lit le statut en base pour afficher « Inscrit » au
 * rafraîchissement, sans consommer ni invalider le lien.
 */
export async function resolveNewsletterConfirmView(
  rawToken: string | string[] | undefined,
): Promise<NewsletterConfirmView> {
  const token = firstQueryValue(rawToken)?.trim();
  const parsed = readNewsletterToken(token, "confirm");
  if (!parsed || !token) return { kind: "invalid" };

  try {
    const subscriber = await getSubscriberByEmail(parsed.email);
    if (!subscriber) return { kind: "invalid" };
    if (subscriber.status === "confirmed") return { kind: "subscribed" };
    return { kind: "pending", token };
  } catch (error) {
    console.error("[newsletter]", error);
    return { kind: "unavailable" };
  }
}
