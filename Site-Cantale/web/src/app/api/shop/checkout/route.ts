import { env } from "@/server/env";

export const dynamic = "force-dynamic";

/**
 * Checkout S1 : les packs de Couronnes n'ont pas encore de prix euros (CDC §21).
 * Aucune vente de Cantox, de vies ou de clés. Tant que SHOP_ENABLED est faux
 * ou que le paiement n'est pas tranché, la route refuse la commande.
 */
export async function POST() {
  if (!env.shopEnabled) {
    return Response.json(
      {
        error: "Paiement bientôt — les packs de Couronnes n'ont pas encore de tarif.",
      },
      { status: 503 },
    );
  }

  return Response.json(
    {
      error: "Paiement en cours d'intégration",
      detail: "Les prix en euros des Couronnes restent un point ouvert.",
    },
    { status: 501 },
  );
}
