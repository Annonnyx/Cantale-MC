import Link from "next/link";

const WORLDS = [
  {
    name: "Hub",
    role: "Sanctuaire",
    text: "Tu arrives ici avec ton kit de départ. Tape /guide pour suivre le tutoriel ou va voir les boutiques. Au Hub, ta barre de faim reste pleine et le PvP est désactivé.",
  },
  {
    name: "Monde Build",
    role: "Royaumes",
    text: "C’est ici que tu peux poser tes homes et protéger ta base. Le PvP est limité aux guerres et aux événements prévus.",
  },
  {
    name: "Monde Ressources",
    role: "Farm",
    text: "Tu peux miner ici sans risquer de te faire attaquer par un joueur. Les filons se renouvellent toutes les 6 h. Tu ne peux pas y réserver de terrain.",
  },
  {
    name: "Warzone",
    role: "PvP",
    text: "Tape /mondes warzone pour rejoindre cette zone de 528 × 528 blocs. Le PvP y est ouvert 24 h sur 24. Si un joueur te tue, il récupère ton équipement.",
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
            Où construire, miner ou combattre ?
          </h2>
          <p className="max-w-2xl text-base leading-relaxed text-steel">
            Tu peux changer de monde avec /mondes. Pour revenir au Hub, tape /spawn.{" "}
            <Link href="/wiki/saison/mondes" className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone">
              Consulter les règles de chaque monde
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
