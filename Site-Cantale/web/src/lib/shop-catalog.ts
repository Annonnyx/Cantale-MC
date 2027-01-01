/**
 * Catalogue boutique Saison 1.
 *
 * Couronnes : cosmétiques et confort. Jamais de Cantox. Jamais d'avantage PvP.
 * Abonnements euros : prix affichés, paiement bientôt.
 */

export type CouronneRarity = "commun" | "rare" | "epique" | "mythique" | "legendaire";

export type CouronneItem = {
  id: string;
  name: string;
  tagline: string;
  rarity: CouronneRarity;
  priceCouronnes: number | null;
  kind: "cosmetique" | "qol" | "pass";
};

export type ShopGradeId = "aventurier" | "vip" | "goat";

export type ShopSubscription = {
  id: ShopGradeId;
  name: string;
  priceEuro: string;
  pitch: string;
  perks: readonly string[];
  featured?: boolean;
};

/** Code couleur boutique : Aventurier bleu, VIP rouge, GOAT doré. */
export const SHOP_GRADE_STYLE: Record<
  ShopGradeId,
  { border: string; text: string; bar: string; wash: string }
> = {
  aventurier: {
    border: "border-rare",
    text: "text-rare",
    bar: "bg-rare",
    wash: "bg-rare/10",
  },
  vip: {
    border: "border-ember",
    text: "text-ember-glow",
    bar: "bg-ember",
    wash: "bg-ember/10",
  },
  goat: {
    border: "border-gold",
    text: "text-gold",
    bar: "bg-gold",
    wash: "bg-gold/10",
  },
};

export type ShopCompareRow = {
  label: string;
  aventurier: string;
  vip: string;
  goat: string;
};

/** Tableau comparatif aligné sur SubscriptionRules / AfkListener. */
export const SHOP_GRADE_COMPARE: readonly ShopCompareRow[] = [
  { label: "Prix", aventurier: "2,99 € / mois", vip: "5,99 € / mois", goat: "13,99 € / mois" },
  { label: "Enderchest", aventurier: "45 slots", vip: "45 slots", goat: "45 slots" },
  { label: "Coffres privés", aventurier: "1 × 45", vip: "2 × 45", goat: "3 × 45" },
  { label: "HDV", aventurier: "+2 types", vip: "+5 types", goat: "+10 types" },
  { label: "Roulette / semaine", aventurier: "2 lancers", vip: "4 lancers", goat: "6 lancers" },
  { label: "Couronnes / semaine", aventurier: "10", vip: "30", goat: "50" },
  { label: "Préfixe chat", aventurier: "Aventurier", vip: "VIP", goat: "GOAT" },
  { label: "Priorité file", aventurier: "+", vip: "++", goat: "+++" },
  { label: "TP hors combat", aventurier: "Instantané", vip: "Instantané", goat: "Instantané" },
  { label: "Homes", aventurier: "5", vip: "8", goat: "13" },
  { label: "/feed", aventurier: "8 min", vip: "5 min", goat: "3 min" },
  { label: "AFK", aventurier: "15 min", vip: "30 min", goat: "60 min" },
  { label: "/hat et /workbench", aventurier: "—", vip: "Oui", goat: "Oui" },
  { label: "Rôle Discord", aventurier: "—", vip: "VIP", goat: "GOAT" },
  { label: "Vol dans tes claims", aventurier: "—", vip: "—", goat: "Oui" },
  { label: "Aura cosmétique", aventurier: "—", vip: "—", goat: "Légère" },
];

export const RARITY_COURONNES: Record<Exclude<CouronneRarity, "legendaire">, number> = {
  commun: 10,
  rare: 45,
  epique: 250,
  mythique: 1000,
};

export const RARITY_LABELS_COURONNES: Record<CouronneRarity, string> = {
  commun: "Commun",
  rare: "Rare",
  epique: "Épique",
  mythique: "Mythique",
  legendaire: "Légendaire",
};

export const SHOP_SUBSCRIPTIONS: readonly ShopSubscription[] = [
  {
    id: "aventurier",
    name: "Aventurier",
    priceEuro: "2,99 €",
    pitch: "Tu peux enregistrer 5 homes et te téléporter instantanément hors combat.",
    perks: [
      "EC et PC 45 slots",
      "+1 lancer roulette / semaine",
      "10 Couronnes / semaine",
      "Préfixe chat, priorité file, HDV +2 types",
      "TP instantané hors combat, 5 homes, /feed 8 min",
    ],
  },
  {
    id: "vip",
    name: "VIP",
    priceEuro: "5,99 €",
    pitch: "Tu passes à 8 homes et tu débloques un deuxième coffre personnel.",
    featured: true,
    perks: [
      "Tout Aventurier, 2e PC 45 slots, 8 homes",
      "+3 lancers roulette / semaine",
      "30 Couronnes / semaine",
      "HDV +5 types, priorité ++, /hat, /workbench",
      "Préfixe VIP et rôle Discord",
    ],
  },
  {
    id: "goat",
    name: "GOAT",
    priceEuro: "13,99 €",
    pitch: "Tu peux voler sur les terres de ton royaume et enregistrer 13 homes.",
    perks: [
      "Tout VIP, 3 PC, 13 homes",
      "+5 lancers roulette / semaine",
      "50 Couronnes / semaine",
      "HDV +10 types, priorité +++",
      "Vol dans les claims de ton royaume",
      "Préfixe GOAT, rôle Discord, aura cosmétique",
    ],
  },
];

