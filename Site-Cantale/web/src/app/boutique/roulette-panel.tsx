"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ROULETTE_TABLE, formatChance } from "@/lib/roulette";

type RouletteState = {
  linked: boolean;
  loggedIn: boolean;
  used?: number;
  allowed?: number;
  lastPrize?: string | null;
  username?: string | null;
};

export function RoulettePanel() {
  const [state, setState] = useState<RouletteState | null>(null);
  const [spinning, setSpinning] = useState(false);
  const [prize, setPrize] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [angle, setAngle] = useState(0);

  useEffect(() => {
    fetch("/api/shop/roulette")
      .then((res) => res.json())
      .then((data: RouletteState) => setState(data))
      .catch(() => setError("Roulette indisponible pour le moment."));
  }, []);

  async function spin() {
    setSpinning(true);
    setError(null);
    try {
      const res = await fetch("/api/shop/roulette", { method: "POST" });
      const data = await res.json();
      if (!res.ok) {
        setError(data.error ?? "Lancer refusé.");
        return;
      }
      const index = Math.max(
        0,
        ROULETTE_TABLE.findIndex((entry) => entry.id === data.prize?.id),
      );
      const slice = 360 / ROULETTE_TABLE.length;
      setAngle((current) => current + 1440 + (360 - index * slice - slice / 2));
      setPrize(data.prize?.label ?? null);
      setState((current) => ({
        linked: true,
        loggedIn: true,
        used: data.used,
        allowed: data.allowed,
        lastPrize: data.prize?.label ?? current?.lastPrize ?? null,
        username: current?.username,
      }));
    } catch {
      setError("Lancer impossible.");
    } finally {
      window.setTimeout(() => setSpinning(false), 1800);
    }
  }

  const remaining = Math.max(0, (state?.allowed ?? 1) - (state?.used ?? 0));

  return (
    <section className="grid gap-8 border border-gold/40 bg-iron p-6 sm:p-8 lg:grid-cols-[minmax(0,18rem)_1fr]">
      <div className="flex flex-col items-center gap-4">
        <div
          className="relative h-56 w-56 rounded-full border border-gold/50"
          style={{
            background: `conic-gradient(${ROULETTE_TABLE.map((prizeEntry, index) => {
              const start = (index / ROULETTE_TABLE.length) * 100;
              const end = ((index + 1) / ROULETTE_TABLE.length) * 100;
              const colors = ["#1f1a15", "#3a2a1c", "#9e1b14", "#d4af37"];
              const color = colors[index % colors.length];
              return `${color} ${start}% ${end}%`;
            }).join(", ")})`,
            transform: `rotate(${angle}deg)`,
            transition: spinning ? "transform 1.8s cubic-bezier(0.12, 0.7, 0.16, 1)" : "none",
          }}
          aria-hidden
        />
        <p className="font-tech text-[10px] uppercase tracking-[0.22em] text-gold">
          {state?.linked
            ? `${remaining} lancer${remaining > 1 ? "s" : ""} restant${remaining > 1 ? "s" : ""}`
            : "Compte lié requis"}
        </p>
      </div>
      <div className="flex flex-col gap-4">
        <h2 className="font-display text-3xl font-semibold text-bone">Roulette de la semaine</h2>
        <p className="max-w-xl text-sm leading-relaxed text-steel">
          Chaque lundi, tu reçois un lancer gratuit. Ton abonnement peut t’en donner d’autres.
          Tout le monde a les mêmes chances de gagner des Couronnes, un cosmétique, un Cadeau du
          Roi ou un grade temporaire. La roulette ne distribue pas de Cantox.
        </p>
        {!state?.loggedIn ? (
          <Link
            href="/connexion"
            className="pressable inline-block w-fit border border-ember px-4 py-2 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow"
          >
            Connecte-toi pour jouer
          </Link>
        ) : !state.linked ? (
          <p className="text-sm text-steel">
            Lie ton compte Minecraft avec <span className="text-bone">/link</span> pour lancer.
          </p>
        ) : (
          <button
            type="button"
            onClick={spin}
            disabled={spinning || remaining <= 0}
            className="pressable w-fit border border-gold bg-gold/10 px-5 py-2 font-tech text-[11px] uppercase tracking-[0.22em] text-gold disabled:opacity-40"
          >
            {spinning ? "La roue tourne…" : remaining <= 0 ? "Reviens lundi" : "Lancer la roulette"}
          </button>
        )}
        {prize ? <p className="font-display text-xl text-bone">Lot : {prize}</p> : null}
        {state?.lastPrize && !prize ? (
          <p className="text-sm text-steel">Dernier lot : {state.lastPrize}</p>
        ) : null}
        {error ? <p className="text-sm text-ember-glow">{error}</p> : null}
        <ul className="grid gap-2 sm:grid-cols-2">
          {ROULETTE_TABLE.map((entry) => (
            <li key={entry.id} className="flex justify-between border-b border-iron-line/40 py-1 text-sm">
              <span className="text-bone">{entry.label}</span>
              <span className="font-tech text-[11px] text-steel">{formatChance(entry.weight)}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
