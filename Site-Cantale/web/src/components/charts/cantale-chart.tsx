"use client";

import { useEffect, useRef } from "react";
import * as echarts from "echarts/core";
import {
  BarChart,
  GaugeChart,
  HeatmapChart,
  LineChart,
  PieChart,
  RadarChart,
  SankeyChart,
} from "echarts/charts";
import {
  GridComponent,
  LegendComponent,
  RadarComponent,
  TitleComponent,
  TooltipComponent,
  VisualMapComponent,
} from "echarts/components";
import { CanvasRenderer } from "echarts/renderers";
import type { EChartsCoreOption } from "echarts/core";

echarts.use([
  BarChart,
  LineChart,
  PieChart,
  RadarChart,
  HeatmapChart,
  GaugeChart,
  SankeyChart,
  GridComponent,
  TooltipComponent,
  TitleComponent,
  LegendComponent,
  RadarComponent,
  VisualMapComponent,
  CanvasRenderer,
]);

/** Palette Oriflamme — lisible sur les panneaux d’encre relevée (`bg-iron`). */
export const CANTALE_THEME = {
  ember: "#9e1b14",
  emberGlow: "#e07058",
  gold: "#d4af37",
  steel: "#cbb892",
  bone: "#f7efdc",
  iron: "#161310",
  line: "#cbb892",
  ash: "#0a0908",
  olive: "#6b7f4a",
  copper: "#c45c26",
};

const SERIES_COLORS = [
  CANTALE_THEME.emberGlow,
  CANTALE_THEME.gold,
  CANTALE_THEME.olive,
  CANTALE_THEME.copper,
  CANTALE_THEME.steel,
  CANTALE_THEME.ember,
];

type CantaleChartProps = {
  option: EChartsCoreOption;
  className?: string;
  label: string;
};

function tooltipBase() {
  return {
    backgroundColor: CANTALE_THEME.iron,
    borderColor: CANTALE_THEME.line,
    textStyle: { color: CANTALE_THEME.bone },
  };
}

function prefersReducedMotion(): boolean {
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/** Graphique ECharts aux couleurs Oriflamme — pas de thème violet générique. */
export function CantaleChart({ option, className = "", label }: CantaleChartProps) {
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const node = ref.current;
    if (!node) return;

    const chart = echarts.init(node, undefined, { renderer: "canvas" });
    chart.setOption({
      backgroundColor: "transparent",
      animation: !prefersReducedMotion(),
      color: SERIES_COLORS,
      textStyle: { color: CANTALE_THEME.steel, fontFamily: "inherit" },
      ...option,
    });

    const onResize = () => {
      if (!chart.isDisposed()) chart.resize();
    };
    window.addEventListener("resize", onResize);
    const observer = new ResizeObserver(onResize);
    observer.observe(node);

    return () => {
      observer.disconnect();
      window.removeEventListener("resize", onResize);
      if (!chart.isDisposed()) chart.dispose();
    };
  }, [option]);

  return <div ref={ref} role="img" aria-label={label} className={className} />;
}

