"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import {
  CMS_BLOCK_TYPES,
  cmsBlockTypeLabel,
  type CmsBlock,
  type CmsBlockPayload,
  type CmsBlockType,
  type CmsSection,
} from "@/lib/cms";

const FIELD =
  "w-full border border-iron-line bg-ash-deep px-3 py-2 text-sm text-bone placeholder:text-steel focus:border-ember focus:outline-none";
const BTN =
  "pressable border border-iron-line px-3 py-2 font-tech text-[10px] uppercase tracking-[0.18em] text-steel-light hover:border-ember hover:text-bone disabled:opacity-40";
const BTN_EMBER =
  "pressable border border-ember px-3 py-2 font-tech text-[10px] uppercase tracking-[0.18em] text-ember-glow hover:bg-ember hover:text-bone disabled:opacity-40";

type Draft = Record<string, string>;

function emptyDraft(type: CmsBlockType): Draft {
  switch (type) {
    case "text":
      return { body: "" };
    case "image":
      return { src: "", alt: "", caption: "" };
    case "video":
      return { url: "", title: "", caption: "" };
    case "link":
      return { href: "", label: "", style: "button" };
    case "announcement":
      return { title: "", body: "", tone: "info" };
  }
}

function draftFromBlock(block: CmsBlock): Draft {
  const payload = block.payload as Record<string, string>;
  return { ...emptyDraft(block.type), ...payload };
}

async function readError(res: Response): Promise<string> {
  try {
    const body = (await res.json()) as { error?: string };
    if (body.error) return body.error;
  } catch {
    /* keep status */
  }
  return `Erreur ${res.status}`;
}

