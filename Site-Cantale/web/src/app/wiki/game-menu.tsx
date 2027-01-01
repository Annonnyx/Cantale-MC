"use client";

import Image from "next/image";
import { useRef } from "react";
import { Expand, X } from "lucide-react";

// Ces vues sont des reconstitutions issues de l'aperçu du pack, pas des données live.
const menus: Record<string, [string, number, string, string, string]> = {
  "armure-du-garde": [
    "ui-0",
    664,
    "Inventaire",
    "Armure du Garde équipée",
    "Les quatre emplacements sont à gauche du personnage. Le casque se place tout en haut, les bottes tout en bas.",
  ],
  "commandes-joueur": [
    "ui-1",
    888,
    "/cantale",
    "Menu principal",
    "Repère le bouclier pour ton royaume et la boussole pour choisir un monde.",
  ],
  "creer-gerer-royaume": [
    "ui-2",
    888,
    "/r",
    "Menu du royaume",
    "Une fois le royaume créé, retrouve les membres, les terres et la banque dans ce menu.",
  ],
  "claims-territoire": [
    "ui-10",
    888,
    "/r map",
    "Carte des claims",
    "Une case représente un chunk. Consulte la légende du livre avant de revendiquer ton terrain.",
  ],
  "hotel-des-ventes-echanges": [
    "ui-14",
    744,
    "/ah",
    "Hôtel des ventes",
    "Les annonces sont en haut. Tes objets sont dans l’inventaire en dessous. Vérifie le prix avant de confirmer.",
  ],
  "quetes-collections": [
    "ui-28",
    744,
    "/collections",
    "Collections",
    "Choisis une famille de ressources pour suivre ta progression et retrouver les récompenses.",
  ],
  "coffres-inventaires": [
    "ui-38",
    888,
    "/pc",
    "Coffre privé",
    "La partie haute contient le coffre. Les trois rangées du bas et la barre rapide appartiennent à ton inventaire.",
  ],
};

export function GameMenu({ slug }: { slug: string }) {
  const dialog = useRef<HTMLDialogElement>(null);
  if (slug === "mondes") {
    return (
      <nav aria-label="Destinations de /mondes" className="grid grid-cols-2 gap-px border border-iron-line bg-iron-line md:grid-cols-4">
        {[["hub","compass","Hub"],["build","grass","Build"],["ressources","pickantaxe_iron","Ressources"],["warzone","sword","Warzone"]].map(([id, icon, name]) => (
          <a key={id} href={`#${id}`} className="flex flex-col items-center gap-2 bg-iron p-4 hover:bg-iron-light">
            <Image alt="" width={40} height={40} src={`/guide/${icon}.png`} unoptimized className="[image-rendering:pixelated]" />
            <strong>{name}</strong>
            <code className="text-xs text-gold">/mondes {id}</code>
          </a>
        ))}
      </nav>
    );
  }
  const menu = menus[slug];
  if (!menu) return null;
  const [file, height, command, title, description] = menu;
  const image = (
    <Image
      alt={title}
      src={`/guide/${file}.png`}
      width={704}
      height={height}
      unoptimized
      className="mx-auto max-h-[75dvh] w-full object-contain"
    />
  );
  return (
    <figure className="grid items-center gap-6 border border-gold/25 bg-iron p-5 sm:grid-cols-[minmax(12rem,15rem)_1fr] sm:p-7">
      <button
        type="button"
        className="group relative mx-auto max-w-60 cursor-zoom-in"
        onClick={() => dialog.current?.showModal()}
        aria-label={`Agrandir l’aperçu · ${title}`}
      >
        {image}
        <span className="absolute -right-2 -bottom-2 border border-gold/50 bg-ash p-2 text-gold group-hover:text-bone">
          <Expand aria-hidden size={18} />
        </span>
      </button>
      <figcaption className="space-y-3">
        <span className="font-tech text-xs uppercase tracking-[.15em] text-gold">
          Interface reconstituée
        </span>
        <h2 className="font-display text-2xl font-semibold">{title}</h2>
        <code className="inline-block border border-iron-line/20 bg-ash px-3 py-1 text-bone">
          {command}
        </code>
        <p className="max-w-prose leading-relaxed text-steel-light">{description}</p>
      </figcaption>
      <dialog
        ref={dialog}
        aria-label={title}
        data-lenis-prevent
        className="fixed inset-0 m-auto max-h-[94dvh] w-[min(94vw,44rem)] bg-ash-deep p-4 text-bone backdrop:bg-black/85"
      >
        <div className="mb-3 flex items-center justify-between gap-2">
          <span>{title} · Reconstitution</span>
          <button
            type="button"
            onClick={() => dialog.current?.close()}
            aria-label="Fermer"
            className="p-3 hover:text-gold"
          >
            <X aria-hidden size={20} />
          </button>
        </div>
        {image}
      </dialog>
    </figure>
  );
}
