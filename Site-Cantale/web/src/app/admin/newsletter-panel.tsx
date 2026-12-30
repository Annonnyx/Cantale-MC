"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import {
  NEWSLETTER_BODY_MAX,
  NEWSLETTER_SUBJECT_MAX,
  newsletterStatusLabel,
  type NewsletterStatus,
} from "@/lib/newsletter";

const FIELD =
  "w-full border border-iron-line bg-ash-deep px-3 py-2 text-sm text-bone placeholder:text-steel focus:border-ember focus:outline-none";
const BTN =
  "pressable border border-iron-line px-3 py-2 font-tech text-[10px] uppercase tracking-[0.18em] text-steel-light hover:border-ember hover:text-bone disabled:opacity-40";
const BTN_EMBER =
  "pressable border border-ember px-3 py-2 font-tech text-[10px] uppercase tracking-[0.18em] text-ember-glow hover:bg-ember hover:text-bone disabled:opacity-40";

type Subscriber = {
  id: number;
  email: string;
  status: NewsletterStatus;
  source: string;
  consentAt: number;
  confirmedAt: number | null;
  unsubscribedAt: number | null;
  updatedAt: number;
};

type SendLog = {
  id: number;
  subject: string;
  recipientCount: number;
  sentCount: number;
  failedCount: number;
  status: string;
  createdAt: number;
  errorSummary: string | null;
};

type AdminNewsletterPayload = {
  subscribers?: Subscriber[];
  sends?: SendLog[];
  confirmedCount?: number;
  cooldownRemaining?: number;
  sendsToday?: number;
  maxPerDay?: number;
  mailConfigured?: boolean;
  error?: string;
};

async function readError(res: Response): Promise<string> {
  try {
    const body = (await res.json()) as { error?: string };
    if (body.error) return body.error;
  } catch {
    /* keep status */
  }
  return `Erreur ${res.status}`;
}

function formatUnix(value: number | null): string {
  if (!value) return "—";
  return new Date(value * 1000).toLocaleString("fr-FR");
}

