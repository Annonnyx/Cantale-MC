"use client";

import { useState } from "react";
import {
  BEDROCK_PORT,
  BEDROCK_VERSION,
  JAVA_PORT,
  JAVA_VERSION,
  SERVER_IP,
} from "@/lib/site-seo";

type Edition = "java" | "bedrock";

const STEPS: Record<Edition, { title: string; text: string }[]> = {
  java: [
    {
      title: "Ouvre Minecraft Java",
      text: `Version ${JAVA_VERSION}. Les clients 1.21 et suivants passent aussi.`,
    },
    {
      title: "Ajoute le serveur",
      text: `Multijoueur → Ajouter un serveur. Adresse ${SERVER_IP}, port ${JAVA_PORT}.`,
    },
    {
      title: "Connecte-toi",
      text: "Le hub, le tutoriel et le kit t'accueillent dès la première connexion.",
    },
  ],
  bedrock: [
    {
      title: "Ouvre Minecraft Bedrock",
      text: `Version ${BEDROCK_VERSION}, mise à jour depuis le store de ta plateforme.`,
    },
    {
      title: "Ajoute le serveur",
      text: `Jouer → Serveurs → Ajouter. Adresse ${SERVER_IP}, port ${BEDROCK_PORT}.`,
    },
    {
      title: "Connecte-toi",
      text: "Même monde que Java. Pas de minimap Fabric : les territoires restent lisibles en jeu.",
    },
  ],
};

export function JoinGuide() {
  const [edition, setEdition] = useState<Edition>("java");

  return (
    <div className="flex w-full max-w-2xl flex-col gap-5 text-left">
      <div
        role="tablist"
        aria-label="Édition Minecraft"
        className="flex border border-iron-line"
      >
        {(
          [
            ["java", "Java"],
            ["bedrock", "Bedrock"],
          ] as const
        ).map(([id, label]) => {
          const selected = edition === id;
          return (
            <button
              key={id}
              type="button"
              role="tab"
              aria-selected={selected}
              id={`join-tab-${id}`}
              aria-controls={`join-panel-${id}`}
              onClick={() => setEdition(id)}
              className={`pressable flex-1 px-4 py-3 font-tech text-[11px] uppercase tracking-[0.22em] ${
                selected
                  ? "bg-iron text-bone"
                  : "bg-transparent text-steel-light hover:text-bone"
              }`}
            >
              {label}
            </button>
          );
        })}
      </div>

      {(Object.keys(STEPS) as Edition[]).map((id) => (
        <ol
          key={id}
          role="tabpanel"
          id={`join-panel-${id}`}
          aria-labelledby={`join-tab-${id}`}
          hidden={edition !== id}
          className={`gap-3 sm:grid-cols-3 ${edition === id ? "grid" : "hidden"}`}
        >
          {STEPS[id].map((step, index) => (
            <li key={step.title} className="border border-iron-line bg-iron p-4">
              <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-ember-glow">
                {String(index + 1).padStart(2, "0")}
              </span>
              <h3 className="mt-2 font-display text-base font-semibold text-bone">{step.title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-steel">{step.text}</p>
            </li>
          ))}
        </ol>
      ))}
    </div>
  );
}
