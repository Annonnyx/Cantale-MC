import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/site-seo";
import { BoutiqueCouronnes } from "./shop-client";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Boutique",
  description:
    "Compare les grades Aventurier, VIP et GOAT et consulte les prix en Couronnes des objets en jeu. Les paiements en euros ne sont pas encore ouverts.",
  path: "/boutique",
});

export default function BoutiquePage() {
  return <BoutiqueCouronnes />;
}