export function NewsletterPanel() {
  const [subscribers, setSubscribers] = useState<Subscriber[]>([]);
  const [sends, setSends] = useState<SendLog[]>([]);
  const [confirmedCount, setConfirmedCount] = useState(0);
  const [cooldownRemaining, setCooldownRemaining] = useState(0);
  const [sendsToday, setSendsToday] = useState(0);
  const [maxPerDay, setMaxPerDay] = useState(6);
  const [mailConfigured, setMailConfigured] = useState(true);
  const [filter, setFilter] = useState<"all" | NewsletterStatus>("all");
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("");
  const [confirmSend, setConfirmSend] = useState(false);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    const res = await fetch("/api/admin/newsletter", { cache: "no-store" });
    if (!res.ok) throw new Error(await readError(res));
    const data = (await res.json()) as AdminNewsletterPayload;
    setSubscribers(data.subscribers ?? []);
    setSends(data.sends ?? []);
    setConfirmedCount(Number(data.confirmedCount) || 0);
    setCooldownRemaining(Number(data.cooldownRemaining) || 0);
    setSendsToday(Number(data.sendsToday) || 0);
    setMaxPerDay(Number(data.maxPerDay) || 6);
    setMailConfigured(data.mailConfigured !== false);
  }, []);

  useEffect(() => {
    let cancelled = false;
    const kickoff = setTimeout(() => {
      void refresh()
        .catch((err: unknown) => {
          if (!cancelled) setError(err instanceof Error ? err.message : "Newsletter indisponible.");
        })
        .finally(() => {
          if (!cancelled) setLoading(false);
        });
    }, 0);
    return () => {
      cancelled = true;
      clearTimeout(kickoff);
    };
  }, [refresh]);

  const visible = useMemo(
    () => (filter === "all" ? subscribers : subscribers.filter((row) => row.status === filter)),
    [filter, subscribers],
  );

  async function sendNewsletter() {
    setBusy(true);
    setError(null);
    setResult(null);
    try {
      const res = await fetch("/api/admin/newsletter/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          subject: subject.trim(),
          body: body.trim(),
          confirm: true,
          expectedCount: confirmedCount,
        }),
      });
      const data = (await res.json().catch(() => null)) as
        | {
            ok?: boolean;
            error?: string;
            sentCount?: number;
            failedCount?: number;
            recipientCount?: number;
            status?: string;
            errorSummary?: string | null;
          }
        | null;
      if (!res.ok) {
        throw new Error(data?.error ?? `Erreur ${res.status}`);
      }
      setResult(
        `Envoi ${data?.status ?? "terminé"} : ${data?.sentCount ?? 0} / ${data?.recipientCount ?? 0} délivrés` +
          (data?.failedCount ? `, ${data.failedCount} échec(s)` : "") +
          (data?.errorSummary ? ` — ${data.errorSummary}` : ""),
      );
      setConfirmSend(false);
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Envoi impossible.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="border border-iron-line bg-iron p-5">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="font-display text-xl text-bone">Newsletter</h2>
          <p className="mt-2 max-w-2xl text-sm text-steel-light">
            Envoi depuis <span className="text-bone">contact@cantale.world</span> vers les
            abonnés confirmés uniquement. Chaque message inclut un lien de désinscription signé.
            Un second envoi attend 10 minutes, plafond {maxPerDay} / 24 h.
          </p>
        </div>
        <a
          href="/newsletter"
          className="font-tech text-[10px] uppercase tracking-[0.18em] text-ember-glow hover:text-bone"
        >
          Page publique
        </a>
      </div>

      {loading ? (
        <p className="mt-6 text-sm text-steel">Chargement…</p>
      ) : (
        <div className="mt-6 grid gap-8 lg:grid-cols-[1.1fr_0.9fr]">
          <div>
            <p className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
              {confirmedCount} confirmé{confirmedCount > 1 ? "s" : ""} · {subscribers.length} au
              total · {sendsToday} envoi{sendsToday > 1 ? "s" : ""} / 24 h
              {cooldownRemaining > 0 ? ` · cooldown ${cooldownRemaining}s` : ""}
            </p>
            {!mailConfigured && (
              <p className="mt-3 text-sm text-ember-glow">
                Envoi indisponible : clé Resend absente côté serveur.
              </p>
            )}

            <div className="mt-4 flex flex-wrap gap-2">
              {(["all", "confirmed", "pending", "unsubscribed"] as const).map((value) => (
                <button
                  key={value}
                  type="button"
                  onClick={() => setFilter(value)}
                  className={filter === value ? BTN_EMBER : BTN}
                >
                  {value === "all" ? "Tous" : newsletterStatusLabel(value)}
                </button>
              ))}
            </div>

            <ul className="mt-4 max-h-[28rem] space-y-1 overflow-y-auto">
              {visible.length === 0 ? (
                <li className="text-sm text-steel">Aucun abonné dans ce filtre.</li>
              ) : (
                visible.map((row) => (
                  <li
                    key={row.id}
                    className="flex flex-wrap items-baseline justify-between gap-2 border-b border-iron-line/40 py-2"
                  >
                    <span className="min-w-0 truncate text-sm text-bone">{row.email}</span>
                    <span className="font-tech text-[10px] uppercase tracking-[0.16em] text-steel">
                      {newsletterStatusLabel(row.status)} · {row.source} · {formatUnix(row.updatedAt ?? row.consentAt)}
                    </span>
                  </li>
                ))
              )}
            </ul>
          </div>

          <div className="flex flex-col gap-4">
            <label className="flex flex-col gap-2">
              <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">Sujet</span>
              <input
                value={subject}
                onChange={(event) => setSubject(event.target.value)}
                maxLength={NEWSLETTER_SUBJECT_MAX}
                className={FIELD}
                placeholder="Annonce de saison…"
              />
            </label>
            <label className="flex flex-col gap-2">
              <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">Message</span>
              <textarea
                value={body}
                onChange={(event) => setBody(event.target.value)}
                maxLength={NEWSLETTER_BODY_MAX}
                rows={10}
                className={`${FIELD} resize-y`}
                placeholder="Texte brut. Le lien de désinscription est ajouté automatiquement."
              />
            </label>

            <label className="flex cursor-pointer items-start gap-3 border border-iron-line bg-ash p-4">
              <input
                type="checkbox"
                checked={confirmSend}
                onChange={(event) => setConfirmSend(event.target.checked)}
                className="mt-0.5 h-4 w-4 shrink-0 cursor-pointer appearance-none border border-iron-line bg-ash transition-colors checked:border-ember checked:bg-ember"
              />
              <span className="text-sm leading-relaxed text-steel">
                Je confirme l&apos;envoi à {confirmedCount} abonné{confirmedCount > 1 ? "s" : ""}{" "}
                confirmé{confirmedCount > 1 ? "s" : ""}. Cette action est journalisée.
              </span>
            </label>

            <button
              type="button"
              disabled={
                busy ||
                !confirmSend ||
                confirmedCount === 0 ||
                cooldownRemaining > 0 ||
                !mailConfigured
              }
              onClick={() => void sendNewsletter()}
              className={BTN_EMBER}
            >
              {busy ? "Envoi…" : "Envoyer la newsletter"}
            </button>

            {error && (
              <p className="text-sm text-ember-glow" role="alert">
                {error}
              </p>
            )}
            {result && <p className="text-sm text-steel-light">{result}</p>}

            <div>
              <h3 className="font-display text-lg text-bone">Journal d&apos;envoi</h3>
              <ul className="mt-3 max-h-56 space-y-2 overflow-y-auto">
                {sends.length === 0 ? (
                  <li className="text-sm text-steel">Aucun envoi pour le moment.</li>
                ) : (
                  sends.map((send) => (
                    <li key={send.id} className="border-b border-iron-line/40 pb-2 text-sm text-steel-light">
                      <span className="text-bone">{send.subject}</span>
                      <span className="mt-1 block font-tech text-[10px] uppercase tracking-[0.16em] text-steel">
                        {send.status} · {send.sentCount}/{send.recipientCount} · {formatUnix(send.createdAt)}
                      </span>
                      {send.errorSummary && (
                        <span className="mt-1 block text-xs text-ember-glow">{send.errorSummary}</span>
                      )}
                    </li>
                  ))
                )}
              </ul>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
