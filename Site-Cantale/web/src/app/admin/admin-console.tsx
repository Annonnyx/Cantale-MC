"use client";

import { useState } from "react";
import { AdminPanel } from "./admin-panel";
import { CmsPanel } from "./cms-panel";
import { NewsletterPanel } from "./newsletter-panel";

const TABS = [
  { id: "contenu", label: "Contenu" },
  { id: "newsletter", label: "Newsletter" },
  { id: "joueurs", label: "Joueurs" },
] as const;

type TabId = (typeof TABS)[number]["id"];

export function AdminConsole() {
  const [tab, setTab] = useState<TabId>("contenu");

  return (
    <div className="mt-10 flex flex-col gap-8">
      <div className="flex flex-wrap gap-2" role="tablist" aria-label="Sections admin">
        {TABS.map((item) => (
          <button
            key={item.id}
            type="button"
            role="tab"
            aria-selected={tab === item.id}
            onClick={() => setTab(item.id)}
            className={`pressable border px-4 py-2 font-tech text-[10px] uppercase tracking-[0.18em] ${
              tab === item.id
                ? "border-ember text-ember-glow"
                : "border-iron-line text-steel-light hover:border-ember hover:text-bone"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === "contenu" && <CmsPanel />}
      {tab === "newsletter" && <NewsletterPanel />}
      {tab === "joueurs" && <AdminPanel />}
    </div>
  );
}
