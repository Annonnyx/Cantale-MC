"use client";

import { useState } from "react";
import Link from "next/link";
import { ArrowUpRight, Search } from "lucide-react";
import type { CatalogItem } from "@/lib/items-data";
import { CATEGORY_LABELS, RARITY_LABELS } from "@/lib/items-data";
import { ItemStage, rarityInk } from "./item-visual";

function normalise(text: string) {
  return text
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f\s-]/g, "")
    .replaceAll("×", "x");
}

export function ItemsCatalog({ items }: { items: CatalogItem[] }) {
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("");
  const [rarity, setRarity] = useState("");
  const needle = normalise(query);
  const filtered = items.filter((item) => {
    if (category && item.category !== category) return false;
    if (rarity && item.rarity !== rarity) return false;
    return (
      !needle ||
      [
        item.name,
        item.tagline,
        item.description,
        ...item.variants.map((v) => v.name),
        ...(item.zones ?? []).map((size) => size + "x" + size),
        CATEGORY_LABELS[item.category],
        RARITY_LABELS[item.rarity],
        ...item.obtention,
      ].some((text) => normalise(text).includes(needle))
    );
  });
  const reset = () => {
    setQuery("");
    setCategory("");
    setRarity("");
  };
  return (
    <section id="objets" aria-label="Objets" className="mt-7 scroll-mt-24">
      <div className="flex flex-wrap items-center gap-3">
        <label className="flex min-h-12 basis-full items-center gap-3 border border-iron-line/30 bg-iron px-4 focus-within:border-gold lg:order-2 lg:ml-auto lg:basis-72">
          <Search size={18} aria-hidden className="shrink-0 text-steel" />
          <input
            type="search"
            aria-label="Rechercher un item"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Nom, matériau, zone…"
            className="w-full min-w-0 text-base text-bone placeholder:text-steel focus:outline-none"
          />
        </label>
        <div role="group" aria-label="Catégorie" className="hidden flex-wrap gap-1 sm:flex">
          {[["", "Tous"], ...Object.entries(CATEGORY_LABELS)].map(([key, title]) => (
            <button
              type="button"
              key={key}
              aria-pressed={category === key}
              onClick={() => setCategory(key)}
              className="min-h-11 border-b-2 border-transparent px-3 text-base font-semibold text-steel hover:text-bone aria-pressed:border-gold aria-pressed:text-bone"
            >
              {title}
            </button>
          ))}
        </div>
        <select
          aria-label="Catégorie"
          value={category}
          onChange={(event) => setCategory(event.target.value)}
          className="min-h-11 min-w-0 flex-1 border border-iron-line/30 bg-iron px-1 text-sm text-bone sm:hidden"
        >
          <option value="">Tous les types</option>
          {Object.entries(CATEGORY_LABELS).map(([key, title]) => (
            <option key={key} value={key}>
              {title}
            </option>
          ))}
        </select>
        <select
          aria-label="Rareté"
          value={rarity}
          onChange={(event) => setRarity(event.target.value)}
          className="min-h-11 min-w-0 flex-1 border border-iron-line/30 bg-iron px-1 text-sm text-bone sm:flex-none sm:px-3 sm:text-base"
        >
          <option value="">Toutes les raretés</option>
          {Object.entries(RARITY_LABELS).map(([k, v]) => (
            <option key={k} value={k}>
              {v}
            </option>
          ))}
        </select>
      </div>
      <div className="my-4 flex items-center justify-between gap-3 text-sm">
        <p aria-live="polite" className="text-steel">
          {filtered.length} objet{filtered.length > 1 ? "s" : ""} sur {items.length}
        </p>
        {(category || query || rarity) && (
          <button type="button" className="text-gold underline underline-offset-4" onClick={reset}>
            Réinitialiser
          </button>
        )}
      </div>
      {!filtered.length && (
        <p className="border border-iron-line/20 bg-iron p-6">
          Aucun objet trouvé. Essaie un matériau ou retire un filtre.
        </p>
      )}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        {filtered.map((item) => (
          <Link
            className="group flex flex-col border border-iron-line/25 bg-iron transition-colors hover:border-gold/80"
            key={item.slug}
            href={`/items/${item.slug}`}
          >
            <ItemStage item={item} />
            <div className="flex flex-1 flex-col gap-2 border-t border-iron-line/15 p-5">
              <div className="flex justify-between gap-1 font-tech text-[11px] uppercase tracking-[.13em] text-steel">
                <span style={{ color: rarityInk[item.rarity] }}>
                  ◆ {RARITY_LABELS[item.rarity]}
                </span>
                {CATEGORY_LABELS[item.category]}
              </div>
              <h2 className="flex items-start justify-between gap-2 font-display text-xl leading-tight font-semibold">
                {item.name}
                <ArrowUpRight
                  aria-hidden
                  size={18}
                  className="mt-1 shrink-0 text-steel group-hover:text-gold"
                />
              </h2>
              <p className="text-[15px] leading-snug text-steel-light">
                {item.slug === "armure-du-garde"
                  ? "Quatre pièces de netherite. Consulte les règles des bonus en combat."
                  : item.tagline}
              </p>
            </div>
          </Link>
        ))}
      </div>
    </section>
  );
}
