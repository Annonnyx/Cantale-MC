"use client";

import { useEffect } from "react";
import { usePathname } from "next/navigation";
import { animate } from "animejs";

function prefersReducedMotion(): boolean {
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/** Anime.js sur les boutons et cartes pressables, partout. */
export function PressMotion() {
  const pathname = usePathname();

  useEffect(() => {
    if (prefersReducedMotion()) return;
    if (!window.matchMedia("(hover: hover) and (pointer: fine)").matches) return;

    const nodes = Array.from(
      document.querySelectorAll<HTMLElement>(".pressable, .card-lift, .card-soft"),
    );

    const cleanups = nodes.map((node) => {
      const enter = () => {
        animate(node, { y: -3, duration: 180, ease: "out(3)" });
      };
      const leave = () => {
        animate(node, { y: 0, duration: 220, ease: "out(3)" });
      };
      const down = () => {
        animate(node, { y: 1, duration: 80, ease: "out(2)" });
      };
      node.addEventListener("pointerenter", enter);
      node.addEventListener("pointerleave", leave);
      node.addEventListener("pointerdown", down);
      node.addEventListener("pointerup", enter);
      return () => {
        node.removeEventListener("pointerenter", enter);
        node.removeEventListener("pointerleave", leave);
        node.removeEventListener("pointerdown", down);
        node.removeEventListener("pointerup", enter);
      };
    });

    return () => cleanups.forEach((cleanup) => cleanup());
  }, [pathname]);

  return null;
}
