import Link from "next/link";

export function Concept() {
  return (
    <section aria-labelledby="concept-title" className="mx-auto w-full max-w-7xl px-5 py-24 sm:px-8 sm:py-32">
      <div className="grid items-center gap-12 lg:grid-cols-2">
        <div className="reveal flex flex-col gap-6">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Saison 1
          </span>
          <h2
            id="concept-title"
            className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl"
          >
            Ton premier royaume
          </h2>
          <p className="max-w-lg text-base leading-relaxed text-steel">
            Sur Cantale, tu peux fonder ton royaume dès ton arrivée. Trouve un coin
            qui te plaît dans le Build, tape /r create &lt;nom&gt; et invite tes amis
            quand tu veux. En montant de prestige, tu gagnes des{" "}
            <Link href="/boutique" className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone">
              Couronnes
            </Link>{" "}
            pour acheter des cosmétiques, des options de confort ou des objets personnalisés.
          </p>
          <div className="grid gap-3 sm:grid-cols-3">
            {[
              { title: "Build", text: "Agrandis ton village en revendiquant les terrains voisins." },
              { title: "PvP", text: "Traque les joueurs qui ont une prime sur la tête." },
              { title: "Farm", text: "Vends tes récoltes à l’hôtel des ventes." },
            ].map((pillar) => (
              <div key={pillar.title} className="card-soft border border-iron-line bg-iron p-4">
                <h3 className="font-display text-sm font-semibold text-bone">{pillar.title}</h3>
                <p className="mt-1 text-xs leading-relaxed text-steel">{pillar.text}</p>
              </div>
            ))}
          </div>
        </div>

        <div className="reveal reveal-stagger grid gap-4 sm:grid-cols-2">
          {[
            {
              title: "Royaumes et territoires",
              text: "Avec /r map, repère les terrains libres autour de ta base. Hors guerre, les autres royaumes ne peuvent pas casser tes blocs.",
              href: "/wiki/royaumes/creer-gerer-royaume",
            },
            {
              title: "Quatre mondes",
              text: "Ouvre /mondes pour passer du Hub au Build, partir miner dans Ressources ou rejoindre la Warzone.",
              href: "/wiki",
            },
            {
              title: "Monnaie du serveur",
              text: "Tu gagnes tes Cantox en jouant. Tape /daily pour en récupérer 1 000 par jour et /bal pour voir ton solde.",
              href: "/wiki/economie/cantox",
            },
            {
              title: "Quatre classements",
              text: "Retrouve la place de ton royaume en PvP, en Build, en Économie et dans les Events.",
              href: "/classements",
            },
          ].map((card) => (
            <Link
              key={card.title}
              href={card.href}
              className="card-lift group flex flex-col gap-3 border border-iron-line bg-iron p-6 hover:border-ember"
            >
              <h3 className="font-display text-lg font-semibold text-steel-light transition-colors group-hover:text-bone">
                {card.title}
              </h3>
              <span className="text-sm leading-relaxed text-steel">{card.text}</span>
              <span className="mt-auto pt-2 font-tech text-[10px] uppercase tracking-[0.25em] text-ember-glow">
                Découvrir <span className="cta-arrow">→</span>
              </span>
            </Link>
          ))}
        </div>
      </div>
    </section>
  );
}
