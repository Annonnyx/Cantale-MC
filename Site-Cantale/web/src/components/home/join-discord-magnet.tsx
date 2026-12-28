"use client";

import AttractButton from "@/components/kokonutui/attract-button";
import { useLightExperience } from "@/lib/experience";
import { DISCORD_URL } from "@/lib/site-seo";

export function JoinDiscordMagnet() {
  const light = useLightExperience();

  if (light) {
    return (
      <a
        href={DISCORD_URL}
        target="_blank"
        rel="noopener noreferrer"
        className="pressable inline-flex h-auto items-center border border-ember bg-transparent px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone"
      >
        Rejoindre le Discord
      </a>
    );
  }

  return (
    <AttractButton
      className="h-auto min-w-0 rounded-none border border-ember bg-transparent px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone dark:bg-transparent dark:text-ember-glow dark:hover:bg-ember dark:hover:text-bone"
      containerClassName="text-gold"
      onClick={() => {
        window.open(DISCORD_URL, "_blank", "noopener,noreferrer");
      }}
    >
      Rejoindre le Discord
    </AttractButton>
  );
}
