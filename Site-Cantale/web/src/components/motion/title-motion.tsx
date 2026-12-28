"use client";

import { useEffect } from "react";
import { usePathname } from "next/navigation";
import { animate, stagger, splitText } from "animejs";
import { isLightExperience } from "@/lib/experience";

function isReactHydrated(node: Element): boolean {
  return Object.getOwnPropertyNames(node).some(
    (key) => key.startsWith("__reactFiber") || key.startsWith("__reactProps"),
  );
}

/** Anime.js splitText sur les titres de page, hors hero CANTALE. */
export function TitleMotion() {
  const pathname = usePathname();

  useEffect(() => {
    if (isLightExperience()) return;

    let cancelled = false;
    let frame = 0;
    let attempts = 0;
    const splits: ReturnType<typeof splitText>[] = [];
    const animations: ReturnType<typeof animate>[] = [];

    const run = () => {
      if (cancelled) return;

      const titles = Array.from(
        document.querySelectorAll<HTMLElement>("main h1, main h2.font-display"),
      ).filter(
        (node) =>
          !node.closest(".hero-keep") &&
          !node.classList.contains("split-parent") &&
          !node.dataset.noSplit,
      );

      for (const node of titles) {
        const split = splitText(node, {
          chars: { wrap: "clip" },
        });
        splits.push(split);
        animations.push(
          animate(split.chars, {
            y: ["110%", "0%"],
            opacity: [0, 1],
            duration: 550,
            delay: stagger(21),
            ease: "out(3)",
          }),
        );
      }
    };

    // splitText duplique le texte du titre (copie accessible + glyphes).
    // Il ne doit toucher le DOM qu'après hydratation React, sinon /stats
    // voit « StatistiquesStatistiques » côté serveur et casse l'arbre.
    const waitForHydration = () => {
      if (cancelled) return;
      const titles = Array.from(
        document.querySelectorAll<HTMLElement>("main h1, main h2.font-display"),
      );
      if (titles.length > 0 && titles.some((node) => !isReactHydrated(node))) {
        attempts += 1;
        if (attempts < 600) frame = requestAnimationFrame(waitForHydration);
        return;
      }
      run();
    };
    frame = requestAnimationFrame(waitForHydration);

    return () => {
      cancelled = true;
      cancelAnimationFrame(frame);
      animations.forEach((animation) => animation.revert());
      splits.forEach((split) => split.revert());
    };
  }, [pathname]);

  return null;
}
