"use client";

import { useEffect, useState } from "react";

type GameState = "open" | "offline" | "unreachable";

type Status = {
  state: GameState;
  online: number | null;
  max: number | null;
};

function parseState(value: unknown): GameState | null {
  return value === "open" || value === "offline" || value === "unreachable" ? value : null;
}

async function fetchStatus(): Promise<Status> {
  try {
    const res = await fetch("/api/server/status", { signal: AbortSignal.timeout(10_000) });
    const data = (await res.json()) as {
      state?: unknown;
      online?: number | null;
      max?: number | null;
    };
    const state = parseState(data.state);
    if (state) {
      return {
        state,
        online: typeof data.online === "number" ? data.online : null,
        max: data.max ?? null,
      };
    }
    if (res.ok && typeof data.online === "number") {
      return { state: "open", online: data.online, max: data.max ?? null };
    }
    return { state: res.ok ? "unreachable" : "offline", online: null, max: null };
  } catch {
    return { state: "unreachable", online: null, max: null };
  }
}

function headerLabel(status: Status | null): string {
  if (!status || status.state !== "open") return "hors ligne";
  if (typeof status.online === "number" && status.online > 0) return String(status.online);
  if (status.online === 0) return "en ligne";
  return "hors ligne";
}

export function LiveCounter() {
  const [status, setStatus] = useState<Status | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      const next = await fetchStatus();
      if (cancelled) return;
      setStatus(next);
      setReady(true);
    };
    load();
    const id = setInterval(load, 30_000);
    return () => {
      cancelled = true;
      clearInterval(id);
    };
  }, []);

  const open = ready && status?.state === "open";
  const label = !ready ? "hors ligne" : headerLabel(status);

  return (
    <span className="flex items-center gap-2 font-tech text-[11px] uppercase tracking-[0.2em] text-steel-light">
      <span
        aria-hidden
        className={`inline-block h-1.5 w-1.5 rounded-full ${
          open ? "live-dot bg-ember-glow" : "bg-steel"
        }`}
      />
      <span className="text-bone">{label}</span>
      {open && typeof status?.online === "number" && status.online > 0 ? (
        <span className="sr-only">joueurs actuellement connectés</span>
      ) : null}
    </span>
  );
}
