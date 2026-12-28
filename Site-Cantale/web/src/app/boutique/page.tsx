import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/site-seo";
import { BoutiqueCouronnes } from "./shop-client";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Boutique",
  description:
    "Boutique CANTALE : abonnements Aventurier, VIP, GOAT, roulette hebdomadaire et Couronnes. Jamais de Cantox. Paiement bientôt.",
  path: "/boutique",
});

export default function BoutiquePage() {
  return <BoutiqueCouronnes />;
}
