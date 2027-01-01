"use client";

import { useState } from "react";

type Point = { day: string; score: number; label: string };

export function ActivityChart({ unit, values }: { unit: string; values: Point[] }) {
  const [picked, setPicked] = useState<number | null>(null);
  const max = Math.max(1, ...values.map((p) => p.score));
  const index = picked ?? values.length - 1;
  const point = values[index];
  return (
    <section className="border border-iron-line bg-iron p-5">
      <h2 className="font-display text-xl font-semibold">Activité par jour</h2>
      <div className="my-3 flex flex-wrap items-baseline justify-between gap-2 text-sm text-[#c2b9a9]">
        <span className="capitalize">{unit}</span>
        <output className="font-tech text-gold">
          {point.day} · {point.label}
        </output>
      </div>
      <div className="relative flex h-28 items-end gap-px border-b border-iron-line focus-within:outline-2 focus-within:outline-gold">
        {values.map(({ day, score }, i) => (
          <span key={day} aria-hidden className="flex h-full flex-1 items-end">
            <span
              className={`w-full ${i === index ? "bg-gold" : "bg-ember-glow"}`}
              style={{ height: score ? Math.max(3, (100 * score) / max) + "%" : "1px" }}
            />
          </span>
        ))}
        <input
          type="range"
          min={0}
          max={values.length - 1}
          value={index}
          aria-label="Explorer les jours"
          aria-valuetext={point.day + " · " + point.label + " " + unit}
          className="absolute inset-0 h-full w-full cursor-crosshair opacity-0"
          onChange={(event) => setPicked(event.currentTarget.valueAsNumber)}
          onPointerMove={(event) => {
            if (event.pointerType !== "mouse") return;
            const rect = event.currentTarget.getBoundingClientRect();
            const i = Math.floor((values.length * (event.clientX - rect.left)) / rect.width);
            setPicked(Math.max(0, Math.min(values.length - 1, i)));
          }}
        />
      </div>
      <div className="mt-2 flex justify-between text-xs text-[#c2b9a9]">
        <span>{values[0].day}</span>
        <span>Aujourd’hui</span>
      </div>
    </section>
  );
}
