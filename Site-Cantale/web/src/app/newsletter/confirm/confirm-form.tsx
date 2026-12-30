"use client";

import { useState } from "react";
import { NewsletterSubscribedState } from "./subscribed-state";

export function ConfirmForm({ token }: { token: string }) {
  const [status, setStatus] = useState<"idle" | "submitting" | "success" | "error">("idle");
  const [message, setMessage] = useState<string | null>(null);

  async function confirm() {
    if (status === "submitting") return;
    setStatus("submitting");
    setMessage(null);
    try {
      const res = await fetch("/api/newsletter/confirm", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token }),
      });
      const data = (await res.json().catch(() => null)) as
        | { ok?: boolean; already?: boolean; error?: string }
        | null;
      if (!res.ok || !data?.ok) {
        setStatus("error");
        setMessage(data?.error ?? "Confirmation impossible.");
        return;
      }
      setStatus("success");
    } catch {
      setStatus("error");
      setMessage("Impossible de joindre le serveur.");
    }
  }

  if (status === "success") {
    return <NewsletterSubscribedState />;
  }

  return (
    <div className="flex flex-col gap-4">
      <button
        type="button"
        onClick={() => void confirm()}
        disabled={status === "submitting"}
        className="pressable w-fit bg-ember px-5 py-2.5 font-tech text-[11px] uppercase tracking-[0.22em] text-bone hover:bg-ember-glow disabled:opacity-50"
      >
        {status === "submitting" ? "Confirmation…" : "Confirmer mon inscription"}
      </button>
      {message && (
        <p className="text-sm text-ember-glow" role="alert">
          {message}
        </p>
      )}
    </div>
  );
}