export function CmsPanel() {
  const [sections, setSections] = useState<CmsSection[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [newTitle, setNewTitle] = useState("");
  const [openId, setOpenId] = useState<number | null>(null);

  const refresh = useCallback(async () => {
    const res = await fetch("/api/admin/cms", { cache: "no-store" });
    if (!res.ok) throw new Error(await readError(res));
    const data = (await res.json()) as { sections?: CmsSection[] };
    setSections(data.sections ?? []);
  }, []);

  useEffect(() => {
    let cancelled = false;
    const kickoff = setTimeout(() => {
      void refresh()
        .catch((err: unknown) => {
          if (!cancelled) setError(err instanceof Error ? err.message : "CMS indisponible.");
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

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Action impossible.");
    } finally {
      setBusy(false);
    }
  };

  const moveSection = (index: number, dir: -1 | 1) => {
    const next = [...sections];
    const target = index + dir;
    if (target < 0 || target >= next.length) return;
    const tmp = next[index];
    next[index] = next[target];
    next[target] = tmp;
    void run(async () => {
      const res = await fetch("/api/admin/cms/reorder", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ ids: next.map((section) => section.id) }),
      });
      if (!res.ok) throw new Error(await readError(res));
    });
  };

  return (
    <section className="border border-iron-line bg-iron p-5">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="font-display text-xl text-bone">Contenu du site</h2>
          <p className="mt-2 max-w-2xl text-sm text-steel-light">
            Crée des rubriques (titre + blocs texte, image, vidéo, lien, annonce). Publie pour
            afficher sur <span className="text-bone">/actualites</span> et, si coché, sur
            l&apos;accueil. Vidéo : colle un lien YouTube / Vimeo, une URL MP4, ou uploade un
            fichier court (2 Mo max).
          </p>
        </div>
        <a
          href="/actualites"
          className="font-tech text-[10px] uppercase tracking-[0.18em] text-ember-glow hover:text-bone"
        >
          Voir la page publique
        </a>
      </div>

      <form
        className="mt-6 flex flex-col gap-3 sm:flex-row"
        onSubmit={(event) => {
          event.preventDefault();
          const title = newTitle.trim();
          if (!title) return;
          void run(async () => {
            const res = await fetch("/api/admin/cms", {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({ title, showOnHome: true }),
            });
            if (!res.ok) throw new Error(await readError(res));
            const data = (await res.json()) as { section?: CmsSection };
            setNewTitle("");
            if (data.section) setOpenId(data.section.id);
          });
        }}
      >
        <label className="sr-only" htmlFor="cms-new-title">
          Titre de la nouvelle rubrique
        </label>
        <input
          id="cms-new-title"
          value={newTitle}
          onChange={(e) => setNewTitle(e.target.value)}
          placeholder="Titre de rubrique — ex. Bande-annonce Saison 1"
          className={FIELD}
        />
        <button type="submit" disabled={busy || !newTitle.trim()} className={BTN_EMBER}>
          Créer la rubrique
        </button>
      </form>

      {error ? (
        <p className="mt-4 text-sm text-ember-glow" role="alert">
          {error}
        </p>
      ) : null}

      <div className="mt-6 flex flex-col gap-4">
        {loading ? (
          <p className="text-sm text-steel">Chargement des rubriques…</p>
        ) : sections.length === 0 ? (
          <p className="text-sm text-steel">Aucune rubrique. Crée-en une pour ajouter une vidéo.</p>
        ) : (
          sections.map((section, index) => (
            <SectionCard
              key={section.id}
              section={section}
              index={index}
              total={sections.length}
              open={openId === section.id}
              busy={busy}
              onToggle={() => setOpenId((id) => (id === section.id ? null : section.id))}
              onMove={(dir) => moveSection(index, dir)}
              onRun={run}
            />
          ))
        )}
      </div>
    </section>
  );
}

function SectionCard({
  section,
  index,
  total,
  open,
  busy,
  onToggle,
  onMove,
  onRun,
}: {
  section: CmsSection;
  index: number;
  total: number;
  open: boolean;
  busy: boolean;
  onToggle: () => void;
  onMove: (dir: -1 | 1) => void;
  onRun: (fn: () => Promise<void>) => Promise<void>;
}) {
  const [title, setTitle] = useState(section.title);
  const [addType, setAddType] = useState<CmsBlockType>("video");
  const [draft, setDraft] = useState<Draft>(emptyDraft("video"));

  useEffect(() => {
    setTitle(section.title);
  }, [section.title]);

  const moveBlock = (blockIndex: number, dir: -1 | 1) => {
    const next = [...section.blocks];
    const target = blockIndex + dir;
    if (target < 0 || target >= next.length) return;
    const tmp = next[blockIndex];
    next[blockIndex] = next[target];
    next[target] = tmp;
    void onRun(async () => {
      const res = await fetch("/api/admin/cms/blocks/reorder", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ sectionId: section.id, ids: next.map((block) => block.id) }),
      });
      if (!res.ok) throw new Error(await readError(res));
    });
  };

  return (
    <article className="border border-iron-line/80 bg-ash-deep/40 p-4">
      <div className="flex flex-wrap items-center gap-2">
        <button type="button" onClick={onToggle} className="min-w-0 flex-1 text-left">
          <span className="font-display text-lg text-bone">{section.title}</span>
          <span className="ml-3 font-tech text-[10px] uppercase tracking-[0.16em] text-steel">
            {section.published ? "Publiée" : "Brouillon"}
            {section.showOnHome ? " · Accueil" : ""}
            {` · ${section.blocks.length} bloc${section.blocks.length > 1 ? "s" : ""}`}
          </span>
        </button>
        <button type="button" className={BTN} disabled={busy || index === 0} onClick={() => onMove(-1)}>
          Monter
        </button>
        <button
          type="button"
          className={BTN}
          disabled={busy || index === total - 1}
          onClick={() => onMove(1)}
        >
          Descendre
        </button>
      </div>

      {open ? (
        <div className="mt-4 flex flex-col gap-5 border-t border-iron-line/50 pt-4">
          <div className="flex flex-col gap-3 sm:flex-row">
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className={FIELD}
              aria-label="Titre de la rubrique"
            />
            <button
              type="button"
              className={BTN}
              disabled={busy || !title.trim() || title.trim() === section.title}
              onClick={() =>
                void onRun(async () => {
                  const res = await fetch(`/api/admin/cms/${section.id}`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ title: title.trim() }),
                  });
                  if (!res.ok) throw new Error(await readError(res));
                })
              }
            >
              Renommer
            </button>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              className={section.published ? BTN : BTN_EMBER}
              disabled={busy}
              onClick={() =>
                void onRun(async () => {
                  const res = await fetch(`/api/admin/cms/${section.id}`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ published: !section.published }),
                  });
                  if (!res.ok) throw new Error(await readError(res));
                })
              }
            >
              {section.published ? "Dépublier" : "Publier"}
            </button>
            <button
              type="button"
              className={BTN}
              disabled={busy}
              onClick={() =>
                void onRun(async () => {
                  const res = await fetch(`/api/admin/cms/${section.id}`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ showOnHome: !section.showOnHome }),
                  });
                  if (!res.ok) throw new Error(await readError(res));
                })
              }
            >
              {section.showOnHome ? "Retirer de l'accueil" : "Afficher sur l'accueil"}
            </button>
            <button
              type="button"
              className={BTN}
              disabled={busy}
              onClick={() => {
                if (!window.confirm(`Supprimer la rubrique « ${section.title} » et ses blocs ?`)) {
                  return;
                }
                void onRun(async () => {
                  const res = await fetch(`/api/admin/cms/${section.id}`, { method: "DELETE" });
                  if (!res.ok) throw new Error(await readError(res));
                });
              }}
            >
              Supprimer
            </button>
          </div>

          <ul className="flex flex-col gap-4">
            {section.blocks.map((block, blockIndex) => (
              <li key={block.id}>
                <BlockEditor
                  block={block}
                  busy={busy}
                  canUp={blockIndex > 0}
                  canDown={blockIndex < section.blocks.length - 1}
                  onMove={(dir) => moveBlock(blockIndex, dir)}
                  onRun={onRun}
                />
              </li>
            ))}
          </ul>

          <div className="border border-iron-line/60 p-4">
            <p className="font-tech text-[10px] uppercase tracking-[0.18em] text-steel">
              Ajouter un bloc
            </p>
            <div className="mt-3 flex flex-wrap gap-2">
              {CMS_BLOCK_TYPES.map((type) => (
                <button
                  key={type}
                  type="button"
                  className={addType === type ? BTN_EMBER : BTN}
                  onClick={() => {
                    setAddType(type);
                    setDraft(emptyDraft(type));
                  }}
                >
                  {cmsBlockTypeLabel(type)}
                </button>
              ))}
            </div>
            <div className="mt-4">
              <BlockFields type={addType} draft={draft} onChange={setDraft} disabled={busy} />
            </div>
            <button
              type="button"
              className={`${BTN_EMBER} mt-4`}
              disabled={busy}
              onClick={() =>
                void onRun(async () => {
                  const res = await fetch(`/api/admin/cms/${section.id}/blocks`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ type: addType, payload: draft }),
                  });
                  if (!res.ok) throw new Error(await readError(res));
                  setDraft(emptyDraft(addType));
                })
              }
            >
              Ajouter {cmsBlockTypeLabel(addType).toLowerCase()}
            </button>
          </div>
        </div>
      ) : null}
    </article>
  );
}