export type CustomShopItem = {
  id: string;
  name: string;
  tagline: string;
  priceLabel: string;
};

/** Catégorie shop Items custom : Couronnes, sauf slots Cantox / banque. */
export const CUSTOM_SHOP_CATALOG: readonly CustomShopItem[] = [
  {
    id: "home-slot",
    name: "Slot de home perso",
    tagline: "Une fois au prestige maximum, tu peux ajouter un home personnel.",
    priceLabel: "1 000 000 Cantox",
  },
  {
    id: "cadeau-roi",
    name: "Cadeau du Roi",
    tagline: "Caisse de vote.",
    priceLabel: "25 Couronnes",
  },
  {
    id: "key-rare",
    name: "Clef rare",
    tagline: "Trésor Public.",
    priceLabel: "80 Couronnes",
  },
  {
    id: "key-epic",
    name: "Clef épique",
    tagline: "Médaille du Tournoi.",
    priceLabel: "250 Couronnes",
  },
  {
    id: "key-mythic",
    name: "Clef mythique",
    tagline: "Pièce Mythique.",
    priceLabel: "1 000 Couronnes",
  },
  {
    id: "cantaxe",
    name: "Cantaxe",
    tagline: "Coupe tout le tronc en un coup. Disponible en fer, en diamant et en netherite.",
    priceLabel: "45 / 250 / 800 Couronnes",
  },
  {
    id: "pickantaxe",
    name: "Pickantaxe",
    tagline: "Mine une zone de 3×3 blocs. Disponible en diamant et en netherite.",
    priceLabel: "250 / 800 Couronnes",
  },
  {
    id: "multicantool",
    name: "Multi-Cantool",
    tagline: "Change d’outil selon le bloc visé. Disponible en diamant et en netherite.",
    priceLabel: "250 / 800 Couronnes",
  },
  {
    id: "cantalame",
    name: "Cantalame",
    tagline: "L’épée gagne des enchantements à mesure que tu élimines des joueurs.",
    priceLabel: "1 000 Couronnes",
  },
  {
    id: "statio",
    name: "Statio-Lytras",
    tagline: "Chaque utilisation te donne 15 minutes de vol sur les terres de ton royaume.",
    priceLabel: "250 Couronnes",
  },
  {
    id: "kingdom-slots",
    name: "Slots de royaume",
    tagline: "Au prestige maximum du royaume, les officiers et leurs supérieurs peuvent utiliser la banque pour ajouter un home, un /rw ou un /rshop.",
    priceLabel: "1 000 000 Cantox banque",
  },
];

export const COURONNE_CATALOG: readonly CouronneItem[] = [
  {
    id: "titre-recrue",
    name: "Titre Recrue",
    tagline: "Un titre cosmétique au-dessus du pseudo.",
    rarity: "commun",
    priceCouronnes: 10,
    kind: "cosmetique",
  },
  {
    id: "tag-braise",
    name: "Tag Braise",
    tagline: "Tag de chat cosmétique, sans avantage de jeu.",
    rarity: "rare",
    priceCouronnes: 45,
    kind: "cosmetique",
  },
  {
    id: "aura-forge",
    name: "Aura de forge",
    tagline: "Aura cosmétique visible autour du personnage.",
    rarity: "epique",
    priceCouronnes: 250,
    kind: "cosmetique",
  },
  {
    id: "cape-saison",
    name: "Cape de saison",
    tagline: "Cape cosmétique. Conservée au soft reset.",
    rarity: "mythique",
    priceCouronnes: 1000,
    kind: "cosmetique",
  },
  {
    id: "relique-legendaire",
    name: "Relique de couronne",
    tagline: "Cosmétique Légendaire — demande de ticket d'or, pas d'achat en Couronnes.",
    rarity: "legendaire",
    priceCouronnes: null,
    kind: "cosmetique",
  },
];

export const SHOP_MAX_LINES = 16;
export const SHOP_MAX_QUANTITY_PER_LINE = 99;

export function findShopEntry(id: string): CouronneItem | undefined {
  return COURONNE_CATALOG.find((entry) => entry.id === id);
}

export function formatCouronnes(value: number): string {
  return `${new Intl.NumberFormat("fr-FR").format(value)} Couronnes`;
}

export function formatEuroMonth(price: string): string {
  return `${price} / mois`;
}
