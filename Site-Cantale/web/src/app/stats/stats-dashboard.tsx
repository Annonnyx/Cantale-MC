"use client";

import { useMemo, useRef, useState } from "react";
import { gsap } from "gsap";
import { useGSAP } from "@gsap/react";
import SplitFlapText from "@/components/kokonutui/split-flap-text";
import SlideTextButton from "@/components/kokonutui/slide-text-button";
import SplitText from "@/components/SplitText";
import Threads from "@/components/Threads";
import Button4 from "@/components/watermelon/button-4";
import { PlayerLink } from "@/components/player/player-link";
import { OriflammeSelect } from "@/components/ui/oriflamme-select";
import type { StatsPayload } from "@/server/repo/stats";
import { StatsKpi } from "./stats-kpi";
import {
  BarCard,
  DonutCard,
  GaugeCard,
  HeatmapCard,
  LineCard,
  RadarCard,
  RankingCard,
  SankeyCard,
  StackedCard,
} from "./stats-charts";

gsap.registerPlugin(useGSAP);

const PERIODS = [
  { id: "total", label: "Saison" },
  { id: "mois", label: "Mois" },
  { id: "semaine", label: "Semaine" },
  { id: "jour", label: "Jour" },
] as const;

const WORLDS = [
  { id: "tous", label: "Tous" },
  { id: "hub", label: "Hub" },
  { id: "build", label: "Build" },
  { id: "ressources", label: "Ressources" },
  { id: "warzone", label: "Warzone" },
] as const;

type PeriodId = (typeof PERIODS)[number]["id"];
type WorldFilter = (typeof WORLDS)[number]["id"];

const NUMBER_FORMATTER = new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 0 });

function formatPlaytime(seconds: number): string {
  if (seconds <= 0) return "0 min";
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  if (hours === 0) return `${minutes} min`;
  return `${NUMBER_FORMATTER.format(hours)} h ${minutes} min`;
}

function sliceSeries(dates: string[], values: number[], period: PeriodId) {
  if (period === "total") return { dates, values };
  const take = period === "jour" ? 2 : period === "semaine" ? 7 : 30;
  return { dates: dates.slice(-take), values: values.slice(-take) };
}

function shortDate(value: string): string {
  const [, month, day] = value.split("-");
  return `${day}/${month}`;
}

function Section({
  kicker,
  title,
  children,
}: {
  kicker: string;
  title: string;
  children: React.ReactNode;
}) {
  return (
    <section className="reveal border-t border-iron-line/60 py-14 first:border-t-0 first:pt-0">
      <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">{kicker}</span>
      <h2 className="mt-3 font-display text-3xl font-semibold text-bone">{title}</h2>
      <div className="mt-8">{children}</div>
    </section>
  );
}

function FilterChip({
  active,
  children,
  onClick,
}: {
  active: boolean;
  children: React.ReactNode;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      aria-pressed={active}
      onClick={onClick}
      className={`pressable border px-3 py-2 font-tech text-[10px] uppercase tracking-[0.2em] ${
        active ? "border-ember bg-iron text-ember" : "border-iron-line/70 text-steel hover:border-steel"
      }`}
    >
      {children}
    </button>
  );
}

