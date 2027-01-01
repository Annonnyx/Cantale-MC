"use client";

import AttractButton from "@/components/kokonutui/attract-button";
import { useLightExperience } from "@/lib/experience";
import Link from "next/link";
import { useRouter } from "next/navigation";

export function JoinDiscordMagnet() {
  const router = useRouter();
  const light = useLightExperience();

  if (light) {
    return (
      <Link
        href="/discord"
        className="pressable inline-flex h-auto items-center border border-ember bg-transparent px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone"
      >
        Découvrir le Discord
      </Link>
    );
  }

  return (
    <AttractButton
      className="h-auto min-w-0 rounded-none border border-ember bg-transparent px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone dark:bg-transparent dark:text-ember-glow dark:hover:bg-ember dark:hover:text-bone"
      containerClassName="text-gold"
      onClick={() => {
        router.push("/discord");
      }}
    >
      Découvrir le Discord
    </AttractButton>
  );
}
