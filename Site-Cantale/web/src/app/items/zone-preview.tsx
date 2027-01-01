"use client";
import { useState } from "react";

export function ZonePreview({ zones, pickaxe }: { zones: number[]; pickaxe: boolean }) {
  const max = Math.max(...zones);
  const [zone, setZone] = useState(max);
  const center = (max - 1) / 2;
  return (
    <section
      aria-labelledby="zone-title"
      className="flex flex-wrap items-center justify-between gap-6 border border-gold/25 bg-iron p-5 sm:p-7"
    >
      <div className="flex-1 basis-64">
        <h2 id="zone-title" className="font-display text-2xl font-semibold">
          Zone de minage
        </h2>
        <p className="mt-2 text-steel-light">
          {pickaxe
            ? "Choisis une taille pour voir la zone que chaque modèle peut creuser en un coup."
            : "Le Multi-Cantool casse uniquement le bloc que tu vises."}
        </p>
        <div className="mt-4 flex flex-wrap gap-2" role="group" aria-label="Dimensions de la zone">
          {zones.map((n) => (
            <button
              type="button"
              key={n}
              aria-pressed={zone === n}
              onClick={() => setZone(n)}
              className="min-h-11 border border-iron-line/40 px-4 font-tech text-sm hover:border-gold aria-pressed:border-gold aria-pressed:bg-gold aria-pressed:text-ash"
            >
              {n}×{n}
            </button>
          ))}
        </div>
        <p aria-live="polite" className="mt-4 font-semibold text-bone">
          {zone === 1 ? "1 bloc ciblé" : `Jusqu’à ${zone * zone} blocs par coup`}
          <span className="ml-3 text-sm font-normal text-steel">Centre en or</span>
        </p>
      </div>
      <div
        aria-hidden
        className="mx-auto grid size-40 gap-0.5 sm:mx-8"
        style={{ gridTemplateColumns: `repeat(${max},1fr)` }}
      >
        {Array.from({ length: max * max }, (_, i) => {
          const d = Math.max(Math.abs((i % max) - center), Math.abs(Math.floor(i / max) - center));
          return (
            <span
              key={i}
              className={
                d === 0
                  ? "bg-gold"
                  : d < zone / 2
                    ? "border border-[#93c5ff] bg-[#4673aa]"
                    : "border border-iron-line/15 bg-ash-deep"
              }
            />
          );
        })}
      </div>
    </section>
  );
}
