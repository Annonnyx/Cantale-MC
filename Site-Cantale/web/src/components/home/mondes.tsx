import Link from "next/link";

const WORLDS = [
  {
    name: "Hub",
    role: "Sanctuaire",
    text: "Apparition, boutiques, personnages, tutoriel. Pas de combat, pas de faim.",
  },
  {
    name: "Monde Build",
    role: "Royaumes",
    text: "Bâtis ta base et protège tes terres. Le PvP y est limité aux guerres et aux événements prévus.",
  },
  {
    name: "Monde Ressources",
    role: "Farm",
    text: "Mine et récolte. Aucun territoire protégé. PvP interdit. Remise à zéro annoncée.",
  },
  {
    name: "Warzone",
    role: "PvP",
    text: "PvP 24 h/24 sur 528 × 528 blocs. Aucun claim. Entre avec /mondes warzone.",
  },
] as const;

export function Mondes() {
  return (
    <section aria-labelledby="mondes-title" className="border-t border-iron-line/60">
      <div className="mx-auto w-full max-w-7xl px-5 py-24 sm:px-8 sm:py-32">
        <div className="reveal flex flex-col gap-4 pb-12">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Quatre mondes
          </span>
          <h2 id="mondes-title" className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
            Chaque monde a sa loi.
          </h2>
          <p className="max-w-2xl text-base leading-relaxed text-steel">
            Java vanilla, Bedrock et le mod Fabric optionnel partagent le même serveur.
            La minimap officielle reste Java uniquement.{" "}
            <Link href="/wiki/saison/mondes" className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone">
              Détail des quatre mondes
            </Link>
            .
          </p>
        </div>
        <div className="reveal reveal-stagger grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          {WORLDS.map((world, index) => (
            <article key={world.name} className="card-soft flex flex-col gap-3 border border-iron-line bg-iron p-6">
              <span className="font-tech text-[10px] uppercase tracking-[0.24em] text-steel">
                {String(index + 1).padStart(2, "0")} — {world.role}
              </span>
              <h3 className="font-display text-xl font-semibold text-bone">{world.name}</h3>
              <p className="text-sm leading-relaxed text-steel">{world.text}</p>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}
