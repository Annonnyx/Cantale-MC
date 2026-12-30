"use client";

import SplitFlapText from "@/components/kokonutui/split-flap-text";
import { useLightExperience } from "@/lib/experience";

const WORDS = ["PLAY.CANTALE.WORLD", "SAISON 1", "ROYAUMES", "BUILD PVP FARM", "MONDE EVENT", "COURONNES"];

export function RegistreStrip() {
  const light = useLightExperience();

  return (
    <div className="flex justify-center overflow-hidden border-y border-iron-line/60 bg-ash-deep px-4 py-5">
      {light ? (
        <p className="font-tech text-sm uppercase tracking-[0.28em] text-bone sm:text-base">
          {WORDS[0]}
        </p>
      ) : (
        <SplitFlapText
          words={WORDS}
          className="text-bone"
          tileClassName="bg-iron text-bone"
        />
      )}
    </div>
  );
}