function BlockEditor({
  block,
  busy,
  canUp,
  canDown,
  onMove,
  onRun,
}: {
  block: CmsBlock;
  busy: boolean;
  canUp: boolean;
  canDown: boolean;
  onMove: (dir: -1 | 1) => void;
  onRun: (fn: () => Promise<void>) => Promise<void>;
}) {
  const [draft, setDraft] = useState<Draft>(draftFromBlock(block));
  const payloadKey = useMemo(() => JSON.stringify(block.payload), [block.payload]);

  useEffect(() => {
    setDraft(draftFromBlock(block));
  }, [block, payloadKey]);

  return (
    <div className="border border-iron-line/50 p-3">
      <div className="mb-3 flex flex-wrap items-center gap-2">
        <span className="font-tech text-[10px] uppercase tracking-[0.18em] text-ember-glow">
          {cmsBlockTypeLabel(block.type)}
        </span>
        <button type="button" className={BTN} disabled={busy || !canUp} onClick={() => onMove(-1)}>
          Monter
        </button>
        <button type="button" className={BTN} disabled={busy || !canDown} onClick={() => onMove(1)}>
          Descendre
        </button>
        <button
          type="button"
          className={BTN}
          disabled={busy}
          onClick={() => {
            if (!window.confirm("Supprimer ce bloc ?")) return;
            void onRun(async () => {
              const res = await fetch(`/api/admin/cms/blocks/${block.id}`, { method: "DELETE" });
              if (!res.ok) throw new Error(await readError(res));
            });
          }}
        >
          Supprimer
        </button>
      </div>
      <BlockFields type={block.type} draft={draft} onChange={setDraft} disabled={busy} />
      <button
        type="button"
        className={`${BTN} mt-3`}
        disabled={busy}
        onClick={() =>
          void onRun(async () => {
            const res = await fetch(`/api/admin/cms/blocks/${block.id}`, {
              method: "PATCH",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({ payload: draft as unknown as CmsBlockPayload }),
            });
            if (!res.ok) throw new Error(await readError(res));
          })
        }
      >
        Enregistrer le bloc
      </button>
    </div>
  );
}

