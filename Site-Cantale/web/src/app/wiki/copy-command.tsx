"use client";

import { Check, Copy } from "lucide-react";
import { useState } from "react";

export function CopyCommand({ syntax }: { syntax: string }) {
  const [status, setStatus] = useState("");
  async function copy() {
    try {
      await navigator.clipboard.writeText(syntax);
      setStatus("Copié");
    } catch {
      setStatus("Sélectionne la commande pour la copier.");
    }
  }

  return (
    <div className="flex flex-wrap items-center justify-between gap-2">
      <code className="select-all text-sm leading-relaxed text-amber-300 [overflow-wrap:anywhere]">
        {syntax}
      </code>
      <button
        type="button"
        className="flex items-center gap-2 py-2 text-sm text-steel-light hover:text-bone"
        aria-label={`Copier ${syntax}`}
        onClick={copy}
        onBlur={() => setStatus("")}
      >
        {status === "Copié" ? <Check size={16} aria-hidden /> : <Copy size={16} aria-hidden />}
        <span aria-live="polite">{status || "Copier"}</span>
      </button>
    </div>
  );
}
