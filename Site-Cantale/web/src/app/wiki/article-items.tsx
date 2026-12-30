import Link from "next/link";
import { PUBLIC_ITEMS } from "@/lib/items-data";
import { ItemVisual } from "../items/item-visual";
import { Pixel } from "./illustrations";

export function ArticleItems({ slug }: { slug: string }) {
  const item = PUBLIC_ITEMS.find((entry) => entry.slug === slug);
  if (!item && slug !== "items-forges") return null;

  return (
    <Link
      className="flex items-center gap-4 border border-iron-line/20 bg-iron p-4 hover:border-gold"
      href={item ? `/items/${item.slug}` : "/wiki/items#objets"}
    >
      {item ? <ItemVisual item={item} size={80} /> : <Pixel name="pickantaxe_diamond" size={64} />}
      <span className="font-display font-semibold">
        {item ? `Voir la fiche · ${item.name}` : "Comparer les outils et leurs variantes"}
      </span>
      <span aria-hidden className="ml-auto text-gold">
        →
      </span>
    </Link>
  );
}
