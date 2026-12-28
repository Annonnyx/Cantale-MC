"use client";

import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from "react";
import { gsap } from "gsap";
import { DaChart } from "./da-chart";
import {
  KingdomPass,
  MagnetWrap,
  ShimmerButton,
  SlideConfirm,
  SlidingTabs,
  SplitTitle,
  SpotlightPanel,
  StatusButton,
} from "./da-patterns";
import { DA_EXAMPLES, FIBONACCI_SCALE, WORLD_TONES, type DaExample } from "./da-tokens";
import { ToolsBench } from "./tools-bench";

function prefersReducedMotion(): boolean {
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

function Board({
  da,
  children,
}: {
  da: DaExample;
  children: ReactNode;
}) {
  const p = da.palette;
  const vellumChrome = da.id === "banniere";
  const chrome = vellumChrome ? p.surfaceRaised : p.fg;
  const chromeMuted = vellumChrome ? p.line : p.muted;
  const style = {
    background: p.bg,
    color: chrome,
    borderColor: p.line,
    ["--da-bg" as string]: p.bg,
    ["--da-surface" as string]: p.surface,
    ["--da-raised" as string]: p.surfaceRaised,
    ["--da-line" as string]: p.line,
    ["--da-accent" as string]: p.accent,
    ["--da-accent-soft" as string]: p.accentSoft,
    ["--da-metal" as string]: p.metal,
    ["--da-muted" as string]: p.muted,
    ["--da-fg" as string]: p.fg,
    ["--da-ink" as string]: p.ink,
    ["--da-chrome" as string]: chrome,
    ["--da-chrome-muted" as string]: chromeMuted,
    ["--da-radius" as string]: da.radius,
    ["--da-shadow" as string]: da.shadow,
  } as CSSProperties;

  return (
    <article
      id={`da-${da.id}`}
      className="da-board overflow-hidden border"
      style={style}
    >
      {children}
    </article>
  );
}

function Swatch({ name, hex }: { name: string; hex: string }) {
  return (
    <div className="flex min-w-0 flex-col" style={{ gap: 5 }}>
      <span
        className="block h-[34px] w-full border"
        style={{ background: hex, borderColor: "var(--da-line)" }}
      />
      <span className="font-display text-sm" style={{ color: "var(--da-chrome)" }}>
        {name}
      </span>
      <span className="font-tech text-[10px] uppercase tracking-[0.18em]" style={{ color: "var(--da-chrome-muted)" }}>
        {hex}
      </span>
    </div>
  );
}

function DaButton({
  children,
  variant,
}: {
  children: ReactNode;
  variant: "primary" | "secondary" | "solid";
}) {
  const ref = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const node = ref.current;
    if (!node || prefersReducedMotion()) return;

    const enter = () => gsap.to(node, { y: -2, duration: 0.18, ease: "power2.out" });
    const leave = () => gsap.to(node, { y: 0, duration: 0.2, ease: "power2.out" });
    const down = () => gsap.to(node, { y: 1, duration: 0.08, ease: "power1.out" });
    const up = () => gsap.to(node, { y: -2, duration: 0.12, ease: "power2.out" });

    node.addEventListener("pointerenter", enter);
    node.addEventListener("pointerleave", leave);
    node.addEventListener("pointerdown", down);
    node.addEventListener("pointerup", up);
    return () => {
      node.removeEventListener("pointerenter", enter);
      node.removeEventListener("pointerleave", leave);
      node.removeEventListener("pointerdown", down);
      node.removeEventListener("pointerup", up);
    };
  }, []);

  const styles: CSSProperties =
    variant === "solid"
      ? {
          background: "var(--da-accent)",
          color: "#f3ead8",
          borderColor: "var(--da-accent)",
        }
      : variant === "primary"
        ? {
            background: "transparent",
            color: "var(--da-accent-soft)",
            borderColor: "var(--da-accent)",
          }
        : {
            background: "transparent",
            color: "var(--da-chrome-muted)",
            borderColor: "var(--da-line)",
          };

  return (
    <button
      ref={ref}
      type="button"
      className="border font-tech text-[11px] uppercase tracking-[0.22em]"
      style={{
        ...styles,
        borderRadius: "var(--da-radius)",
        boxShadow: "var(--da-shadow)",
        padding: "8px 13px",
      }}
    >
      {children}
    </button>
  );
}

