"use client";

import ParticleButton from "@/components/kokonutui/particle-button";
import { useLightExperience } from "@/lib/experience";
import { SERVER_IP } from "@/lib/site-seo";

export function CopyIp({ className = "" }: { className?: string }) {
  const light = useLightExperience();

  return (
    <ParticleButton
      variant="outline"
      pendingLabel="Copie"
      successLabel="Copié"
      errorLabel="Échec"
      successDuration={1600}
      particles={!light}
      className={`pressable h-auto rounded-none border-iron-line bg-iron px-4 py-2.5 font-tech text-xs tracking-[0.14em] text-bone hover:border-ember hover:bg-iron ${className}`}
      onClick={async () => {
        await navigator.clipboard.writeText(SERVER_IP);
      }}
    >
      <span className="font-tech text-xs tracking-[0.14em]">{SERVER_IP}</span>
      <span className="font-tech text-[10px] uppercase tracking-[0.2em] text-steel-light">
        Copier
      </span>
    </ParticleButton>
  );
}
