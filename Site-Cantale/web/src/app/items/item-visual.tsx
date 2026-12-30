import { Feather } from "lucide-react";
import type { CatalogItem, ItemRarity } from "@/lib/items-data";
import { Pixel } from "../wiki/illustrations";

const sprites: Record<string, string> = {
  "pickantaxe-fer": "pickantaxe_iron",
  "pickantaxe-diamant": "pickantaxe_diamond",
  "pickantaxe-netherite": "pickantaxe_netherite",
  "cantaxe-fer": "cantaxe_iron",
  "cantaxe-diamant": "cantaxe_diamond",
  "cantaxe-netherite": "cantaxe_netherite",
  "multi-cantool-fer": "multicantool_iron",
  "multi-cantool-diamant": "multicantool_diamond",
  "multi-cantool-netherite": "multicantool_netherite",
  cantalame: "cantalame",
  "armure-du-garde": "garde_chestplate",
};

export const rarityInk: Record<ItemRarity, string> = {
  rare: "#93c5ff",
  epique: "#daa6ff",
  mythique: "#ff9394",
  legendaire: "#ffcf63",
};

export const armor = ["garde_helmet", "garde_chestplate", "garde_leggings", "garde_boots"];

export function ItemVisual({ item, size = 96 }: { item: CatalogItem; size?: number }) {
  const sprite = sprites[item.slug];
  if (sprite) return <Pixel name={sprite} size={size} />;
  // Les Statio-Lytras n'ont pas de texture dans le pack 26.3.
  if (item.slug === "statio-lytras")
    return <Feather size={size} strokeWidth={1.5} color={rarityInk[item.rarity]} aria-hidden />;
  return (
    <span aria-hidden className="font-display text-3xl">
      {item.monogram}
    </span>
  );
}

export function ItemStage({ item, large = false }: { item: CatalogItem; large?: boolean }) {
  const ink = rarityInk[item.rarity];
  return (
    <div
      className={`relative grid place-items-center overflow-hidden bg-ash-deep ${large ? "min-h-64 sm:min-h-80" : "h-40"}`}
      style={{
        backgroundImage: `radial-gradient(ellipse at 50% 64%, ${ink}30, transparent 73%), linear-gradient(#ffffff08 1px, transparent 1px), linear-gradient(90deg,#ffffff08 1px,transparent 1px)`,
        backgroundSize: "100% 100%, 24px 24px, 24px 24px",
      }}
    >
      <div
        aria-hidden
        className="absolute size-24 rotate-45 border shadow-[0_0_0_6px_#ffffff04]"
        style={{ borderColor: ink + "33", width: large ? 168 : 98, height: large ? 168 : 98 }}
      />
      <div className="relative drop-shadow-[0_7px_0_#0007] motion-safe:transition-transform motion-safe:group-hover:-translate-y-1">
        {large && item.slug === "armure-du-garde" ? (
          <div className="grid grid-cols-2 gap-3">
            {armor.map((name) => (
              <Pixel key={name} name={name} size={96} />
            ))}
          </div>
        ) : (
          <ItemVisual item={item} size={large ? 192 : 96} />
        )}
      </div>
      {item.slug === "statio-lytras" && (
        <span className="absolute bottom-2 text-xs text-steel">Pictogramme de vol</span>
      )}
    </div>
  );
}
