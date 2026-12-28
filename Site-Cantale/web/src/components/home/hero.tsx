"use client";

import Threads from "@/components/Threads";
import SplitText from "@/components/SplitText";
import { useLightExperience } from "@/lib/experience";

export function Hero() {
  const light = useLightExperience();

  return (
    <section
      aria-label="CANTALE"
      className="hero-keep relative flex min-h-svh items-center justify-center overflow-hidden bg-ash-deep px-4"
    >
      {light ? null : (
        <div aria-hidden className="pointer-events-none absolute inset-0 opacity-[0.42]">
          <Threads
            color="#d4af37"
            accentColor="#9e1b14"
            enableMouseInteraction
            parting={0.34}
            amplitude={1.3}
            distance={0.34}
            lineCount={55}
            thickness={0.55}
            speed={0.45}
            opacity={0.7}
            fade={0.18}
          />
        </div>
      )}

      {light ? (
        <h1 className="relative font-hero leading-none tracking-[0.06em] text-bone">CANTALE</h1>
      ) : (
        <SplitText
          text="CANTALE"
          tag="h1"
          trigger="load"
          effect="rise"
          splitType="chars"
          delay={55}
          duration={0.89}
          staggerFrom="center"
          textAlign="center"
          className="relative font-hero leading-none tracking-[0.06em] text-bone"
        />
      )}
    </section>
  );
}
