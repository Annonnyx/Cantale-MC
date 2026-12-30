"use client";

import { useState } from "react";

export function UnsubscribeForm({ token }: { token: string }) {
  const [status, setStatus] = useState<"idle" | "submitting" | "success" | "error">("idle");
  const [message, setMessage] = useState<string | null>(null);

  async function unsubscribe() {
    if (status === "submitting") return;
    setStatus("submitting");
    setMessage(null);
    try {
      const res = await fetch("/api/newsletter/unsubscribe", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token }),
      });
      const data = (await res.json().catch(() => null)) as
        | { ok?: boolean; already?: boolean; error?: string }
        | null;
      if (!res.ok || !data?.ok) {
        setStatus("error");
        setMessage(data?.error ?? "Désinscription impossible.");
        return;
      }
      setStatus("success");
      setMessage(
        data.already
          ? "Cette adresse n'est plus inscrite à la newsletter."
          : "Tu es désinscrit de la newsletter CANTALE.",
      );
    } catch {
      setStatus("error");
      setMessage("Impossible de joindre le serveur.");
    }
  }

  if (status === "success") {
    return <p className="text-sm leading-relaxed text-steel">{message}</p>;
  }

  return (
    <div className="flex flex-col gap-4">
      <button
        type="button"
        onClick={() => void unsubscribe()}
        disabled={status === "submitting"}
        className="pressable w-fit border border-ember px-5 py-2.5 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone disabled:opacity-50"
      >
        {status === "submitting" ? "Désinscription…" : "Me désinscrire"}
      </button>
      {message && (
        <p className="text-sm text-ember-glow" role="alert">
          {message}
        </p>
      )}
    </div>
  );
}
