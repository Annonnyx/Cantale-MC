"use client";

import Link from "next/link";
import { Stamp } from "@/components/ui/stamp";
import {
  COURONNE_CATALOG,
  CUSTOM_SHOP_CATALOG,
  RARITY_LABELS_COURONNES,
  SHOP_GRADE_COMPARE,
  SHOP_GRADE_STYLE,
  SHOP_SUBSCRIPTIONS,
  formatCouronnes,
  formatEuroMonth,
  type CouronneItem,
  type CouronneRarity,
  type ShopGradeId,
} from "@/lib/shop-catalog";
import { RoulettePanel } from "./roulette-panel";

const RARITY_STYLE: Record<CouronneRarity, string> = {
  commun: "border-steel text-steel-light",
  rare: "border-rare text-rare",
  epique: "border-epique text-epique",
  mythique: "border-mythique text-mythique",
  legendaire: "border-legendaire text-legendaire",
};

function ItemCard({ item }: { item: CouronneItem }) {
  const legendary = item.rarity === "legendaire";
  return (
    <article className={`card-soft flex flex-col gap-3 border bg-iron p-5 ${RARITY_STYLE[item.rarity]}`}>
      <span className="font-tech text-[10px] uppercase tracking-[0.22em]">
        {RARITY_LABELS_COURONNES[item.rarity]}
      </span>
      <h3 className="font-display text-lg font-semibold text-bone">{item.name}</h3>
      <p className="text-sm leading-relaxed text-steel">{item.tagline}</p>
      <p className="mt-auto font-tech text-xs text-bone">
        {legendary || item.priceCouronnes === null
          ? "Ticket d'or"
          : formatCouronnes(item.priceCouronnes)}
      </p>
      <span className="font-tech text-[10px] uppercase tracking-[0.2em] text-steel">
        {legendary ? "À demander sur Discord" : "En Couronnes"}
      </span>
    </article>
  );
}

