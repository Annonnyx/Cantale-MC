import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/site-seo";
import { getKingdomRankings, type KingdomRankingsPayload } from "@/server/repo/kingdom-rankings";
import { ClassementsS1 } from "./classements-s1";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Classements",
  description:
    "Les quatre classements de royaume de CANTALE Saison 1 : PvP, Build, Économie et Events.",
  path: "/classements",
});

export default async function ClassementsPage() {
  let boards: KingdomRankingsPayload | null = null;
  try {
    boards = await getKingdomRankings(25);
  } catch {
    boards = null;
  }

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <header className="flex flex-col gap-4 pb-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Saison 1 — tableaux de royaume
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Classements
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          Quatre tableaux, quatre façons de peser : PvP, Build, Économie, Events.
          Un bâtisseur, un farmer et un combattant peuvent porter leur royaume.
          Les votes restent un bonus d&apos;ambiance, plafonné à 5&nbsp;% du score.
        </p>
      </header>
      <ClassementsS1 boards={boards} />
    </main>
  );
}
