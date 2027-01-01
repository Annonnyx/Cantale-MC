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
            Un royaume.
            <br />
            Trois piliers.
          </h2>
          <p className="max-w-lg text-base leading-relaxed text-steel">
            CANTALE est un serveur survie et royaumes, accessible, jouable entre amis.
            Build, PvP et farm pèsent autant : un bâtisseur, un farmer, un commerçant et
            un combattant peuvent contribuer de façon comparable. L&apos;objectif de
            saison : former un royaume, progresser ensemble, grimper les quatre
            classements. Les{" "}
            <Link href="/boutique" className="text-steel-light underline decoration-iron-line underline-offset-4 hover:text-bone">
              Couronnes
            </Link>{" "}
            servent aux cosmétiques, au confort et aux objets personnalisés. Les Cantox se gagnent en jeu.
          </p>
          <div className="grid gap-3 sm:grid-cols-3">
            {[
              { title: "Build", text: "Bases, villages, territoires, patrimoine." },
              { title: "PvP", text: "Warzone 24 h/24, guerres, sièges, primes, events." },
              { title: "Farm", text: "Ressources, spawners, boutique du serveur, hôtel des ventes, collections." },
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
              text: "Crée ton royaume seul ou avec tes amis dans le monde Build. Hors guerre, le territoire reste protégé.",
              href: "/wiki/royaumes/creer-gerer-royaume",
            },
            {
              title: "Quatre mondes",
              text: "Hub, Monde Build, Monde Ressources, Warzone. Chacun a ses règles de PvP, de territoires et de farm.",
              href: "/wiki",
            },
            {
              title: "Monnaie du serveur",
              text: "La Cantox se gagne en jeu : boutique, hôtel des ventes, échanges. Jamais vendue contre de l’argent réel.",
              href: "/wiki/economie/cantox",
            },
            {
              title: "Quatre classements",
              text: "PvP, Build, Économie, Events — des tableaux de royaumes, pas une course aux vies.",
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