function BlockFields({
  type,
  draft,
  onChange,
  disabled,
}: {
  type: CmsBlockType;
  draft: Draft;
  onChange: (draft: Draft) => void;
  disabled: boolean;
}) {
  const set = (key: string, value: string) => onChange({ ...draft, [key]: value });

  const upload = async (file: File, field: "src" | "url") => {
    const form = new FormData();
    form.set("file", file);
    const res = await fetch("/api/admin/cms/media", { method: "POST", body: form });
    if (!res.ok) throw new Error(await readError(res));
    const data = (await res.json()) as { media?: { url?: string } };
    if (!data.media?.url) throw new Error("Upload sans URL.");
    set(field, data.media.url);
  };

  if (type === "text") {
    return (
      <textarea
        value={draft.body ?? ""}
        onChange={(e) => set("body", e.target.value)}
        rows={5}
        disabled={disabled}
        placeholder="Texte de la rubrique"
        className={FIELD}
      />
    );
  }

  if (type === "image") {
    return (
      <div className="flex flex-col gap-2">
        <input
          value={draft.src ?? ""}
          onChange={(e) => set("src", e.target.value)}
          disabled={disabled}
          placeholder="URL https de l'image, ou /media/…"
          className={FIELD}
        />
        <input
          value={draft.alt ?? ""}
          onChange={(e) => set("alt", e.target.value)}
          disabled={disabled}
          placeholder="Texte alternatif (obligatoire)"
          className={FIELD}
        />
        <input
          value={draft.caption ?? ""}
          onChange={(e) => set("caption", e.target.value)}
          disabled={disabled}
          placeholder="Légende (optionnel)"
          className={FIELD}
        />
        <label className="text-xs text-steel">
          Uploader une image (JPEG, PNG, WebP, GIF — 1,5 Mo max)
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp,image/gif"
            disabled={disabled}
            className="mt-1 block w-full text-xs text-steel-light"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (!file) return;
              void upload(file, "src").catch((err: unknown) => {
                window.alert(err instanceof Error ? err.message : "Upload impossible.");
              });
            }}
          />
        </label>
      </div>
    );
  }

  if (type === "video") {
    return (
      <div className="flex flex-col gap-2">
        <input
          value={draft.url ?? ""}
          onChange={(e) => set("url", e.target.value)}
          disabled={disabled}
          placeholder="https://www.youtube.com/watch?v=… ou Vimeo ou MP4"
          className={FIELD}
        />
        <input
          value={draft.title ?? ""}
          onChange={(e) => set("title", e.target.value)}
          disabled={disabled}
          placeholder="Titre accessible de la vidéo"
          className={FIELD}
        />
        <input
          value={draft.caption ?? ""}
          onChange={(e) => set("caption", e.target.value)}
          disabled={disabled}
          placeholder="Légende (optionnel)"
          className={FIELD}
        />
        <label className="text-xs text-steel">
          Uploader une vidéo courte (MP4 / WebM — 2 Mo max). Au-delà, YouTube ou URL hébergée.
          <input
            type="file"
            accept="video/mp4,video/webm"
            disabled={disabled}
            className="mt-1 block w-full text-xs text-steel-light"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (!file) return;
              void upload(file, "url").catch((err: unknown) => {
                window.alert(err instanceof Error ? err.message : "Upload impossible.");
              });
            }}
          />
        </label>
      </div>
    );
  }

  if (type === "link") {
    return (
      <div className="flex flex-col gap-2">
        <input
          value={draft.label ?? ""}
          onChange={(e) => set("label", e.target.value)}
          disabled={disabled}
          placeholder="Libellé du bouton ou du lien"
          className={FIELD}
        />
        <input
          value={draft.href ?? ""}
          onChange={(e) => set("href", e.target.value)}
          disabled={disabled}
          placeholder="/wiki ou https://…"
          className={FIELD}
        />
        <select
          value={draft.style ?? "button"}
          onChange={(e) => set("style", e.target.value)}
          disabled={disabled}
          className={FIELD}
        >
          <option value="button">Bouton</option>
          <option value="link">Lien texte</option>
        </select>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-2">
      <input
        value={draft.title ?? ""}
        onChange={(e) => set("title", e.target.value)}
        disabled={disabled}
        placeholder="Titre de l'annonce (optionnel)"
        className={FIELD}
      />
      <textarea
        value={draft.body ?? ""}
        onChange={(e) => set("body", e.target.value)}
        rows={3}
        disabled={disabled}
        placeholder="Texte de l'annonce"
        className={FIELD}
      />
      <select
        value={draft.tone ?? "info"}
        onChange={(e) => set("tone", e.target.value)}
        disabled={disabled}
        className={FIELD}
      >
        <option value="info">Information</option>
        <option value="alert">Alerte</option>
      </select>
    </div>
  );
}
