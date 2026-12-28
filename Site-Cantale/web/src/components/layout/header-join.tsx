"use client";

import AttractButton from "@/components/kokonutui/attract-button";
import { useLightExperience } from "@/lib/experience";

export function HeaderJoin() {
  const light = useLightExperience();

  if (light) {
    return (
      <a
        href="/#rejoindre"
        className="pressable inline-flex h-auto items-center border border-ember bg-ember px-4 py-2 font-tech text-[11px] uppercase tracking-[0.22em] text-bone hover:bg-ember-glow"
      >
        Rejoindre
      </a>
    );
  }

  return (
    <AttractButton
      density={0.7}
      radius={34}
      className="h-auto min-w-0 rounded-none border border-ember bg-ember px-4 py-2 font-tech text-[11px] uppercase tracking-[0.22em] text-bone hover:bg-ember-glow dark:bg-ember dark:text-bone dark:hover:bg-ember-glow"
      containerClassName="text-gold"
      onClick={() => {
        window.location.assign("/#rejoindre");
      }}
    >
      Rejoindre
    </AttractButton>
  );
}
