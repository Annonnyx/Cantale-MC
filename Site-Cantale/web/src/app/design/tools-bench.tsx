"use client";

import AttractButton from "@/components/kokonutui/attract-button";
import BackgroundPaths from "@/components/kokonutui/background-paths";
import HoldButton from "@/components/kokonutui/hold-button";
import SplitFlapText from "@/components/kokonutui/split-flap-text";
import SplitText from "@/components/SplitText";
import Threads from "@/components/Threads";
import Button4 from "@/components/watermelon/button-4";
import { OriflammeDraw } from "./oriflamme-draw";

export function ToolsBench() {
  return (
    <section className="flex flex-col border-t border-iron-line/60 py-[55px]" style={{ gap: 34 }}>
      <div className="flex flex-col" style={{ gap: 13 }}>
        <h2 className="font-display text-2xl font-semibold text-bone">Outils installés</h2>
        <p className="max-w-2xl text-sm leading-relaxed text-steel">
          Composants tirés des registres Kokonut UI, React Bits et Watermelon, plus Anime.js
          pour le tracé SVG. Lenis, GSAP et ECharts restent en place sur le site et les planches.
        </p>
      </div>

      <div className="grid gap-[21px] lg:grid-cols-2">
        <div className="relative min-h-[233px] overflow-hidden border border-iron-line bg-ash-deep">
          <div className="absolute inset-0 opacity-70">
            <Threads
              color="#c9a227"
              accentColor="#b42318"
              enableMouseInteraction
              parting={0.4}
              lineCount={34}
              opacity={0.8}
            />
          </div>
          <div className="relative flex h-full min-h-[233px] items-center justify-center">
            <SplitText
              text="CANTALE"
              tag="p"
              trigger="view"
              effect="rise"
              className="font-hero text-5xl tracking-[0.12em] text-bone"
            />
          </div>
          <p className="absolute bottom-[13px] left-[13px] font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
            React Bits — Threads + SplitText
          </p>
        </div>

        <BackgroundPaths
          count={34}
          spread={0.85}
          angle={-8}
          className="min-h-[233px] border border-iron-line bg-ash-deep text-gold"
        >
          <div className="relative flex flex-col items-center" style={{ gap: 13 }}>
            <span className="font-hero text-4xl tracking-[0.16em] text-bone">CANTALE</span>
            <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
              Kokonut UI — Background Paths
            </span>
          </div>
        </BackgroundPaths>
      </div>

      <div className="flex flex-col border border-iron-line bg-ash-deep p-[21px]" style={{ gap: 21 }}>
        <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
          Anime.js — createDrawable
        </span>
        <OriflammeDraw />
      </div>

      <div className="flex flex-col" style={{ gap: 13 }}>
        <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
          Kokonut UI — Split Flap
        </span>
        <SplitFlapText
          words={["CANTALE", "SAISON 1", "ROYAUMES", "WARZONE"]}
          className="text-bone"
          tileClassName="bg-iron text-bone"
        />
      </div>

      <div className="flex flex-wrap items-center" style={{ gap: 21 }}>
        <AttractButton
          className="h-auto min-w-0 rounded-none border border-ember bg-ember px-[21px] py-[13px] font-tech text-[11px] uppercase tracking-[0.22em] text-bone hover:bg-ember-glow"
          containerClassName="text-gold"
        >
          Rejoindre
        </AttractButton>
        <HoldButton
          variant="orange"
          holdDuration={890}
          holdingLabel="Maintenir"
          completeLabel="Copié"
          className="rounded-none font-tech text-[11px] uppercase tracking-[0.18em]"
        >
          Maintenir pour copier
        </HoldButton>
        <div className="flex flex-col" style={{ gap: 8 }}>
          <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
            Watermelon UI — Button 4
          </span>
          <Button4 />
        </div>
      </div>
    </section>
  );
}