export function BoutiqueCouronnes() {
  return (
    <main className="mx-auto w-full max-w-7xl flex-1 px-5 pb-32 pt-28 sm:px-8 sm:pt-32">
      <header className="relative overflow-hidden border border-gold/30 bg-ash-deep px-6 py-14 sm:px-10">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Boutique Cantale
        </span>
        <h1 className="mt-4 max-w-3xl font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-6xl">
          La boutique de Cantale
        </h1>
        <div className="mt-6">
          <Stamp tone="gold" rotation={-2}>
            Paiement désactivé
          </Stamp>
        </div>
        <p className="mt-6 max-w-2xl text-base leading-relaxed text-steel">
          Compare les trois abonnements et consulte les prix des objets en Couronnes.
          Les Cantox se gagnent en jeu. Aucun abonnement ne modifie les dégâts en PvP.
        </p>
      </header>

      <section className="mt-10">
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">
            Code couleur
          </span>
          {SHOP_SUBSCRIPTIONS.map((offer) => {
            const style = SHOP_GRADE_STYLE[offer.id];
            return (
              <span
                key={offer.id}
                className={`inline-flex items-center gap-2 border px-3 py-1 font-tech text-[10px] uppercase tracking-[0.18em] ${style.border} ${style.text}`}
              >
                <span className={`h-2 w-2 ${style.bar}`} aria-hidden />
                {offer.name}
              </span>
            );
          })}
        </div>
        <div className="grid gap-4 lg:grid-cols-3">
          {SHOP_SUBSCRIPTIONS.map((offer) => {
            const style = SHOP_GRADE_STYLE[offer.id];
            return (
              <article
                key={offer.id}
                className={`flex flex-col gap-4 border bg-iron p-6 ${style.border} ${
                  offer.featured ? "shadow-card-rest" : ""
                }`}
              >
                <span className={`h-1 w-12 ${style.bar}`} aria-hidden />
                <span className={`font-tech text-[10px] uppercase tracking-[0.22em] ${style.text}`}>
                  {offer.featured ? "Le plus choisi" : "Abonnement"}
                </span>
                <h2 className={`font-display text-3xl font-semibold ${style.text}`}>{offer.name}</h2>
                <p className={`font-display text-2xl ${style.text}`}>{formatEuroMonth(offer.priceEuro)}</p>
                <p className="text-sm leading-relaxed text-steel">{offer.pitch}</p>
                <ul className="flex flex-col gap-2 text-sm text-bone">
                  {offer.perks.map((perk) => (
                    <li key={perk}>{perk}</li>
                  ))}
                </ul>
                <span className="mt-auto font-tech text-[10px] uppercase tracking-[0.2em] text-steel">
                  Paiements en euros indisponibles
                </span>
              </article>
            );
          })}
        </div>
      </section>

      <GradeCompareTable />

      <div className="mt-10">
        <RoulettePanel />
      </div>

      <section className="mt-14 grid gap-4 border-t border-iron-line/60 py-10 sm:grid-cols-2 lg:grid-cols-5">
        {(
          [
            ["Commun", "10 Couronnes"],
            ["Rare", "45 Couronnes"],
            ["Épique", "250 Couronnes"],
            ["Mythique", "1 000 Couronnes"],
            ["Légendaire", "Ticket d'or"],
          ] as const
        ).map(([label, price]) => (
          <div key={label} className="border border-iron-line bg-iron p-4">
            <span className="font-tech text-[10px] uppercase tracking-[0.22em] text-steel">{label}</span>
            <p className="mt-2 font-display text-base font-semibold text-bone">{price}</p>
          </div>
        ))}
      </section>

      <section className="reveal reveal-stagger grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {COURONNE_CATALOG.map((item) => (
          <ItemCard key={item.id} item={item} />
        ))}
      </section>

      <section className="mt-14">
        <h2 className="font-display text-2xl font-semibold text-bone">Extensions de prestige</h2>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-steel">
          En jeu, ouvre la boutique avec <span className="text-bone">/shop custom</span> ou{" "}
          <span className="text-bone">/boutique custom</span>. Les extensions coûtent des Cantox.
          Les armes, outils, clés et Statio-Lytras s’obtiennent uniquement en jouant.
        </p>
        <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {CUSTOM_SHOP_CATALOG.map((item) => (
            <article key={item.id} className="card-soft flex flex-col gap-3 border border-iron-line bg-iron p-5">
              <h3 className="font-display text-lg font-semibold text-bone">{item.name}</h3>
              <p className="text-sm leading-relaxed text-steel">{item.tagline}</p>
              <p className="mt-auto font-tech text-xs text-bone">{item.priceLabel}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="mt-14 flex flex-col gap-4 border border-iron-line bg-iron p-6 sm:p-8">
        <h2 className="font-display text-2xl font-semibold text-bone">Abonnement en Couronnes</h2>
        <p className="max-w-2xl text-sm leading-relaxed text-steel">
          Pour 250 Couronnes, tu profites pendant 30 jours du stockage du grade Aventurier et
          du vol sur les terres de ton royaume. Cet abonnement ne donne ni grade dans le chat
          ni Couronnes chaque semaine. Tu peux aussi obtenir le même espace de stockage grâce au prestige.
        </p>
        <Link
          href="/vote"
          className="pressable inline-block w-fit border border-ember px-4 py-2 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone"
        >
          Gagner des récompenses en votant
        </Link>
      </section>
    </main>
  );
}

function GradeCompareTable() {
  const grades = SHOP_SUBSCRIPTIONS.map((offer) => offer.id);
  return (
    <section className="mt-10" aria-labelledby="comparer-grades">
      <h2 id="comparer-grades" className="font-display text-2xl font-semibold text-bone">
        Comparer les trois grades
      </h2>
      <p className="mt-2 max-w-2xl text-sm leading-relaxed text-steel">
        Tu as 3 homes sans grade, 5 avec Aventurier, 8 avec VIP et 13 avec GOAT.
        Chaque grade inclut les avantages du précédent.
      </p>
      <div className="mt-5 hidden overflow-x-auto md:block">
        <table className="w-full min-w-[40rem] border-collapse border border-iron-line text-left text-sm">
          <thead>
            <tr className="bg-iron">
              <th className="border border-iron-line px-3 py-3 font-tech text-[10px] uppercase tracking-[0.18em] text-steel">
                Avantage
              </th>
              {SHOP_SUBSCRIPTIONS.map((offer) => {
                const style = SHOP_GRADE_STYLE[offer.id];
                return (
                  <th
                    key={offer.id}
                    className={`border border-iron-line px-3 py-3 font-tech text-[10px] uppercase tracking-[0.18em] ${style.wash} ${style.text}`}
                  >
                    {offer.name}
                  </th>
                );
              })}
            </tr>
          </thead>
          <tbody>
            {SHOP_GRADE_COMPARE.map((row) => (
              <tr key={row.label} className="bg-ash-deep/40">
                <th
                  scope="row"
                  className="border border-iron-line px-3 py-2.5 align-top font-medium text-bone"
                >
                  {row.label}
                </th>
                {grades.map((grade) => (
                  <td
                    key={grade}
                    className={`border border-iron-line px-3 py-2.5 align-top leading-relaxed ${cellTone(grade, row[grade])}`}
                  >
                    {row[grade]}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="mt-5 grid gap-4 md:hidden">
        {SHOP_SUBSCRIPTIONS.map((offer) => {
          const style = SHOP_GRADE_STYLE[offer.id];
          return (
            <article key={offer.id} className={`border bg-iron ${style.border}`}>
              <h3 className={`border-b px-4 py-3 font-tech text-[10px] uppercase tracking-[0.18em] ${style.border} ${style.wash} ${style.text}`}>
                {offer.name}
              </h3>
              <dl>
                {SHOP_GRADE_COMPARE.map((row) => (
                  <div
                    key={row.label}
                    className="flex items-start justify-between gap-4 border-b border-iron-line/60 px-4 py-2.5 last:border-b-0"
                  >
                    <dt className="text-sm text-bone">{row.label}</dt>
                    <dd className={`text-right text-sm ${cellTone(offer.id, row[offer.id])}`}>
                      {row[offer.id]}
                    </dd>
                  </div>
                ))}
              </dl>
            </article>
          );
        })}
      </div>
    </section>
  );
}

function cellTone(grade: ShopGradeId, value: string): string {
  if (value === "—") {
    return "text-steel";
  }
  return SHOP_GRADE_STYLE[grade].text;
}

export function BoutiqueShop() {
  return <BoutiqueCouronnes />;
}
