"use client";

import { useEffect, useRef } from "react";
import { animate, stagger, svg } from "animejs";

export function OriflammeDraw() {
  const ref = useRef<SVGSVGElement>(null);

  useEffect(() => {
    const root = ref.current;
    if (!root) return;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      root.querySelectorAll<SVGGeometryElement>(".oriflamme-line").forEach((line) => {
        line.style.strokeDasharray = "none";
      });
      return;
    }

    const lines = root.querySelectorAll(".oriflamme-line");
    const animation = animate(svg.createDrawable(lines), {
      draw: ["0 0", "0 1"],
      ease: "inOutQuad",
      duration: 1440,
      delay: stagger(89),
    });

    return () => {
      animation.revert();
    };
  }, []);

  return (
    <svg
      ref={ref}
      viewBox="0 0 233 89"
      className="h-[89px] w-full"
      aria-hidden
    >
      <path
        className="oriflamme-line"
        d="M8 13 H180 L225 44.5 L180 76 H8 Z"
        fill="none"
        stroke="#c9a227"
        strokeWidth="1.5"
      />
      <path
        className="oriflamme-line"
        d="M21 21 H168 L201 44.5 L168 68 H21 Z"
        fill="none"
        stroke="#b42318"
        strokeWidth="1.5"
      />
    </svg>
  );
}
