"use client";

import { useEffect, useRef } from "react";
import { animate } from "animejs";

const NUMBER_FORMATTER = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 0 });

function prefersReducedMotion(): boolean {
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

export function AnimatedNumber({
  value,
  suffix,
}: {
  value: number | null;
  suffix?: string;
}) {
  const ref = useRef<HTMLSpanElement>(null);

  useEffect(() => {
    const node = ref.current;
    if (!node || value === null) return;
    if (prefersReducedMotion()) {
      node.textContent = NUMBER_FORMATTER.format(value);
      return;
    }
    const state = { n: 0 };
    const animation = animate(state, {
      n: value,
      duration: 890,
      ease: "out(3)",
      onUpdate: () => {
        node.textContent = NUMBER_FORMATTER.format(Math.round(state.n));
      },
    });
    return () => {
      animation.revert();
    };
  }, [value]);

  if (value === null) {
    return <span className="font-tech text-2xl text-steel">—</span>;
  }

  return (
    <span className="font-tech text-2xl text-bone">
      <span ref={ref}>{NUMBER_FORMATTER.format(value)}</span>
      {suffix ? <span className="text-sm text-steel"> {suffix}</span> : null}
    </span>
  );
}

export function StatsKpi({
  label,
  value,
  suffix,
  note,
  live = false,
  emptyNote = "Donnée indisponible",
}: {
  label: string;
  value: number | null;
  suffix?: string;
  note?: string;
  live?: boolean;
  emptyNote?: string;
}) {
  return (
    <div className="stats-kpi card-soft flex flex-col gap-2 border border-iron-line bg-iron p-5">
      <span className="flex items-center gap-2 font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
        {live && value !== null ? (
          <span aria-hidden className="live-dot inline-block h-2 w-2 rounded-full bg-ember" />
        ) : null}
        {label}
      </span>
      {value === null ? (
        <>
          <span className="font-tech text-2xl text-steel">—</span>
          <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">{emptyNote}</span>
        </>
      ) : (
        <>
          <AnimatedNumber value={value} suffix={suffix} />
          {note ? (
            <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">{note}</span>
          ) : null}
        </>
      )}
    </div>
  );
}
