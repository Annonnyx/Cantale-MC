"use client";

import { useState, type FormEvent } from "react";
import { NEWSLETTER_EMAIL_MAX } from "@/lib/newsletter";

const inputClasses =
  "w-full border border-iron-line bg-ash px-3.5 py-2.5 text-sm text-bone placeholder:text-steel/60 transition-colors focus:border-ember-glow focus:outline-none";

export function NewsletterForm() {
  const [email, setEmail] = useState("");
  const [consent, setConsent] = useState(false);
  const [honeypot, setHoneypot] = useState("");
  const [status, setStatus] = useState<"idle" | "submitting" | "success" | "error">("idle");
  const [message, setMessage] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (status === "submitting") return;
    if (!email.trim()) {
      setStatus("error");
      setMessage("Indique ton adresse e-mail.");
      return;
    }
    if (!consent) {
      setStatus("error");
      setMessage("Coche la case de consentement pour t'inscrire.");
      return;
    }
    setStatus("submitting");
    setMessage(null);
    try {
      const res = await fetch("/api/newsletter/subscribe", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: email.trim(), consent, website: honeypot }),
      });
      const data = (await res.json().catch(() => null)) as
        | { ok?: boolean; message?: string; error?: string }
        | null;
      if (!res.ok || !data?.ok) {
        setStatus("error");
        setMessage(data?.error ?? "Inscription impossible. Réessaie dans un instant.");
        return;
      }
      setStatus("success");
      setMessage(data.message ?? "Vérifie ta boîte mail pour confirmer l'inscription.");
    } catch {
      setStatus("error");
      setMessage("Impossible de joindre le serveur. Vérifie ta connexion et réessaie.");
    }
  }

  if (status === "success") {
    return (
      <div className="border border-ember/60 bg-iron p-8">
        <h2 className="font-display text-2xl font-semibold text-bone">Presque terminé</h2>
        <p className="mt-3 max-w-2xl text-sm leading-relaxed text-steel">{message}</p>
      </div>
    );
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="relative flex flex-col gap-6 border border-iron-line bg-iron p-6 sm:p-10"
      noValidate
    >
      <div className="flex flex-col gap-2">
        <label
          htmlFor="newsletter-email"
          className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel"
        >
          E-mail <span className="text-ember-glow">requis</span>
        </label>
        <input
          id="newsletter-email"
          type="email"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          placeholder="toi@exemple.fr"
          maxLength={NEWSLETTER_EMAIL_MAX}
          autoComplete="email"
          className={inputClasses}
        />
      </div>

      <label className="flex cursor-pointer items-start gap-3 border border-iron-line bg-ash p-4">
        <input
          type="checkbox"
          checked={consent}
          onChange={(event) => setConsent(event.target.checked)}
          className="mt-0.5 h-4 w-4 shrink-0 cursor-pointer appearance-none border border-iron-line bg-ash transition-colors checked:border-ember checked:bg-ember"
        />
        <span className="text-sm leading-relaxed text-steel">
          J&apos;accepte de recevoir la newsletter CANTALE à cette adresse. Je pourrai me
          désinscrire à tout moment via le lien présent dans chaque e-mail. Aucune inscription
          n&apos;est faite sans confirmation.
        </span>
      </label>

      <div aria-hidden="true" className="absolute -left-[9999px] top-auto h-px w-px overflow-hidden">
        <label htmlFor="newsletter-website">Ne pas remplir</label>
        <input
          id="newsletter-website"
          type="text"
          name="website"
          value={honeypot}
          onChange={(event) => setHoneypot(event.target.value)}
          tabIndex={-1}
          autoComplete="off"
        />
      </div>

      {message && (
        <p className="border border-ember/60 bg-ash px-4 py-3 text-sm text-ember-glow" role="alert">
          {message}
        </p>
      )}

      <button
        type="submit"
        disabled={status === "submitting"}
        className="pressable w-fit bg-ember px-5 py-2.5 font-tech text-[11px] uppercase tracking-[0.22em] text-bone hover:bg-ember-glow disabled:cursor-not-allowed disabled:opacity-50"
      >
        {status === "submitting" ? "Envoi…" : "Recevoir le lien de confirmation"}
      </button>
    </form>
  );
}