export function rankingBarOption(
  labels: string[],
  values: number[],
  seriesName: string,
): EChartsCoreOption {
  return {
    tooltip: { trigger: "axis", ...tooltipBase() },
    grid: { left: 8, right: 12, top: 16, bottom: 8, containLabel: true },
    xAxis: {
      type: "value",
      axisLabel: { color: CANTALE_THEME.steel },
      splitLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    yAxis: {
      type: "category",
      data: labels,
      inverse: true,
      axisLabel: { color: CANTALE_THEME.bone },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    series: [
      {
        name: seriesName,
        type: "bar",
        data: values,
        barWidth: 14,
        itemStyle: { color: CANTALE_THEME.ember },
      },
    ],
  };
}

export function lineAreaOption(
  labels: string[],
  series: { name: string; values: number[]; area?: boolean }[],
): EChartsCoreOption {
  return {
    tooltip: { trigger: "axis", ...tooltipBase() },
    legend: {
      top: 0,
      textStyle: { color: CANTALE_THEME.steel },
    },
    grid: { left: 8, right: 13, top: 34, bottom: 8, containLabel: true },
    xAxis: {
      type: "category",
      data: labels,
      axisLabel: { color: CANTALE_THEME.steel, hideOverlap: true },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    yAxis: {
      type: "value",
      min: 0,
      axisLabel: { color: CANTALE_THEME.steel },
      splitLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    series: series.map((entry, index) => ({
      name: entry.name,
      type: "line",
      data: entry.values,
      smooth: false,
      showSymbol: entry.values.some((value) => value > 0),
      lineStyle: { width: 2, color: SERIES_COLORS[index % SERIES_COLORS.length] },
      itemStyle: { color: SERIES_COLORS[index % SERIES_COLORS.length] },
      areaStyle: entry.area
        ? { color: SERIES_COLORS[index % SERIES_COLORS.length], opacity: 0.16 }
        : undefined,
    })),
  };
}

export function verticalBarOption(
  labels: string[],
  values: number[],
  seriesName: string,
): EChartsCoreOption {
  return {
    tooltip: { trigger: "axis", ...tooltipBase() },
    grid: { left: 8, right: 12, top: 16, bottom: 8, containLabel: true },
    xAxis: {
      type: "category",
      data: labels,
      axisLabel: { color: CANTALE_THEME.bone, interval: 0, rotate: labels.length > 6 ? 24 : 0 },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    yAxis: {
      type: "value",
      min: 0,
      axisLabel: { color: CANTALE_THEME.steel },
      splitLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    series: [
      {
        name: seriesName,
        type: "bar",
        data: values,
        barWidth: 18,
        itemStyle: { color: CANTALE_THEME.ember },
      },
    ],
  };
}

export function stackedBarOption(
  labels: string[],
  series: { name: string; values: number[] }[],
): EChartsCoreOption {
  return {
    tooltip: { trigger: "axis", ...tooltipBase() },
    legend: { top: 0, textStyle: { color: CANTALE_THEME.steel } },
    grid: { left: 8, right: 12, top: 34, bottom: 8, containLabel: true },
    xAxis: {
      type: "category",
      data: labels,
      axisLabel: { color: CANTALE_THEME.bone },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    yAxis: {
      type: "value",
      min: 0,
      axisLabel: { color: CANTALE_THEME.steel },
      splitLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    series: series.map((entry, index) => ({
      name: entry.name,
      type: "bar",
      stack: "total",
      data: entry.values,
      itemStyle: { color: SERIES_COLORS[index % SERIES_COLORS.length] },
    })),
  };
}

export function donutOption(
  slices: { name: string; value: number }[],
  seriesName: string,
): EChartsCoreOption {
  const data =
    slices.length > 0
      ? slices
      : [
          { name: "Aucune donnée", value: 0 },
        ];
  return {
    tooltip: { trigger: "item", ...tooltipBase() },
    legend: { bottom: 0, textStyle: { color: CANTALE_THEME.steel } },
    series: [
      {
        name: seriesName,
        type: "pie",
        radius: ["48%", "72%"],
        center: ["50%", "46%"],
        data,
        stillShowZeroSum: false,
        label: { color: CANTALE_THEME.bone },
        itemStyle: { borderColor: CANTALE_THEME.iron, borderWidth: 2 },
      },
    ],
  };
}

export function radarOption(
  indicators: { name: string; max: number }[],
  values: number[],
  seriesName: string,
): EChartsCoreOption {
  return {
    tooltip: { ...tooltipBase() },
    radar: {
      indicator: indicators,
      axisName: { color: CANTALE_THEME.bone },
      splitLine: { lineStyle: { color: CANTALE_THEME.line } },
      splitArea: { areaStyle: { color: ["transparent", "rgba(203,184,146,0.18)"] } },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    series: [
      {
        type: "radar",
        data: [
          {
            value: values,
            name: seriesName,
            areaStyle: { color: CANTALE_THEME.ember, opacity: 0.18 },
            lineStyle: { color: CANTALE_THEME.ember },
            itemStyle: { color: CANTALE_THEME.gold },
          },
        ],
      },
    ],
  };
}

export function heatmapOption(
  xLabels: string[],
  yLabels: string[],
  cells: [number, number, number][],
): EChartsCoreOption {
  const max = Math.max(1, ...cells.map((cell) => cell[2]));
  return {
    tooltip: {
      ...tooltipBase(),
      formatter: (params: { data?: [number, number, number] }) => {
        const data = params.data;
        if (!data) return "";
        return `${yLabels[data[1]]} · ${xLabels[data[0]]} h<br/>${data[2]}`;
      },
    },
    grid: { left: 8, right: 21, top: 8, bottom: 34, containLabel: true },
    xAxis: {
      type: "category",
      data: xLabels,
      axisLabel: { color: CANTALE_THEME.steel, fontSize: 10, hideOverlap: true },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    yAxis: {
      type: "category",
      data: yLabels,
      axisLabel: { color: CANTALE_THEME.bone },
      axisLine: { lineStyle: { color: CANTALE_THEME.line } },
    },
    visualMap: {
      min: 0,
      max,
      calculable: false,
      orient: "horizontal",
      left: "center",
      bottom: 0,
      inRange: { color: ["#2a241c", "#d4af37", "#9e1b14"] },
      textStyle: { color: CANTALE_THEME.steel },
    },
    series: [
      {
        type: "heatmap",
        data: cells,
        emphasis: { itemStyle: { borderColor: CANTALE_THEME.bone, borderWidth: 1 } },
      },
    ],
  };
}

export function gaugeOption(value: number, max: number, name: string): EChartsCoreOption {
  const safeMax = max > 0 ? max : 1;
  return {
    series: [
      {
        type: "gauge",
        min: 0,
        max: safeMax,
        startAngle: 210,
        endAngle: -30,
        progress: { show: true, width: 13, itemStyle: { color: CANTALE_THEME.ember } },
        axisLine: { lineStyle: { width: 13, color: [[1, CANTALE_THEME.line]] } },
        axisTick: { show: false },
        splitLine: { length: 8, lineStyle: { color: CANTALE_THEME.steel } },
        axisLabel: { color: CANTALE_THEME.steel, distance: 13 },
        pointer: { itemStyle: { color: CANTALE_THEME.gold } },
        anchor: { show: true, size: 8, itemStyle: { color: CANTALE_THEME.gold } },
        title: { color: CANTALE_THEME.steel, offsetCenter: [0, "72%"], fontSize: 11 },
        detail: {
          valueAnimation: true,
          color: CANTALE_THEME.bone,
          fontSize: 21,
          offsetCenter: [0, "42%"],
          formatter: (current: number) => `${Math.round(current)}`,
        },
        data: [{ value, name }],
      },
    ],
  };
}

export function sankeyOption(
  nodes: { name: string }[],
  links: { source: string; target: string; value: number }[],
): EChartsCoreOption {
  return {
    tooltip: { trigger: "item", ...tooltipBase() },
    series: [
      {
        type: "sankey",
        data: nodes,
        links,
        emphasis: { focus: "adjacency" },
        lineStyle: { color: "gradient", curveness: 0.5, opacity: 0.35 },
        itemStyle: { color: CANTALE_THEME.ember, borderColor: CANTALE_THEME.line },
        label: { color: CANTALE_THEME.bone },
      },
    ],
  };
}
