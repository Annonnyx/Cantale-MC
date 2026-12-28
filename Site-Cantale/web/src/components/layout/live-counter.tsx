"use client";

import { useEffect, useState } from "react";

type Status = { online: number; max: number | null };

/** En dessous de ce seuil, le chiffre décourage plus qu'il n'informe. */
const COUNT_THRESHOLD = 3;

async function fetchStatus(): Promise<Status | null> {
  try {
    const res = await fetch("/api/server/status", { signal: AbortSignal.timeout(4_000) });
    if (!res.ok) return null;
    const data = (await res.json()) as Partial<Status> & { online?: number | null };
    return typeof data.online === "number" ? { online: data.online, max: data.max ?? null } : null;
  } catch {
    return null;
  }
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

  const showCount = ready && status !== null && status.online >= COUNT_THRESHOLD;

  return (
    <span className="flex items-center gap-2 font-tech text-[11px] uppercase tracking-[0.2em] text-steel-light">
      <span aria-hidden className="live-dot inline-block h-1.5 w-1.5 rounded-full bg-ember-glow" />
      {showCount ? (
        <>
          <span className="text-bone">{status.online}</span>
          <span className="hidden sm:inline">en ligne</span>
          <span className="sr-only">joueurs actuellement connectés</span>
        </>
      ) : (
        <span className="text-bone">Serveur ouvert</span>
      )}
    </span>
  );
}
