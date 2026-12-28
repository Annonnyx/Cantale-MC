"use client";

import { useEffect, useRef } from "react";
import * as echarts from "echarts/core";
import { BarChart, RadarChart } from "echarts/charts";
import { GridComponent, RadarComponent, TooltipComponent } from "echarts/components";
import { CanvasRenderer } from "echarts/renderers";
import type { DaPalette } from "./da-tokens";

echarts.use([BarChart, RadarChart, GridComponent, RadarComponent, TooltipComponent, CanvasRenderer]);

/** Échantillon de forme uniquement — aucun score S1 inventé comme classement live. */
const SAMPLE_LABELS = ["Aube", "Silex", "Rive", "Cendre"];
const SAMPLE_VALUES = [34, 21, 13, 8];

export function DaChart({
  palette,
  label,
  kind = "bar",
}: {
  palette: DaPalette;
  label: string;
  kind?: "bar" | "radar";
}) {
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const node = ref.current;
    if (!node) return;

    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const chart = echarts.init(node, undefined, { renderer: "canvas" });

    if (kind === "radar") {
      chart.setOption({
        backgroundColor: "transparent",
        animation: !reduce,
        textStyle: { color: palette.muted, fontFamily: "inherit" },
        tooltip: {
          backgroundColor: palette.surface,
          borderColor: palette.line,
          textStyle: { color: palette.fg },
        },
        radar: {
          indicator: [
            { name: "Hub", max: 34 },
            { name: "Citadelles", max: 34 },
            { name: "Ressources", max: 34 },
            { name: "Warzone", max: 34 },
          ],
          axisName: { color: palette.fg },
          splitLine: { lineStyle: { color: palette.line } },
          splitArea: { areaStyle: { color: ["transparent", palette.bgDeep] } },
          axisLine: { lineStyle: { color: palette.line } },
        },
        series: [
          {
            type: "radar",
            data: [
              {
                value: [21, 34, 13, 8],
                name: "Échantillon Fibonacci",
                areaStyle: { color: palette.accent, opacity: 0.18 },
                lineStyle: { color: palette.accent },
                itemStyle: { color: palette.metal },
              },
            ],
          },
        ],
      });
    } else {
      chart.setOption({
        backgroundColor: "transparent",
        animation: !reduce,
        textStyle: { color: palette.muted, fontFamily: "inherit" },
        tooltip: {
          trigger: "axis",
          backgroundColor: palette.surface,
          borderColor: palette.line,
          textStyle: { color: palette.fg },
        },
        grid: { left: 8, right: 13, top: 13, bottom: 8, containLabel: true },
        xAxis: {
          type: "value",
          axisLabel: { color: palette.muted },
          splitLine: { lineStyle: { color: palette.line } },
        },
        yAxis: {
          type: "category",
          data: SAMPLE_LABELS,
          inverse: true,
          axisLabel: { color: palette.fg },
          axisLine: { lineStyle: { color: palette.line } },
        },
        series: [
          {
            name: "Échantillon",
            type: "bar",
            data: SAMPLE_VALUES,
            barWidth: 13,
            showBackground: true,
            backgroundStyle: { color: palette.line },
            itemStyle: { color: palette.accent },
          },
        ],
      });
    }

    const onResize = () => chart.resize();
    window.addEventListener("resize", onResize);
    const observer = new ResizeObserver(onResize);
    observer.observe(node);

    return () => {
      observer.disconnect();
      window.removeEventListener("resize", onResize);
      chart.dispose();
    };
  }, [palette, kind]);

  return <div ref={ref} role="img" aria-label={label} className="h-[144px] w-full" />;
}
