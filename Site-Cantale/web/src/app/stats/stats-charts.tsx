"use client";

import type { ReactNode } from "react";
import {
  CantaleChart,
  donutOption,
  gaugeOption,
  heatmapOption,
  lineAreaOption,
  radarOption,
  rankingBarOption,
  sankeyOption,
  stackedBarOption,
  verticalBarOption,
} from "@/components/charts/cantale-chart";

type Row = { username: string; value: number };

export function StatsCharts({
  playtime,
  cantox,
}: {
  playtime: Row[] | null;
  cantox: Row[] | null;
}) {
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <RankingCard title="Temps de jeu" rows={playtime} series="Secondes" />
      <RankingCard title="Cantox" rows={cantox} series="Cantox" />
    </div>
  );
}

export function ChartShell({
  kicker,
  title,
  empty,
  emptyLabel = "Aucun relevé pour l'instant — les axes restent prêts.",
  children,
  className = "",
}: {
  kicker: string;
  title: string;
  empty?: boolean;
  emptyLabel?: string;
  children: ReactNode;
  className?: string;
}) {
  return (
    <div className={`card-soft relative flex flex-col gap-3 border border-iron-line bg-iron p-5 sm:p-6 ${className}`}>
      <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">{kicker}</span>
      <h3 className="font-display text-xl font-semibold text-bone">{title}</h3>
      <div className="relative min-h-[233px]">{children}</div>
      {empty ? (
        <p className="text-center font-tech text-[10px] uppercase tracking-[0.2em] text-steel">
          {emptyLabel}
        </p>
      ) : null}
    </div>
  );
}

export function RankingCard({
  title,
  rows,
  series,
}: {
  title: string;
  rows: Row[] | null;
  series: string;
}) {
  const empty = !rows || rows.length === 0 || rows.every((row) => row.value <= 0);
  const labels = empty ? ["—", "—", "—", "—", "—"] : rows.map((row) => row.username);
  const values = empty ? [0, 0, 0, 0, 0] : rows.map((row) => row.value);

  return (
    <ChartShell
      kicker={`Top 10 — ${title}`}
      title={title}
      empty={empty}
      emptyLabel={rows === null ? "Données indisponibles." : "Aucun classement mesuré pour l'instant."}
    >
      <CantaleChart
        option={rankingBarOption(labels, values, series)}
        label={`Top 10 ${title}`}
        className="h-72 w-full"
      />
    </ChartShell>
  );
}

export function LineCard({
  kicker,
  title,
  labels,
  series,
  empty,
  emptyLabel,
}: {
  kicker: string;
  title: string;
  labels: string[];
  series: { name: string; values: number[]; area?: boolean }[];
  empty: boolean;
  emptyLabel?: string;
}) {
  return (
    <ChartShell kicker={kicker} title={title} empty={empty} emptyLabel={emptyLabel}>
      <CantaleChart
        option={lineAreaOption(labels, series)}
        label={title}
        className="h-72 w-full"
      />
    </ChartShell>
  );
}

export function BarCard({
  kicker,
  title,
  labels,
  values,
  series,
  empty,
}: {
  kicker: string;
  title: string;
  labels: string[];
  values: number[];
  series: string;
  empty: boolean;
}) {
  return (
    <ChartShell kicker={kicker} title={title} empty={empty}>
      <CantaleChart
        option={verticalBarOption(labels, values, series)}
        label={title}
        className="h-72 w-full"
      />
    </ChartShell>
  );
}

export function StackedCard({
  kicker,
  title,
  labels,
  series,
  empty,
}: {
  kicker: string;
  title: string;
  labels: string[];
  series: { name: string; values: number[] }[];
  empty: boolean;
}) {
  return (
    <ChartShell kicker={kicker} title={title} empty={empty}>
      <CantaleChart option={stackedBarOption(labels, series)} label={title} className="h-72 w-full" />
    </ChartShell>
  );
}

export function DonutCard({
  kicker,
  title,
  slices,
  series,
  empty,
}: {
  kicker: string;
  title: string;
  slices: { name: string; value: number }[];
  series: string;
  empty: boolean;
}) {
  return (
    <ChartShell kicker={kicker} title={title} empty={empty}>
      <CantaleChart option={donutOption(slices, series)} label={title} className="h-72 w-full" />
    </ChartShell>
  );
}

export function RadarCard({
  kicker,
  title,
  indicators,
  values,
  series,
  empty,
}: {
  kicker: string;
  title: string;
  indicators: { name: string; max: number }[];
  values: number[];
  series: string;
  empty: boolean;
}) {
  return (
    <ChartShell kicker={kicker} title={title} empty={empty}>
      <CantaleChart
        option={radarOption(indicators, values, series)}
        label={title}
        className="h-72 w-full"
      />
    </ChartShell>
  );
}

export function HeatmapCard({
  kicker,
  title,
  matrix,
  empty,
}: {
  kicker: string;
  title: string;
  matrix: number[][];
  empty: boolean;
}) {
  const days = ["Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"];
  const hours = Array.from({ length: 24 }, (_, hour) => String(hour).padStart(2, "0"));
  const cells: [number, number, number][] = [];
  for (let day = 0; day < 7; day += 1) {
    for (let hour = 0; hour < 24; hour += 1) {
      cells.push([hour, day, matrix[day]?.[hour] ?? 0]);
    }
  }
  return (
    <ChartShell
      kicker={kicker}
      title={title}
      empty={empty}
      emptyLabel="Aucun message consigné — la grille horaire reste vide."
      className="lg:col-span-2"
    >
      <CantaleChart option={heatmapOption(hours, days, cells)} label={title} className="h-80 w-full" />
    </ChartShell>
  );
}

export function GaugeCard({
  kicker,
  title,
  value,
  max,
  name,
  empty,
  emptyLabel,
}: {
  kicker: string;
  title: string;
  value: number;
  max: number;
  name: string;
  empty: boolean;
  emptyLabel?: string;
}) {
  return (
    <ChartShell kicker={kicker} title={title} empty={empty} emptyLabel={emptyLabel}>
      <CantaleChart option={gaugeOption(value, max, name)} label={title} className="h-64 w-full" />
    </ChartShell>
  );
}

export function SankeyCard({
  kicker,
  title,
  nodes,
  links,
  empty,
  emptyLabel,
}: {
  kicker: string;
  title: string;
  nodes: { name: string }[];
  links: { source: string; target: string; value: number }[];
  empty: boolean;
  emptyLabel?: string;
}) {
  const drawable = links.filter((link) => link.value > 0);
  return (
    <ChartShell kicker={kicker} title={title} empty={empty || drawable.length === 0} emptyLabel={emptyLabel}>
      {drawable.length > 0 ? (
        <CantaleChart option={sankeyOption(nodes, drawable)} label={title} className="h-80 w-full" />
      ) : (
        <div className="flex h-80 flex-col justify-center gap-3 px-2">
          <div className="flex flex-wrap gap-2">
            {nodes.map((node) => (
              <span
                key={node.name}
                className="border border-iron-line px-3 py-2 font-tech text-[10px] uppercase tracking-[0.18em] text-steel"
              >
                {node.name}
              </span>
            ))}
          </div>
          <p className="text-sm text-steel">Les flux se dessineront dès qu&apos;un volume réel sera consigné.</p>
        </div>
      )}
    </ChartShell>
  );
}