export function StatsDashboard({ data }: { data: StatsPayload }) {
  const root = useRef<HTMLDivElement>(null);
  const [period, setPeriod] = useState<PeriodId>("total");
  const [world, setWorld] = useState<WorldFilter>("tous");
  const [kingdomId, setKingdomId] = useState<number | "tous">("tous");

  useGSAP(
    () => {
      const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      if (reduce) return;
      gsap.from(".stats-kpi", {
        y: 21,
        opacity: 0,
        duration: 0.55,
        stagger: 0.05,
        ease: "power3.out",
      });
    },
    { scope: root },
  );

  const selectedKingdom =
    kingdomId === "tous" ? null : data.kingdoms.list.find((entry) => entry.id === kingdomId) ?? null;

  const visibleWorlds = useMemo(() => {
    if (world === "tous") return data.worlds.filter((entry) => entry.id !== "legacy" || entry.claims + entry.spawners + entry.homes > 0);
    return data.worlds.filter((entry) => entry.id === world);
  }, [data.worlds, world]);

  const playtimeSeries = sliceSeries(data.snapshots.playtime.dates, data.snapshots.playtime.values, period);
  const cantoxSeries = sliceSeries(data.snapshots.cantox.dates, data.snapshots.cantox.values, period);
  const killsSeries = sliceSeries(data.snapshots.kills.dates, data.snapshots.kills.values, period);
  const deathsSeries = sliceSeries(data.snapshots.deaths.dates, data.snapshots.deaths.values, period);
  const votesSeries = sliceSeries(data.snapshots.votes.dates, data.snapshots.votes.values, period);

  const kingdomBars = selectedKingdom ? [selectedKingdom] : data.kingdoms.list.slice(0, 8);
  const radarMax = Math.max(
    1,
    ...visibleWorlds.map((entry) => Math.max(entry.claims, entry.spawners, entry.homes, entry.reinforced)),
  );

  const occupancyEmpty = data.live.online === null;
  const snapshotsEmpty = !data.snapshots.available || data.snapshots.playtime.empty;
  const sankeyPlayerEmpty = data.players.unique <= 0;
  const chatEmpty = data.chat.heatmapEmpty;

  const flapText =
    data.live.online === null
      ? "HORS LIGNE"
      : `${String(data.live.online).padStart(3, "0")} EN LIGNE`;

  return (
    <div ref={root} className="flex flex-col">
      <header className="relative overflow-hidden border border-iron-line/40 bg-ash-deep px-5 py-10 sm:px-8">
        <div aria-hidden className="pointer-events-none absolute inset-0 opacity-30">
          <Threads
            color="#d4af37"
            accentColor="#9e1b14"
            enableMouseInteraction={false}
            lineCount={34}
            opacity={0.55}
            amplitude={0.8}
          />
        </div>
        <div className="relative flex flex-col gap-5">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Observatoire — Saison 1
          </span>
          <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
            Statistiques
          </h1>
          <SplitText
            text="Le registre compte. Les courbes s'ouvriront avec les relevés."
            tag="p"
            trigger="load"
            effect="fade"
            splitType="words"
            className="max-w-2xl text-base leading-relaxed text-steel"
          />
          <SplitFlapText text={flapText} length={14} className="text-bone" tileClassName="bg-ash text-bone" />
          <p className="max-w-2xl text-sm leading-relaxed text-steel">
            Respawn libre en Saison 1. Les Couronnes restent distinctes des Cantox, et ne sont
            jamais vendues comme monnaie de jeu. Les tableaux ci-dessous lisent le registre
            réel ; une case à zéro veut dire « pas encore de relevé », pas un score inventé.
          </p>
        </div>
      </header>

      <div className="mt-8 flex flex-col gap-4 border border-iron-line bg-iron p-5">
        <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">Filtres du registre</span>
        <div className="flex flex-wrap gap-2">
          {PERIODS.map((entry) => (
            <FilterChip key={entry.id} active={period === entry.id} onClick={() => setPeriod(entry.id)}>
              {entry.label}
            </FilterChip>
          ))}
        </div>
        <div className="flex flex-wrap gap-2">
          {WORLDS.map((entry) => (
            <FilterChip key={entry.id} active={world === entry.id} onClick={() => setWorld(entry.id)}>
              {entry.label}
            </FilterChip>
          ))}
        </div>
        <div className="flex max-w-md flex-col gap-2">
          <span
            id="stats-kingdom-label"
            className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel"
          >
            Royaume
          </span>
          <OriflammeSelect
            id="stats-kingdom"
            labelledBy="stats-kingdom-label"
            value={kingdomId === "tous" ? "tous" : String(kingdomId)}
            onChange={(next) => {
              setKingdomId(next === "tous" ? "tous" : Number(next));
            }}
            options={[
              { value: "tous", label: "Tous les royaumes" },
              ...data.kingdoms.list.map((kingdom) => ({
                value: String(kingdom.id),
                label: `${kingdom.name} [${kingdom.tag}]`,
              })),
            ]}
          />
        </div>
        {period !== "total" && !data.snapshots.available ? (
          <p className="text-sm text-steel">
            Les périodes jour / semaine / mois s&apos;appuient sur les snapshots quotidiens.
            En attendant, les cumuls de saison restent affichés, et les courbes restent à zéro.
          </p>
        ) : null}
      </div>

      <div className="pt-14">
        <Section kicker="01 — Temps réel" title="Le pouls du serveur">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatsKpi
              label="Joueurs en ligne"
              value={data.live.online}
              suffix={data.live.max ? `/ ${data.live.max}` : undefined}
              live
            />
            <StatsKpi label="Joueurs uniques" value={data.players.available ? data.players.unique : null} />
            <StatsKpi
              label="Nouveaux (7 jours)"
              value={data.players.available ? data.players.newLast7Days : null}
            />
            <StatsKpi
              label="TPS"
              value={data.live.tps}
              emptyNote="Pas de relevé TPS"
            />
            <StatsKpi
              label="Cantox en circulation"
              value={data.economy.available ? data.economy.cantoxCirculation : null}
            />
            <StatsKpi
              label="Votes enregistrés"
              value={data.votes.available ? data.votes.total : null}
            />
            <StatsKpi
              label="Comptes Discord liés"
              value={data.discord.available ? data.discord.links : null}
            />
            <StatsKpi
              label="Couronnes"
              value={data.economy.couronnes}
              emptyNote="Solde boutique — bientôt"
            />
          </div>
        </Section>

        <Section kicker="02 — Activité" title="Présence, mondes, sessions">
          <div className="grid gap-4 lg:grid-cols-3">
            <GaugeCard
              kicker="Jauge live"
              title="Occupation"
              value={data.live.online ?? 0}
              max={data.live.max ?? 100}
              name="En ligne"
              empty={occupancyEmpty}
              emptyLabel="Serveur muet — la jauge attend le prochain statut."
            />
            <GaugeCard
              kicker="Mondes S1"
              title={world === "tous" ? "Charge par monde" : `Monde ${world}`}
              value={visibleWorlds.reduce((sum, entry) => sum + (entry.occupancy ?? 0), 0)}
              max={Math.max(1, data.live.max ?? 100)}
              name="Joueurs"
              empty
              emptyLabel="L'occupation par monde n'est pas encore publiée."
            />
            <GaugeCard
              kicker="Sessions"
              title="Sessions consignées"
              value={data.sessions.count ?? 0}
              max={Math.max(1, data.players.unique)}
              name="Sessions"
              empty
              emptyLabel="Aucun journal de sessions — compteur prêt."
            />
          </div>
          <div className="mt-4 grid gap-4 lg:grid-cols-2">
            <LineCard
              kicker="Snapshots"
              title="Temps de jeu cumulé"
              labels={playtimeSeries.dates.map(shortDate)}
              series={[{ name: "Secondes", values: playtimeSeries.values, area: true }]}
              empty={snapshotsEmpty}
              emptyLabel="Série vide — les snapshots quotidiens rempliront cette courbe."
            />
            <RadarCard
              kicker="Quatre mondes"
              title="Empreinte territoriale"
              indicators={[
                { name: "Claims", max: radarMax },
                { name: "Renforcés", max: radarMax },
                { name: "Spawners", max: radarMax },
                { name: "Homes", max: radarMax },
              ]}
              values={[
                visibleWorlds.reduce((sum, entry) => sum + entry.claims, 0),
                visibleWorlds.reduce((sum, entry) => sum + entry.reinforced, 0),
                visibleWorlds.reduce((sum, entry) => sum + entry.spawners, 0),
                visibleWorlds.reduce((sum, entry) => sum + entry.homes, 0),
              ]}
              series="Monde"
              empty={visibleWorlds.every(
                (entry) => entry.claims + entry.reinforced + entry.spawners + entry.homes === 0,
              )}
            />
          </div>
          <div className="mt-4">
            <StackedCard
              kicker="Mondes"
              title="Claims, spawners et homes"
              labels={visibleWorlds.map((entry) => entry.label)}
              series={[
                { name: "Claims", values: visibleWorlds.map((entry) => entry.claims) },
                { name: "Spawners", values: visibleWorlds.map((entry) => entry.spawners) },
                { name: "Homes", values: visibleWorlds.map((entry) => entry.homes) },
              ]}
              empty={visibleWorlds.every((entry) => entry.claims + entry.spawners + entry.homes === 0)}
            />
          </div>
        </Section>

        <Section kicker="03 — Économie" title="Cantox, HDV, /sell">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatsKpi
              label="Banques de royaume"
              value={
                selectedKingdom
                  ? selectedKingdom.balance
                  : data.economy.available
                    ? data.economy.kingdomBanks
                    : null
              }
            />
            <StatsKpi label="Annonces HDV actives" value={data.economy.available ? data.economy.hdvActive : null} />
            <StatsKpi label="Ventes HDV" value={data.economy.available ? data.economy.hdvSold : null} />
            <StatsKpi
              label="Valeur HDV affichée"
              value={data.economy.available ? data.economy.hdvListedValue : null}
            />
            <StatsKpi
              label="Quantités /sell"
              value={data.economy.available ? data.economy.shopSoldQty : null}
              note="Unités vendues au shop"
            />
            <StatsKpi
              label="Achats shop"
              value={data.economy.available ? data.economy.shopBoughtQty : null}
            />
            <StatsKpi
              label="Taxe HDV 5 %"
              value={null}
              emptyNote="Cumul de taxe pas encore consigné"
            />
            <StatsKpi
              label="Boutique Couronnes"
              value={null}
              emptyNote="Checkout bientôt — jamais de Cantox"
            />
          </div>
          <div className="mt-4 grid gap-4 lg:grid-cols-2">
            <LineCard
              kicker="Snapshots"
              title="Cantox en circulation"
              labels={cantoxSeries.dates.map(shortDate)}
              series={[{ name: "Cantox", values: cantoxSeries.values, area: true }]}
              empty={!data.snapshots.available || data.snapshots.cantox.empty}
              emptyLabel="Série vide — aucun snapshot Cantox pour cette période."
            />
            <DonutCard
              kicker="Répartition"
              title="Cantox joueurs / banques"
              slices={[
                { name: "Joueurs", value: data.economy.cantoxCirculation },
                { name: "Banques", value: data.economy.kingdomBanks },
              ]}
              series="Cantox"
              empty={data.economy.cantoxCirculation + data.economy.kingdomBanks <= 0}
            />
            <BarCard
              kicker="Shop"
              title="Volumes /sell et achats"
              labels={["Vendus", "Achetés"]}
              values={[data.economy.shopSoldQty, data.economy.shopBoughtQty]}
              series="Unités"
              empty={data.economy.shopSoldQty + data.economy.shopBoughtQty <= 0}
            />
            <SankeyCard
              kicker="Flux Cantox"
              title="Circulation → banques / HDV"
              nodes={[
                { name: "Circulation" },
                { name: "Banques" },
                { name: "HDV affiché" },
              ]}
              links={[
                { source: "Circulation", target: "Banques", value: data.economy.kingdomBanks },
                { source: "Circulation", target: "HDV affiché", value: data.economy.hdvListedValue },
              ]}
              empty={data.economy.kingdomBanks + data.economy.hdvListedValue <= 0}
              emptyLabel="Aucun flux Cantox consigné — le sankey attend banques et HDV."
            />
          </div>
        </Section>

        <Section kicker="04 — Royaumes" title="Claims, prestige, diplomatie">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatsKpi label="Royaumes" value={data.kingdoms.available ? data.kingdoms.count : null} />
            <StatsKpi
              label="Membres"
              value={selectedKingdom ? selectedKingdom.members : data.kingdoms.available ? data.kingdoms.members : null}
            />
            <StatsKpi
              label="Claims"
              value={selectedKingdom ? selectedKingdom.claims : data.kingdoms.available ? data.kingdoms.claims : null}
            />
            <StatsKpi
              label="Claims renforcés"
              value={data.kingdoms.available ? data.kingdoms.reinforcedClaims : null}
            />
            <StatsKpi label="Patrimoine" value={data.kingdoms.available ? data.kingdoms.heritage : null} />
            <StatsKpi label="Alliances" value={data.kingdoms.available ? data.kingdoms.alliances : null} />
            <StatsKpi label="Guerres" value={data.kingdoms.available ? data.kingdoms.wars : null} />
            <StatsKpi
              label="Prestige"
              value={
                selectedKingdom
                  ? selectedKingdom.prestige
                  : data.prestige.available
                    ? data.prestige.playerPoints
                    : null
              }
              note={selectedKingdom ? "Points de royaume" : "Points joueurs cumulés"}
            />
          </div>
          <div className="mt-4 grid gap-4 lg:grid-cols-2">
            <BarCard
              kicker="Territoire"
              title="Claims par royaume"
              labels={kingdomBars.length > 0 ? kingdomBars.map((entry) => entry.tag || entry.name) : ["—"]}
              values={kingdomBars.length > 0 ? kingdomBars.map((entry) => entry.claims) : [0]}
              series="Claims"
              empty={kingdomBars.every((entry) => entry.claims <= 0)}
            />
            <BarCard
              kicker="Effectifs"
              title="Membres par royaume"
              labels={kingdomBars.length > 0 ? kingdomBars.map((entry) => entry.tag || entry.name) : ["—"]}
              values={kingdomBars.length > 0 ? kingdomBars.map((entry) => entry.members) : [0]}
              series="Membres"
              empty={kingdomBars.every((entry) => entry.members <= 0)}
            />
            <DonutCard
              kicker="Diplomatie"
              title="Alliances et guerres"
              slices={[
                { name: "Alliances", value: data.kingdoms.alliances },
                { name: "Guerres", value: data.kingdoms.wars },
              ]}
              series="Liens"
              empty={data.kingdoms.alliances + data.kingdoms.wars <= 0}
            />
            <RadarCard
              kicker="Prestige"
              title="Paliers de royaume"
              indicators={[
                { name: "R0", max: Math.max(1, data.kingdoms.count) },
                { name: "R1", max: Math.max(1, data.kingdoms.count) },
                { name: "R2", max: Math.max(1, data.kingdoms.count) },
                { name: "R3", max: Math.max(1, data.kingdoms.count) },
                { name: "R4", max: Math.max(1, data.kingdoms.count) },
                { name: "R5", max: Math.max(1, data.kingdoms.count) },
              ]}
              values={data.prestige.kingdomByTier}
              series="Royaumes"
              empty={data.prestige.kingdomByTier.every((value) => value === 0)}
            />
          </div>
        </Section>

        <Section kicker="05 — Combat" title="Warzone, morts, respawns">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatsKpi label="Kills cumulés" value={data.players.available ? data.players.totalKills : null} />
            <StatsKpi
              label="Morts / respawns"
              value={data.players.available ? data.players.totalDeaths : null}
              note="Respawn libre S1"
            />
            <StatsKpi
              label="Primes actives"
              value={data.bounties.available ? data.bounties.count : null}
              note={
                data.bounties.promised > 0
                  ? `${NUMBER_FORMATTER.format(data.bounties.promised)} Cantox promis`
                  : undefined
              }
            />
            <StatsKpi
              label="Réactions chat"
              value={data.players.available ? data.players.totalChatReactions : null}
            />
          </div>
          <div className="mt-4 grid gap-4 lg:grid-cols-2">
            <LineCard
              kicker="Snapshots"
              title="Kills et morts"
              labels={killsSeries.dates.map(shortDate)}
              series={[
                { name: "Kills", values: killsSeries.values },
                { name: "Morts", values: deathsSeries.values, area: true },
              ]}
              empty={!data.snapshots.available || (data.snapshots.kills.empty && data.snapshots.deaths.empty)}
              emptyLabel="Série vide — kills et morts s'écriront avec les snapshots."
            />
            <DonutCard
              kicker="Dernière mort"
              title="Monde de la dernière mort"
              slices={
                data.players.lastDeathByWorld.length > 0
                  ? data.players.lastDeathByWorld.map((entry) => ({
                      name: entry.name.replace(/_/g, " "),
                      value: entry.value,
                    }))
                  : [{ name: "Aucun relevé", value: 0 }]
              }
              series="Joueurs"
              empty={data.players.lastDeathByWorld.length === 0}
            />
          </div>
        </Section>

        <Section kicker="06 — Prestige" title="Paliers joueurs">
          <BarCard
            kicker="P0 à P6"
            title="Joueurs par palier de prestige"
            labels={["P0", "P1", "P2", "P3", "P4", "P5", "P6"]}
            values={data.prestige.playerByTier}
            series="Joueurs"
            empty={data.prestige.playerByTier.every((value) => value === 0)}
          />
        </Section>

        <Section kicker="07 — Communauté" title="Votes, Discord, chat">
          <div className="grid gap-4 lg:grid-cols-2">
            <DonutCard
              kicker="Votes"
              title="Votes par site"
              slices={
                data.votes.bySite.length > 0
                  ? data.votes.bySite
                  : [{ name: "Aucun vote", value: 0 }]
              }
              series="Votes"
              empty={data.votes.total <= 0}
            />
            <LineCard
              kicker="Snapshots"
              title="Votes cumulés"
              labels={votesSeries.dates.map(shortDate)}
              series={[{ name: "Votes", values: votesSeries.values, area: true }]}
              empty={!data.snapshots.available || data.snapshots.votes.empty}
            />
            <DonutCard
              kicker="Chat"
              title="Messages par source"
              slices={
                data.chat.bySource.length > 0
                  ? data.chat.bySource.map((entry) => ({
                      name: entry.name,
                      value: entry.value,
                    }))
                  : [{ name: "Aucun message", value: 0 }]
              }
              series="Messages"
              empty={data.chat.total <= 0}
            />
            <SankeyCard
              kicker="Parcours"
              title="Joueurs, Discord, royaumes"
              nodes={[
                { name: "Joueurs uniques" },
                { name: "En ligne" },
                { name: "Discord lié" },
                { name: "En royaume" },
              ]}
              links={[
                { source: "Joueurs uniques", target: "En ligne", value: data.live.online ?? 0 },
                { source: "Joueurs uniques", target: "Discord lié", value: data.discord.links },
                { source: "Joueurs uniques", target: "En royaume", value: data.kingdoms.members },
              ]}
              empty={sankeyPlayerEmpty}
              emptyLabel="Aucun joueur consigné — le sankey attend le registre."
            />
            <HeatmapCard
              kicker="28 derniers jours"
              title="Activité du chat par heure"
              matrix={data.chat.heatmap}
              empty={chatEmpty}
            />
          </div>
        </Section>

        <Section kicker="08 — Spawners" title="Paliers et espèces">
          <div className="mb-4 grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatsKpi label="Spawners posés" value={data.spawners.available ? data.spawners.total : null} />
            <StatsKpi
              label="Temps de jeu cumulé"
              value={data.players.available ? Math.round(data.players.totalPlaytime / 3600) : null}
              suffix="h"
              note={data.players.available ? formatPlaytime(data.players.totalPlaytime) : undefined}
            />
          </div>
          <div className="grid gap-4 lg:grid-cols-2">
            <BarCard
              kicker="Paliers"
              title="Spawners par palier"
              labels={
                data.spawners.byTier.length > 0
                  ? data.spawners.byTier.map((entry) => entry.name)
                  : ["Palier 1", "Palier 2", "Palier 3"]
              }
              values={
                data.spawners.byTier.length > 0 ? data.spawners.byTier.map((entry) => entry.value) : [0, 0, 0]
              }
              series="Spawners"
              empty={data.spawners.total <= 0}
            />
            <DonutCard
              kicker="Espèces"
              title="Spawners par mob"
              slices={
                data.spawners.byMob.length > 0
                  ? data.spawners.byMob
                  : [{ name: "Aucun spawner", value: 0 }]
              }
              series="Spawners"
              empty={data.spawners.total <= 0}
            />
          </div>
        </Section>

        <Section kicker="09 — Classements" title="Tops joueurs et tableaux de royaume">
          <div className="grid gap-4 lg:grid-cols-2">
            <RankingCard title="Temps de jeu" rows={data.tops.playtime} series="Secondes" />
            <RankingCard title="Cantox" rows={data.tops.cantox} series="Cantox" />
            <RankingCard title="Kills" rows={data.tops.kills} series="Kills" />
            <RankingCard title="Morts" rows={data.tops.deaths} series="Morts" />
            <RankingCard title="Votes" rows={data.tops.votes} series="Votes" />
            <BarCard
              kicker="Saison 1"
              title="Tableaux de royaume"
              labels={["PvP", "Build", "Économie", "Events"]}
              values={[
                data.kingdomBoards.pvp ?? 0,
                data.kingdomBoards.build ?? 0,
                data.kingdomBoards.economie ?? 0,
                data.kingdomBoards.events ?? 0,
              ]}
              series="Score"
              empty
            />
          </div>
          <p className="mt-4 text-sm text-steel">
            Les quatre tableaux de royaume restent à zéro tant que `/top` S1 n&apos;écrit pas
            les scores. Aucun classement n&apos;est inventé ici.
          </p>
        </Section>

        <Section kicker="10 — Records" title="Les limites du registre">
          <div className="grid gap-4 sm:grid-cols-3">
            <div className="card-soft flex flex-col gap-2 border border-gold bg-iron p-6">
              <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-gold">
                Meilleure série de kills
              </span>
              {data.records.killStreak ? (
                <>
                  <span className="font-tech text-3xl text-bone">
                    {NUMBER_FORMATTER.format(data.records.killStreak.value)}
                  </span>
                  <span className="text-sm text-steel">
                    par{" "}
                    <PlayerLink uuid={data.records.killStreak.uuid} className="text-bone hover:text-ember-glow">
                      {data.records.killStreak.username}
                    </PlayerLink>
                  </span>
                </>
              ) : (
                <span className="font-tech text-2xl text-steel">—</span>
              )}
            </div>
            <div className="card-soft flex flex-col gap-2 border border-iron-line bg-iron p-6">
              <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">
                Plus grand nombre de morts
              </span>
              {data.records.deaths ? (
                <>
                  <span className="font-tech text-3xl text-bone">
                    {NUMBER_FORMATTER.format(data.records.deaths.value)}
                  </span>
                  <span className="text-sm text-steel">
                    par{" "}
                    <PlayerLink uuid={data.records.deaths.uuid} className="text-bone hover:text-ember-glow">
                      {data.records.deaths.username}
                    </PlayerLink>
                  </span>
                </>
              ) : (
                <span className="font-tech text-2xl text-steel">—</span>
              )}
            </div>
            <div className="card-soft flex flex-col gap-2 border border-iron-line bg-iron p-6">
              <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">Morts totales</span>
              {data.players.available ? (
                <>
                  <span className="font-tech text-3xl text-bone">
                    {NUMBER_FORMATTER.format(data.players.totalDeaths)}
                  </span>
                  <span className="text-sm text-steel">respawn libre, tous joueurs confondus</span>
                </>
              ) : (
                <span className="font-tech text-2xl text-steel">—</span>
              )}
            </div>
          </div>
        </Section>
      </div>

      <div className="mt-4 flex flex-wrap items-center gap-4">
        <SlideTextButton
          href="/classements"
          text="Voir les classements"
          hoverText="Tableaux S1"
          className="rounded-none border border-ember bg-ember font-tech text-[11px] uppercase tracking-[0.18em] text-bone hover:bg-ember-glow"
        />
        <SlideTextButton
          href="/vote"
          text="Voter pour Cantale"
          hoverText="Soutenir le serveur"
          variant="ghost"
          className="rounded-none border border-iron-line font-tech text-[11px] uppercase tracking-[0.18em] text-bone"
        />
        <Button4 href="/royaumes" label="Voir les royaumes" />
      </div>
    </div>
  );
}