function Specimen({ da }: { da: DaExample }) {
  if (da.family !== "legacy") {
    return <EvolvedSpecimen da={da} />;
  }
  return <LegacySpecimen da={da} />;
}

function LegacySpecimen({ da }: { da: DaExample }) {
  const banner = da.id === "banniere";
  const panelFg = banner ? da.palette.ink : da.palette.fg;
  const panelMuted = da.palette.muted;

  return (
    <Board da={da}>
      <header
        className="flex flex-col border-b"
        style={{ gap: 13, padding: "34px 21px", borderColor: "var(--da-line)" }}
      >
        <span
          className="font-tech text-[10px] uppercase tracking-[0.28em]"
          style={{ color: "var(--da-accent-soft)" }}
        >
          {da.kicker}
        </span>
        <h2 className="font-display text-3xl font-semibold leading-[1.05] sm:text-4xl">{da.name}</h2>
        <p className="max-w-2xl text-sm leading-relaxed" style={{ color: "var(--da-chrome-muted)" }}>
          {da.intent}
        </p>
      </header>

      <div className="flex flex-col" style={{ gap: 34, padding: "34px 21px" }}>
        <section className="flex flex-col" style={{ gap: 13 }}>
          <h3 className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: "var(--da-chrome-muted)" }}>
            Palette
          </h3>
          <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8" style={{ gap: 13 }}>
            <Swatch name="Fond" hex={da.palette.bg} />
            <Swatch name="Surface" hex={da.palette.surface} />
            <Swatch name="Ligne" hex={da.palette.line} />
            <Swatch name="Accent" hex={da.palette.accent} />
            <Swatch name="Accent clair" hex={da.palette.accentSoft} />
            <Swatch name="Métal" hex={da.palette.metal} />
            <Swatch name="Texte" hex={da.palette.fg} />
            <Swatch name="Secondaire" hex={da.palette.muted} />
          </div>
        </section>

        <section className="flex flex-col" style={{ gap: 13 }}>
          <h3 className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: "var(--da-chrome-muted)" }}>
            Navigation
          </h3>
          <nav
            className="flex flex-wrap items-center border"
            style={{
              gap: 21,
              padding: "13px 21px",
              borderColor: "var(--da-line)",
              background: banner ? da.palette.surface : da.palette.surface,
              color: panelFg,
              borderRadius: "var(--da-radius)",
            }}
            aria-label={`Navigation exemple ${da.name}`}
          >
            <span className="font-hero text-lg tracking-[0.16em]">CANTALE</span>
            {["Royaumes", "Classements", "Wiki"].map((item) => (
              <span
                key={item}
                className="font-tech text-[10px] uppercase tracking-[0.22em]"
                style={{ color: panelMuted }}
              >
                {item}
              </span>
            ))}
            <span
              className="ml-auto border font-tech text-[10px] uppercase tracking-[0.22em]"
              style={{
                padding: "5px 13px",
                borderColor: "var(--da-accent)",
                color: "var(--da-accent-soft)",
              }}
            >
              Rejoindre
            </span>
          </nav>
        </section>

        <section className="flex flex-col" style={{ gap: 13 }}>
          <h3 className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: "var(--da-chrome-muted)" }}>
            Boutons, chips, tampons
          </h3>
          <div className="flex flex-wrap items-center" style={{ gap: 13 }}>
            <DaButton variant="primary">Rejoindre</DaButton>
            <DaButton variant="secondary">Secondaire</DaButton>
            <DaButton variant="solid">Plein</DaButton>
          </div>
          <div className="flex flex-wrap items-center" style={{ gap: 8 }}>
            {["Build", "PvP", "Farm", "Warzone"].map((chip) => (
              <span
                key={chip}
                className="border font-tech text-[10px] uppercase tracking-[0.2em]"
                style={{
                  padding: "5px 13px",
                  borderColor: "var(--da-line)",
                  color: banner ? da.palette.ink : "var(--da-fg)",
                  background: banner ? da.palette.surface : "transparent",
                  borderRadius: "var(--da-radius)",
                }}
              >
                {chip}
              </span>
            ))}
            <span
              className="inline-block border-2 font-tech text-[10px] font-bold uppercase tracking-[0.24em]"
              style={{
                padding: "5px 8px",
                borderColor: "var(--da-accent)",
                color: "var(--da-accent-soft)",
                transform: "rotate(-2deg)",
              }}
            >
              Recrute
            </span>
            <span
              className="inline-block border-2 font-tech text-[10px] font-bold uppercase tracking-[0.24em]"
              style={{
                padding: "5px 8px",
                borderColor: "var(--da-metal)",
                color: "var(--da-metal)",
                transform: "rotate(1.5deg)",
              }}
            >
              Prestige
            </span>
          </div>
        </section>

        <section className="grid lg:grid-cols-2" style={{ gap: 21 }}>
          <div
            className="flex flex-col border"
            style={{
              gap: 13,
              padding: 21,
              borderColor: "var(--da-line)",
              background: da.palette.surface,
              color: panelFg,
              borderRadius: "var(--da-radius)",
              boxShadow: "var(--da-shadow)",
            }}
          >
            <span className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: panelMuted }}>
              Carte royaume
            </span>
            <span className="font-display text-2xl font-semibold">Les Hauts-Fourneaux</span>
            <p className="text-sm leading-relaxed" style={{ color: panelMuted }}>
              Claims en monde Build, diplomatie encore vide tant que le plugin S1 ne publie rien.
            </p>
            <dl className="grid grid-cols-3" style={{ gap: 13 }}>
              {[
                ["Membres", "13"],
                ["Claims", "21"],
                ["Prestige", "—"],
              ].map(([label, value]) => (
                <div key={label} className="flex flex-col" style={{ gap: 5 }}>
                  <dt className="font-tech text-[10px] uppercase tracking-[0.2em]" style={{ color: panelMuted }}>
                    {label}
                  </dt>
                  <dd className="font-display text-lg font-semibold">{value}</dd>
                </div>
              ))}
            </dl>
          </div>

          <form
            className="flex flex-col border"
            style={{
              gap: 13,
              padding: 21,
              borderColor: "var(--da-line)",
              background: da.palette.surface,
              color: panelFg,
              borderRadius: "var(--da-radius)",
            }}
            onSubmit={(event) => event.preventDefault()}
          >
            <label className="flex flex-col" style={{ gap: 8 }}>
              <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: panelMuted }}>
                Nom de royaume
              </span>
              <input
                type="text"
                placeholder="Ex. Hauts-Fourneaux"
                className="border bg-transparent text-sm outline-none"
                style={{
                  padding: "8px 13px",
                  borderColor: "var(--da-line)",
                  color: panelFg,
                  borderRadius: "var(--da-radius)",
                }}
              />
            </label>
            <label className="flex flex-col" style={{ gap: 8 }}>
              <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: panelMuted }}>
                Message
              </span>
              <textarea
                rows={3}
                placeholder="Quelques lignes suffisent."
                className="resize-y border bg-transparent text-sm outline-none"
                style={{
                  padding: "8px 13px",
                  borderColor: "var(--da-line)",
                  color: panelFg,
                  borderRadius: "var(--da-radius)",
                }}
              />
            </label>
          </form>
        </section>

        <section className="grid lg:grid-cols-2" style={{ gap: 21 }}>
          <div
            className="overflow-x-auto border"
            style={{
              borderColor: "var(--da-line)",
              background: da.palette.surface,
              color: panelFg,
              borderRadius: "var(--da-radius)",
            }}
          >
            <table className="w-full text-left text-sm">
              <caption
                className="px-[13px] py-[8px] text-left font-tech text-[10px] uppercase tracking-[0.22em]"
                style={{ color: panelMuted }}
              >
                Tableau d’exemple — structure seulement
              </caption>
              <thead>
                <tr style={{ borderBottom: `1px solid ${da.palette.line}` }}>
                  {["Rang", "Royaume", "Score"].map((head) => (
                    <th
                      key={head}
                      className="font-tech text-[10px] uppercase tracking-[0.18em]"
                      style={{ padding: "8px 13px", color: panelMuted }}
                    >
                      {head}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {[
                  ["01", "Aube", "—"],
                  ["02", "Silex", "—"],
                  ["03", "Rive", "—"],
                ].map((row) => (
                  <tr key={row[0]} style={{ borderTop: `1px solid ${da.palette.line}` }}>
                    {row.map((cell) => (
                      <td key={cell} style={{ padding: "8px 13px" }}>
                        {cell}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div
            className="flex flex-col border"
            style={{
              gap: 8,
              padding: 13,
              borderColor: "var(--da-line)",
              background: da.palette.surface,
              borderRadius: "var(--da-radius)",
            }}
          >
            <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: panelMuted }}>
              Cadre ECharts — échantillon Fibonacci, pas un classement live
            </span>
            <DaChart palette={da.palette} label={`Graphique d'exemple ${da.name}`} />
          </div>
        </section>
      </div>
    </Board>
  );
}

function EvolvedSpecimen({ da }: { da: DaExample }) {
  const p = da.palette;
  /* Vélin clair : réservé à La Bannière. L’Oriflamme live reste sombre. */
  const vellum = da.id === "banniere";
  const gazette = da.family === "gazette";
  const mondes = da.family === "mondes";
  const panelFg = vellum ? p.ink : p.fg;
  const panelMuted = p.muted;
  const pad = gazette ? 55 : 34;

  return (
    <Board da={da}>
      {da.family === "oriflamme" ? (
        <div aria-hidden className="h-[8px] w-full" style={{ background: p.accent }} />
      ) : null}
      {da.family === "mondes" ? (
        <div
          aria-hidden
          className="h-[144px] w-full"
          style={{
            backgroundImage: `linear-gradient(${p.line} 1px, transparent 1px), linear-gradient(90deg, ${p.line} 1px, transparent 1px)`,
            backgroundSize: "21px 21px",
            backgroundColor: p.bgDeep,
          }}
        />
      ) : null}

      <header
        className="flex flex-col border-b"
        style={{
          gap: gazette ? 21 : 13,
          padding: `${pad}px 21px`,
          borderColor: p.line,
        }}
      >
        <span
          className="font-tech text-[10px] uppercase tracking-[0.28em]"
          style={{ color: p.accentSoft }}
        >
          {da.kicker}
        </span>
        <h2 className="font-display text-3xl font-semibold leading-[1.05] sm:text-5xl">
          <SplitTitle text={da.name} />
        </h2>
        <p className="max-w-2xl text-sm leading-relaxed" style={{ color: "var(--da-chrome-muted)" }}>
          {da.intent}
        </p>
      </header>

      <div className="flex flex-col" style={{ gap: gazette ? 55 : 34, padding: `${pad}px 21px` }}>
        <section className="flex flex-col" style={{ gap: 13 }}>
          <h3 className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: "var(--da-chrome-muted)" }}>
            Palette
          </h3>
          <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8" style={{ gap: 13 }}>
            <Swatch name="Fond" hex={p.bg} />
            <Swatch name="Surface" hex={p.surface} />
            <Swatch name="Ligne" hex={p.line} />
            <Swatch name="Accent" hex={p.accent} />
            <Swatch name="Accent clair" hex={p.accentSoft} />
            <Swatch name="Métal" hex={p.metal} />
            <Swatch name="Texte" hex={p.fg} />
            <Swatch name="Secondaire" hex={p.muted} />
          </div>
          {mondes ? (
            <div className="grid grid-cols-2 sm:grid-cols-4" style={{ gap: 13 }}>
              <Swatch name="Hub" hex={WORLD_TONES.hub} />
              <Swatch name="Citadelles" hex={WORLD_TONES.factions} />
              <Swatch name="Ressources" hex={WORLD_TONES.resources} />
              <Swatch name="Warzone" hex={WORLD_TONES.warzone} />
            </div>
          ) : null}
        </section>

        <section className="flex flex-col" style={{ gap: 13 }}>
          <h3 className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: "var(--da-chrome-muted)" }}>
            Navigation
          </h3>
          {gazette ? (
            <nav
              className="flex flex-col border-y"
              style={{ gap: 13, padding: "21px 0", borderColor: p.line }}
              aria-label={`Navigation exemple ${da.name}`}
            >
              <span className="text-center font-hero text-3xl tracking-[0.18em]">CANTALE</span>
              <div className="flex flex-wrap justify-center" style={{ gap: 21 }}>
                {["Royaumes", "Classements", "Wiki", "Rejoindre"].map((item) => (
                  <span
                    key={item}
                    className="font-tech text-[10px] uppercase tracking-[0.22em]"
                    style={{ color: panelMuted }}
                  >
                    {item}
                  </span>
                ))}
              </div>
            </nav>
          ) : (
            <nav
              className="flex flex-wrap items-center border"
              style={{
                gap: 21,
                padding: "13px 21px",
                borderColor: vellum ? p.metal : p.line,
                background: vellum ? p.surface : p.surface,
                color: panelFg,
                borderRadius: da.radius,
              }}
              aria-label={`Navigation exemple ${da.name}`}
            >
              <span className="font-hero text-lg tracking-[0.16em]">CANTALE</span>
              {["Royaumes", "Classements", "Wiki"].map((item) => (
                <span
                  key={item}
                  className="font-tech text-[10px] uppercase tracking-[0.22em]"
                  style={{ color: panelMuted }}
                >
                  {item}
                </span>
              ))}
              <span
                className="ml-auto border font-tech text-[10px] uppercase tracking-[0.22em]"
                style={{
                  padding: "5px 13px",
                  borderColor: p.accent,
                  color: vellum ? p.surfaceRaised : p.accentSoft,
                  background: vellum ? p.accent : "transparent",
                }}
              >
                Rejoindre
              </span>
            </nav>
          )}
          <SlidingTabs
            tabs={["Build", "PvP", "Farm", "Warzone"]}
            accent={p.accent}
            line={p.line}
            fg={vellum ? p.surfaceRaised : p.fg}
            muted={panelMuted}
          />
        </section>

        <section className="flex flex-col" style={{ gap: 13 }}>
          <h3 className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: "var(--da-chrome-muted)" }}>
            Boutons, chips, motion
          </h3>
          <div className="flex flex-wrap items-center" style={{ gap: 13 }}>
            <MagnetWrap>
              <DaButton variant="primary">Rejoindre</DaButton>
            </MagnetWrap>
            <DaButton variant="secondary">Secondaire</DaButton>
            <ShimmerButton accent={p.accent} ink={vellum ? p.surfaceRaised : p.bg}>
              Plein
            </ShimmerButton>
            <StatusButton
              idle="Copier l’IP"
              pending="Copie"
              success="Copié"
              accent={p.accent}
              ink={vellum ? p.surfaceRaised : p.bg}
            />
          </div>
          <div className="flex flex-wrap items-center" style={{ gap: 8 }}>
            {["Build", "PvP", "Farm", "Warzone"].map((chip) => (
              <span
                key={chip}
                className="border font-tech text-[10px] uppercase tracking-[0.2em]"
                style={{
                  padding: "5px 13px",
                  borderColor: p.line,
                  color: panelFg,
                  background: vellum ? p.surface : "transparent",
                }}
              >
                {chip}
              </span>
            ))}
            {vellum ? (
              <span
                className="inline-flex h-[34px] w-[34px] items-center justify-center rounded-full font-tech text-[9px] uppercase"
                style={{ background: p.accent, color: p.surfaceRaised }}
                title="Sceau"
              >
                S1
              </span>
            ) : null}
          </div>
          {mondes ? (
            <SlideConfirm
              label="Glisser pour confirmer"
              done="Confirmé"
              accent={p.accent}
              line={p.line}
              fg={p.fg}
            />
          ) : null}
        </section>

        <section className="grid lg:grid-cols-2" style={{ gap: gazette ? 34 : 21 }}>
          {vellum ? (
            <KingdomPass
              surface={p.surface}
              line={p.line}
              fg={p.ink}
              muted={p.muted}
              accent={p.accent}
            />
          ) : (
            <SpotlightPanel
              surface={p.surface}
              line={p.line}
              glow={mondes ? "rgba(201,162,39,0.28)" : "rgba(208,138,78,0.22)"}
              style={{
                padding: gazette ? 34 : 21,
                color: panelFg,
                borderLeft: mondes ? `5px solid ${WORLD_TONES.factions}` : undefined,
              }}
            >
              <div className="flex flex-col" style={{ gap: 13 }}>
                <span className="font-tech text-[10px] uppercase tracking-[0.24em]" style={{ color: panelMuted }}>
                  {gazette ? "Une — royaume" : "Claim — citadelles"}
                </span>
                <span className="font-display text-2xl font-semibold">Les Hauts-Fourneaux</span>
                <p className="text-sm leading-relaxed" style={{ color: panelMuted }}>
                  Claims en monde Build, diplomatie encore vide tant que le plugin S1 ne publie rien.
                </p>
                <dl className="grid grid-cols-3" style={{ gap: 13 }}>
                  {[
                    ["Membres", "13"],
                    ["Claims", "21"],
                    ["Prestige", "—"],
                  ].map(([label, value]) => (
                    <div key={label} className="flex flex-col" style={{ gap: 5 }}>
                      <dt className="font-tech text-[10px] uppercase tracking-[0.2em]" style={{ color: panelMuted }}>
                        {label}
                      </dt>
                      <dd className="font-display text-lg font-semibold">{value}</dd>
                    </div>
                  ))}
                </dl>
              </div>
            </SpotlightPanel>
          )}

          <form
            className="flex flex-col border"
            style={{
              gap: 13,
              padding: gazette ? 0 : 21,
              borderColor: gazette ? "transparent" : p.line,
              background: gazette ? "transparent" : p.surface,
              color: panelFg,
            }}
            onSubmit={(event) => event.preventDefault()}
          >
            <label className="flex flex-col" style={{ gap: 8 }}>
              <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: panelMuted }}>
                Nom de royaume
              </span>
              <input
                type="text"
                placeholder="Ex. Hauts-Fourneaux"
                className="border bg-transparent text-sm outline-none"
                style={{
                  padding: "8px 13px",
                  borderColor: p.line,
                  color: panelFg,
                  borderBottomWidth: gazette ? 1 : undefined,
                  borderLeftWidth: gazette ? 0 : undefined,
                  borderRightWidth: gazette ? 0 : undefined,
                  borderTopWidth: gazette ? 0 : undefined,
                }}
              />
            </label>
            <label className="flex flex-col" style={{ gap: 8 }}>
              <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: panelMuted }}>
                Message
              </span>
              <textarea
                rows={3}
                placeholder="Quelques lignes suffisent."
                className="resize-y border bg-transparent text-sm outline-none"
                style={{
                  padding: "8px 13px",
                  borderColor: p.line,
                  color: panelFg,
                }}
              />
            </label>
          </form>
        </section>

        <section className="grid lg:grid-cols-2" style={{ gap: 21 }}>
          <div
            className="overflow-x-auto border"
            style={{
              borderColor: p.line,
              background: gazette ? "transparent" : p.surface,
              color: panelFg,
            }}
          >
            <table className="w-full text-left text-sm">
              <caption
                className="px-[13px] py-[8px] text-left font-tech text-[10px] uppercase tracking-[0.22em]"
                style={{ color: panelMuted }}
              >
                Tableau d’exemple — structure seulement
              </caption>
              <thead>
                <tr style={{ borderBottom: `1px solid ${p.line}` }}>
                  {["Rang", "Royaume", "Score"].map((head) => (
                    <th
                      key={head}
                      className="font-tech text-[10px] uppercase tracking-[0.18em]"
                      style={{ padding: "8px 13px", color: panelMuted }}
                    >
                      {head}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {[
                  ["01", "Aube", "—"],
                  ["02", "Silex", "—"],
                  ["03", "Rive", "—"],
                ].map((row) => (
                  <tr key={row[0]} style={{ borderTop: `1px solid ${p.line}` }}>
                    {row.map((cell) => (
                      <td key={cell} style={{ padding: "8px 13px" }}>
                        {cell}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div
            className="flex flex-col border"
            style={{
              gap: 8,
              padding: 13,
              borderColor: p.line,
              background: gazette ? "transparent" : p.surface,
            }}
          >
            <span className="font-tech text-[10px] uppercase tracking-[0.22em]" style={{ color: panelMuted }}>
              {mondes
                ? "Cadre ECharts radar — échantillon Fibonacci, pas un classement live"
                : "Cadre ECharts — barres avec fond, échantillon Fibonacci"}
            </span>
            <DaChart
              palette={p}
              kind={mondes ? "radar" : "bar"}
              label={`Graphique d'exemple ${da.name}`}
            />
          </div>
        </section>
      </div>
    </Board>
  );
}

export function DaLab() {
  const [active, setActive] = useState<DaExample["id"]>("oriflamme");
  const rootRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const root = rootRef.current;
    if (!root || prefersReducedMotion()) return;
    const ctx = gsap.context(() => {
      gsap.fromTo(
        ".da-board",
        { y: 21, opacity: 0 },
        { y: 0, opacity: 1, duration: 0.55, stagger: 0.08, ease: "power2.out" },
      );
    }, root);
    return () => ctx.revert();
  }, []);

  const current = DA_EXAMPLES.find((item) => item.id === active) ?? DA_EXAMPLES[0];

  return (
    <div ref={rootRef} className="flex flex-col" style={{ gap: 55 }}>
      <section className="flex flex-col" style={{ gap: 21 }}>
        <h2 className="font-display text-2xl font-semibold text-bone">Échelle Fibonacci</h2>
        <p className="max-w-2xl text-sm leading-relaxed text-steel">
          Espacements, paddings et hauteurs d’échantillon suivent cette suite. Les fontes restent
          Zina, Clash Display, Cabinet Grotesk et Nippo.
        </p>
        <ol className="flex flex-wrap items-end" style={{ gap: 13 }}>
          {FIBONACCI_SCALE.map((step) => (
            <li key={step} className="flex flex-col items-center" style={{ gap: 8 }}>
              <span
                className="block bg-ember"
                style={{ width: 8, height: step }}
                aria-hidden
              />
              <span className="font-tech text-[10px] uppercase tracking-[0.18em] text-steel">
                {step}
              </span>
            </li>
          ))}
        </ol>
      </section>

      <div className="flex flex-wrap" style={{ gap: 8 }}>
        {DA_EXAMPLES.map((da) => (
          <button
            key={da.id}
            type="button"
            onClick={() => {
              setActive(da.id);
              document.getElementById(`da-${da.id}`)?.scrollIntoView({
                behavior: prefersReducedMotion() ? "auto" : "smooth",
                block: "start",
              });
            }}
            className={`border px-[13px] py-[8px] font-tech text-[10px] uppercase tracking-[0.22em] ${
              active === da.id
                ? "border-ember text-ember-glow"
                : "border-iron-line text-steel hover:border-steel hover:text-bone"
            }`}
          >
            {da.name}
          </button>
        ))}
      </div>

      <p className="text-sm text-steel">
        Direction active pour le saut d’ancre : <span className="text-bone">{current.name}</span>.
        Les sept planches restent visibles pour comparer. Les quatre premières ne sont pas retirées.
      </p>

      <ToolsBench />

      {DA_EXAMPLES.map((da) => (
        <Specimen key={da.id} da={da} />
      ))}
    </div>
  );
}
