"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { CantaleChart, rankingBarOption } from "@/components/charts/cantale-chart";
import { kingdomPath } from "@/lib/site-seo";
import type { KingdomBoard, KingdomBoardId, KingdomRankingsPayload } from "@/server/repo/kingdom-rankings";

const BOARDS = [
  {
    id: "pvp",
    label: "PvP",
    score: "Kills warzone, victoires de siège, primes, tournois PvP.",
  },
  {
    id: "build",
    label: "Build",
    score: "Grille staff : originalité, technique, taille, finition — total /100.",
  },
  {
    id: "economie",
    label: "Économie",
    score: "Cantox cumulés banque + membres, hors transferts fictifs.",
  },
  {
    id: "events",
    label: "Events",
    score: "Mini-jeux du soir, events aléatoires, tournois du week-end.",
  },
] as const;

const NUMBER_FORMATTER = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 1 });

function formatScore(value: number): string {
  return NUMBER_FORMATTER.format(value);
}

function emptyCopy(board: KingdomBoard | undefined, label: string): { title: string; text: string } {
  if (!board || !board.available) {
    return {
      title: "Le registre ne répond pas.",
      text: `Le tableau ${label} est indisponible pour l'instant. Aucun score n'est inventé en attendant.`,
    };
  }
  return {
    title: `Aucun score ${label} consigné.`,
    text: "Le tableau s'ouvre dès qu'un royaume a un score Saison 1 strictement positif. Les votes d'ambiance restent plafonnés à 5 %.",
  };
}

export function ClassementsS1({ boards }: { boards: KingdomRankingsPayload | null }) {
  const [boardId, setBoardId] = useState<KingdomBoardId>("pvp");
  const currentMeta = BOARDS.find((entry) => entry.id === boardId) ?? BOARDS[0];
  const current = boards?.[boardId];
  const entries = current?.entries ?? [];
  const showBoard = Boolean(current?.available && entries.length > 0);

  const chart = useMemo(() => {
    const top = entries.slice(0, 10);
    return rankingBarOption(
      top.map((entry) => entry.name),
      top.map((entry) => entry.score),
      currentMeta.label,
    );
  }, [entries, currentMeta.label]);

  const vacant = emptyCopy(current, currentMeta.label);

  return (
    <div className="flex flex-col gap-10">
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {BOARDS.map((entry, index) => {
          const active = boardId === entry.id;
          const live = boards?.[entry.id];
          const count = live?.entries.length ?? 0;
          return (
            <button
              key={entry.id}
              type="button"
              aria-pressed={active}
              onClick={() => setBoardId(entry.id)}
              className={`flex flex-col gap-3 border p-5 text-left ${
                active
                  ? "border-ember bg-iron"
                  : "border-iron-line bg-iron hover:border-steel"
              }`}
            >
              <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">
                {String(index + 1).padStart(2, "0")} — Royaume
              </span>
              <span className="font-display text-xl font-semibold text-bone">{entry.label}</span>
              <span className="text-sm leading-relaxed text-steel">{entry.score}</span>
              <span className="font-tech text-[10px] uppercase tracking-[0.2em] text-ember-glow">
                {!live || !live.available
                  ? "Indisponible"
                  : count === 0
                    ? "Aucun score"
                    : `${count} royaume${count > 1 ? "s" : ""}`}
              </span>
            </button>
          );
        })}
      </div>

      <div className="grid gap-4 lg:grid-cols-[1.1fr_0.9fr]">
        <div className="border border-iron-line bg-iron p-6 sm:p-8">
          <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">
            {currentMeta.label} — tableau
          </span>
          {showBoard ? (
            <>
              <CantaleChart
                option={chart}
                label={`Classement ${currentMeta.label} des royaumes`}
                className="mt-6 h-72 w-full"
              />
              <ol className="mt-6 flex flex-col gap-2">
                {entries.map((entry) => (
                  <li
                    key={entry.factionId}
                    className="flex items-baseline justify-between gap-4 border border-iron-line/60 px-4 py-3"
                  >
                    <span className="flex min-w-0 items-baseline gap-3">
                      <span className="font-tech text-[10px] uppercase tracking-[0.2em] text-steel">
                        {String(entry.rank).padStart(2, "0")}
                      </span>
                      <Link
                        href={kingdomPath(entry.name)}
                        className="truncate font-display text-base font-semibold text-bone hover:text-ember-glow"
                      >
                        {entry.name}
                      </Link>
                      <span className="font-tech text-[10px] uppercase tracking-[0.18em] text-steel">
                        [{entry.tag}]
                      </span>
                    </span>
                    <span className="shrink-0 font-display text-base font-semibold text-bone">
                      {formatScore(entry.score)}
                    </span>
                  </li>
                ))}
              </ol>
            </>
          ) : (
            <>
              <p className="mt-6 font-display text-2xl font-semibold text-bone">{vacant.title}</p>
              <p className="mt-3 max-w-md text-sm leading-relaxed text-steel">{vacant.text}</p>
            </>
          )}
        </div>
        <div className="flex flex-col gap-4 border border-iron-line bg-iron p-6 sm:p-8">
          <p className="font-display text-xl font-semibold text-bone">
            {showBoard
              ? `Le tableau ${currentMeta.label} lit les scores du serveur.`
              : vacant.title}
          </p>
          <p className="text-sm leading-relaxed text-steel">{currentMeta.score}</p>
          <p className="text-sm leading-relaxed text-steel">
            Les votes restent un bonus d&apos;ambiance, plafonné à 5&nbsp;% du score.
            Les classements joueur (kills, Cantox) restent hors vitrine.
          </p>
        </div>
      </div>
    </div>
  );
}
