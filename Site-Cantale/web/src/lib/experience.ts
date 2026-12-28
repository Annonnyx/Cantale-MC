"use client";

import { useEffect, useState } from "react";

/**
 * Mobile / pointeur grossier / reduced-motion : on allège WebGL, Lenis, GSAP.
 * Le desktop (pointeur fin, hover) garde le rendu Oriflamme complet.
 */
export function isLightExperience(): boolean {
  if (typeof window === "undefined") return false;
  return (
    window.matchMedia("(prefers-reduced-motion: reduce)").matches ||
    window.matchMedia("(pointer: coarse)").matches ||
    window.matchMedia("(max-width: 767px)").matches
  );
}

export function useLightExperience(): boolean {
  // true au premier rendu : le mobile n'instancie jamais WebGL / Lenis.
  // Le desktop réactive le rendu complet dès l'hydratation.
  const [light, setLight] = useState(true);

  useEffect(() => {
    const queries = [
      window.matchMedia("(prefers-reduced-motion: reduce)"),
      window.matchMedia("(pointer: coarse)"),
      window.matchMedia("(max-width: 767px)"),
    ];
    const update = () => setLight(isLightExperience());
    update();
    for (const query of queries) query.addEventListener("change", update);
    return () => {
      for (const query of queries) query.removeEventListener("change", update);
    };
  }, []);

  return light;
}
