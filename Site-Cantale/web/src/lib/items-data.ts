/**
 * Catalogue des items custom de CANTALE.
 *
 * Source de vérité : `src/main/java/fr/cantale/plugin/custom/CustomItemType.java`
 * (enum du plugin) + `CustomItemManager.java` (lores & enchantements),
 * `CantalameManager.java` (paliers), `CrateRewardTable.java` (obtentions).
 *
 * Choix de raretés — cohérents avec la puissance réelle en jeu :
 * - Cantalame = légendaire : épée évolutive unique, 100 éliminations au sommet.
 * - Armure du Garde = mythique : set netherite sur-enchanté + bonus d'attributs,
 *   distribué uniquement par le staff.
 * - Vie = mythique : fiche conservée, retirée du gameplay Saison 1.
 * - Netherite = mythique pour les familles d'outils (Efficacité X, 4 000 utilisations).
 * - Diamant = épique, Fer = rare pour les Pickantaxes / Multi-Cantools.
 * - Cantaxes = épiques (abattage d'un arbre entier en un coup), sauf la
 *   Netherite, mythique (sommet de la famille, caisse Mythique).
 * - Rune de Fortification = épique : fiche conservée, retirée du gameplay S1.
 *
 * Note : la Rune de Fortification est bien présente dans l'enum du plugin et
 * son listener est enregistré (CantalePlugin.java) — la ligne TODO.md
 * « suppression » correspond à l'ancienne version, remplacée par la refonte
 * « 1 rune = 1 chunk ». Les Statio-Lytras sont un consommable : clic droit,
 * 15 min de vol sur les terres de son royaume, très rare en Cadeau du Roi et vendu au shop Items custom.
 */

export type ItemCategory = "arme" | "outil" | "consommable" | "armure";

export type ItemRarity = "rare" | "epique" | "mythique" | "legendaire";

export type ItemVariant = {
  /** Nom exact en jeu (displayName du plugin). */
  name: string;
  note?: string;
};

export type ItemStat = {
  label: string;
  value: string;
};

export type CatalogItem = {
  slug: string;
  name: string;
  category: ItemCategory;
  rarity: ItemRarity;
  /** Résumé court affiché sur la carte. */
  tagline: string;
  /** Description complète, page détail. */
  description: string;
  stats: ItemStat[];
  /** Méthodes d'obtention Saison 1 (caisses, HDV, échanges, staff). */
  obtention: string[];
  variants: ItemVariant[];
  /** Zones de minage disponibles (1, 3, 5, 7) — pilote le visuel grille. */
  zones?: number[];
  /** Monogramme affiché quand il n'y a pas de grille de zone. */
  monogram: string;
};

export const CATEGORY_LABELS: Record<ItemCategory, string> = {
  arme: "Arme",
  outil: "Outil",
  consommable: "Consommable",
  armure: "Armure",
};

export const RARITY_LABELS: Record<ItemRarity, string> = {
  rare: "Rare",
  epique: "Épique",
  mythique: "Mythique",
  legendaire: "Légendaire",
};

/** Classes littérales — Tailwind doit les voir en clair pour les générer. */
export const RARITY_STYLES: Record<
  ItemRarity,
  { border: string; text: string; bg: string; chip: string }
> = {
  rare: {
    border: "border-rare",
    text: "text-rare",
    bg: "bg-rare",
    chip: "border-rare/50 text-rare",
  },
  epique: {
    border: "border-epique",
    text: "text-epique",
    bg: "bg-epique",
    chip: "border-epique/50 text-epique",
  },
  mythique: {
    border: "border-mythique",
    text: "text-mythique",
    bg: "bg-mythique",
    chip: "border-mythique/50 text-mythique",
  },
  legendaire: {
    border: "border-legendaire",
    text: "text-legendaire",
    bg: "bg-legendaire",
    chip: "border-legendaire/50 text-legendaire",
  },
};

export const ITEMS: CatalogItem[] = [
  {
    slug: "pickantaxe-fer",
    name: "Pickantaxe Fer",
    category: "outil",
    rarity: "rare",
    tagline: "Mine jusqu’à 49 blocs par coup.",
    description:
      "La taille de la zone dépend du modèle. La Pickantaxe 1×1 casse un seul bloc. La 3×3 creuse un passage de trois blocs de large et de haut quand tu vises un mur. Chaque coup coûte une utilisation.",
    stats: [
      { label: "Zone de minage", value: "1×1, 3×3, 5×5 ou 7×7 selon la variante" },
      { label: "Enchantement fixe", value: "Efficacité V" },
      { label: "Utilisations", value: "1 000" },
      { label: "Craft", value: "Non-craftable" },
    ],
    obtention: [
      "Caisse Trésor Public (Rare) — variante 1×1, récompense « Pic du Mineur »",
      "Ticket Légendaire — item au choix via ticket Discord",
    ],
    variants: [
      { name: "Pickantaxe Fer 1x1", note: "Un bloc par coup" },
      { name: "Pickantaxe Fer 3x3", note: "9 blocs par coup" },
      { name: "Pickantaxe Fer 5x5", note: "25 blocs par coup" },
      { name: "Pickantaxe Fer 7x7", note: "49 blocs par coup" },
    ],
    zones: [1, 3, 5, 7],
    monogram: "PF",
  },
  {
    slug: "pickantaxe-diamant",
    name: "Pickantaxe Diamant",
    category: "outil",
    rarity: "epique",
    tagline: "La Pickantaxe en diamant permet de miner 2 000 fois.",
    description:
      "Tu peux acheter le modèle 3×3 avec /shop custom. Pour creuser un tunnel, vise le bloc du milieu. Tu dépenses une seule utilisation pour les neuf blocs.",
    stats: [
      { label: "Zone de minage", value: "1×1, 3×3, 5×5 ou 7×7 selon la variante" },
      { label: "Enchantement fixe", value: "Efficacité VII" },
      { label: "Utilisations", value: "2 000" },
      { label: "Craft", value: "Non-craftable" },
    ],
    obtention: [
      "Diamant 3×3 pour 250 Couronnes avec /shop custom",
      "Caisse Médaille du Tournoi (Épique) — variante 1×1, récompense « Pic de Maître »",
      "Caisse Pièce Mythique (Mythique) — variante 3×3, récompense « Vœu de Puissance »",
      "Ticket Légendaire — item au choix via ticket Discord",
    ],
    variants: [
      { name: "Pickantaxe Diamant 1x1", note: "Un seul bloc" },
      { name: "Pickantaxe Diamant 3x3", note: "9 blocs par coup" },
      { name: "Pickantaxe Diamant 5x5", note: "25 blocs par coup" },
      { name: "Pickantaxe Diamant 7x7", note: "49 blocs par coup" },
    ],
    zones: [1, 3, 5, 7],
    monogram: "PD",
  },
  {
    slug: "pickantaxe-netherite",
    name: "Pickantaxe Netherite",
    category: "outil",
    rarity: "mythique",
    tagline: "La Pickantaxe en netherite a 4 000 utilisations.",
    description:
      "Avec le modèle 7×7, tu peux retirer jusqu’à 49 blocs en un coup. Chaque coup coûte une utilisation, quelle que soit la taille de la zone. La pioche se casse au dernier coup.",
    stats: [
      { label: "Zone de minage", value: "1×1, 3×3, 5×5 ou 7×7 selon la variante" },
      { label: "Enchantement fixe", value: "Efficacité X" },
      { label: "Utilisations", value: "4 000" },
      { label: "Craft", value: "Non-craftable" },
    ],
    obtention: [
      "Netherite 3×3 pour 800 Couronnes avec /shop custom",
      "Caisse Pièce Mythique (Mythique) — variante 5×5, récompense « Vœu Suprême »",
      "Ticket Légendaire — item au choix via ticket Discord",
    ],
    variants: [
      { name: "Pickantaxe Netherite 1x1", note: "Un seul bloc" },
      { name: "Pickantaxe Netherite 3x3", note: "9 blocs par coup" },
      { name: "Pickantaxe Netherite 5x5", note: "25 blocs par coup" },
      { name: "Pickantaxe Netherite 7x7", note: "49 blocs par coup" },
    ],
    zones: [1, 3, 5, 7],
    monogram: "PN",
  },
  {
    slug: "cantaxe-fer",
    name: "Cantaxe Fer",
    category: "outil",
    rarity: "epique",
    tagline: "Coupe un arbre entier en cassant une bûche.",
    description:
      "Vise le bas du tronc et casse une bûche. La Cantaxe coupe le reste de l’arbre pour une seule utilisation.",
    stats: [
      { label: "Abattage", value: "Un arbre entier en un coup" },
      { label: "Enchantement fixe", value: "Efficacité V" },
      { label: "Utilisations", value: "1 000" },
    ],
    obtention: [
      "45 Couronnes avec /shop custom",
      "Caisse Trésor Public (Rare) — récompense « Bénédiction Rare »",
      "Caisse Médaille du Tournoi (Épique) — récompense « Mérite du Combattant »",
    ],
    variants: [{ name: "Cantaxe Fer" }],
    monogram: "CF",
  },
  {
    slug: "cantaxe-diamant",
    name: "Cantaxe Diamant",
    category: "outil",
    rarity: "epique",
    tagline: "Coupe jusqu’à 2 000 arbres avec une seule hache.",
    description:
      "La Cantaxe en diamant coupe tout le tronc dès que tu casses une bûche. Chaque arbre compte pour une utilisation.",
    stats: [
      { label: "Abattage", value: "Un arbre entier en un coup" },
      { label: "Enchantement fixe", value: "Efficacité VII" },
      { label: "Utilisations", value: "2 000" },
    ],
    obtention: [
      "250 Couronnes avec /shop custom",
      "Caisse Médaille du Tournoi (Épique) — récompense « Bénédiction Épique »",
      "Caisse Pièce Mythique (Mythique) — récompense « Vœu de Vol »",
    ],
    variants: [{ name: "Cantaxe Diamant" }],
    monogram: "CD",
  },
  {
    slug: "cantaxe-netherite",
    name: "Cantaxe Netherite",
    category: "outil",
    rarity: "mythique",
    tagline: "La Cantaxe en netherite peut abattre jusqu’à 4 000 arbres.",
    description:
      "Casse une bûche du tronc pour abattre l’arbre. Une seule utilisation suffit pour couper plusieurs bûches reliées entre elles.",
    stats: [
      { label: "Abattage", value: "Un arbre entier en un coup" },
      { label: "Enchantement fixe", value: "Efficacité X" },
      { label: "Utilisations", value: "4 000" },
    ],
    obtention: [
      "800 Couronnes avec /shop custom",
      "Caisse Pièce Mythique (Mythique) — récompense « Vœu Légendaire »",
      "Ticket Légendaire — item au choix via ticket Discord",
    ],
    variants: [{ name: "Cantaxe Netherite" }],
    monogram: "CN",
  },
  {
    slug: "multi-cantool-fer",
    name: "Multi-Cantool Fer",
    category: "outil",
    rarity: "rare",
    tagline: "Cet outil change de fonction selon le bloc que tu vises.",
    description:
      "Le Multi-Cantool utilise la pioche pour la pierre, la hache pour le bois, la pelle pour la terre et les cisailles pour la laine et les feuilles.",
    stats: [
      { label: "Outils réunis", value: "Pioche + Hache + Pelle + Cisailles" },
      { label: "Minage", value: "Un bloc par coup" },
      { label: "Enchantement fixe", value: "Efficacité V" },
      { label: "Utilisations", value: "1 000" },
    ],
    obtention: [
      "Caisse Cadeau du Roi (Vote) — variante 1×1, récompense « Coffre de Lames »",
      "Caisse Trésor Public (Rare) — variante 1×1",
    ],
    variants: [
      { name: "Multi-Cantool Fer 1x1", note: "Un bloc par coup" },
      { name: "Multi-Cantool Fer", note: "Un bloc par coup" },
    ],
    zones: [1],
    monogram: "MF",
  },
  {
    slug: "multi-cantool-diamant",
    name: "Multi-Cantool Diamant",
    category: "outil",
    rarity: "epique",
    tagline: "Un seul emplacement pour ta pioche, ta hache, ta pelle et tes cisailles.",
    description:
      "Tu peux passer de la pierre à la terre ou au bois en gardant le Multi-Cantool en main. La version en diamant permet de casser 2 000 blocs.",
    stats: [
      { label: "Outils réunis", value: "Pioche + Hache + Pelle + Cisailles" },
      { label: "Minage", value: "Un bloc par coup" },
      { label: "Enchantement fixe", value: "Efficacité VII" },
      { label: "Utilisations", value: "2 000" },
    ],
    obtention: [
      "250 Couronnes avec /shop custom",
      "Caisse Trésor Public (Rare) — récompense « Légende Rapprochée »",
      "Caisse Médaille du Tournoi (Épique) — récompense « Multi-Outil Épique »",
    ],
    variants: [
      { name: "Multi-Cantool Diamant 1x1", note: "Un bloc par coup" },
      { name: "Multi-Cantool Diamant", note: "Un bloc par coup" },
    ],
    zones: [1],
    monogram: "MD",
  },
  {
    slug: "multi-cantool-netherite",
    name: "Multi-Cantool Netherite",
    category: "outil",
    rarity: "mythique",
    tagline: "Le Multi-Cantool en netherite peut casser 4 000 blocs.",
    description:
      "L’outil choisit automatiquement entre pioche, hache, pelle et cisailles. Il casse un bloc à la fois et se brise au bout de 4 000 utilisations.",
    stats: [
      { label: "Outils réunis", value: "Pioche + Hache + Pelle + Cisailles" },
      { label: "Minage", value: "Un bloc par coup" },
      { label: "Enchantement fixe", value: "Efficacité X" },
      { label: "Utilisations", value: "4 000" },
    ],
    obtention: [
      "800 Couronnes avec /shop custom",
      "Caisse Médaille du Tournoi (Épique) — récompense « Victoire Épique »",
      "Caisse Pièce Mythique (Mythique) — récompenses « Vœu de Vol » et « Vœu Suprême »",
      "Ticket Légendaire — item au choix via ticket Discord",
    ],
    variants: [
      { name: "Multi-Cantool Netherite 1x1", note: "Un bloc par coup" },
      { name: "Multi-Cantool Netherite", note: "Un bloc par coup" },
    ],
    zones: [1],
    monogram: "MN",
  },
  {
    slug: "cantalame",
    name: "Cantalame",
    category: "arme",
    rarity: "legendaire",
    tagline: "Ton épée gagne des enchantements au fil des éliminations.",
    description:
      "La Cantalame atteint son dernier palier à 100 éliminations. Chaque épée compte jusqu’à trois éliminations du même adversaire par jour. Tu ne peux pas t’en servir pendant les événements.",
    stats: [
      { label: "Progression", value: "100 éliminations, 3 par adversaire et par jour" },
      { label: "5 kills", value: "Tranchant I" },
      { label: "25 kills", value: "Tranchant V · Pillage III · Aura de feu I" },
      { label: "75 kills", value: "Tranchant X · Recul II" },
      { label: "100 kills", value: "Tranchant X · Pillage V · Aura de feu III · Balayage X · Solidité X" },
      { label: "Trophée", value: "La tête du vaincu est déposée au sol" },
      { label: "Craft", value: "Non-craftable" },
      { label: "Enchantements", value: "Se débloquent avec les éliminations" },
    ],
    obtention: [
      "Toutes les caisses — de 0,5 % (Cadeau du Roi) aux récompenses majeures des caisses Épique et Mythique",
      "Shop Items custom — 1 000 Couronnes (`/shop custom`)",
      "Ticket Légendaire — item au choix via ticket Discord",
    ],
    variants: [{ name: "Cantalame", note: "Épée en netherite évolutive" }],
    monogram: "CL",
  },
  {
    slug: "statio-lytras",
    name: "Statio-Lytras",
    category: "consommable",
    rarity: "epique",
    tagline: "Vole pendant 15 minutes sur les terres de ton royaume.",
    description:
      "Fais un clic droit pour activer le vol. Chaque Statio-Lytras ajoute 15 minutes au temps qu’il te reste. Le vol se coupe si tu entres en combat ou si tu quittes les terres de ton royaume.",
    stats: [
      { label: "Durée", value: "15 minutes, cumulables" },
      { label: "Usage", value: "Clic droit, consommable" },
      { label: "Équipement", value: "Impossible dans le slot plastron" },
      { label: "Combat", value: "Vol coupé tant que le tag combat est actif" },
    ],
    obtention: [
      "Caisse Cadeau du Roi (Vote) — très rare, récompense « Souffle Royal »",
      "Shop Items custom — 250 Couronnes (`/shop custom`)",
    ],
    variants: [{ name: "Statio-Lytras", note: "Consommable de vol" }],
    monogram: "SL",
  },
  {
    slug: "vie",
    name: "Vie",
    category: "consommable",
    rarity: "mythique",
    tagline: "Ce totem a été retiré en saison 1.",
    description:
      "Le totem te rendait une vie. Depuis la saison 1, tu peux réapparaître autant de fois que tu veux.",
    stats: [
      { label: "Statut S1", value: "Retiré du gameplay" },
      { label: "Effet historique", value: "+1 vie au clic-droit (3 maximum)" },
      { label: "Consommation", value: "Disparaît après usage" },
      { label: "Craft", value: "Non-craftable" },
    ],
    obtention: [
      "Plus obtenable en Saison 1",
      "Historique : grades mensuels et certaines caisses",
    ],
    variants: [{ name: "Vie", note: "Totem consommable" }],
    monogram: "VI",
  },
  {
    slug: "rune-de-fortification",
    name: "Rune de Fortification",
    category: "consommable",
    rarity: "epique",
    tagline: "Cette rune a été retirée en saison 1.",
    description:
      "La rune servait à fortifier un chunk. En saison 1, tu peux renforcer tes claims et protéger le patrimoine de ton royaume.",
    stats: [
      { label: "Effet", value: "Fortifie un chunk entier d'un claim" },
      { label: "Protection", value: "Casse réservée aux membres, aucune explosion" },
      { label: "Coût", value: "50 Cantox / jour / chunk fortifié" },
      { label: "Récupération", value: "Sneak + clic-droit rend la rune" },
      { label: "Craft", value: "Non-craftable" },
    ],
    obtention: ["Distribuée par le staff lors d'événements"],
    variants: [{ name: "Rune de Fortification", note: "1 rune = 1 chunk fortifié" }],
    monogram: "RF",
  },
  {
    slug: "armure-du-garde",
    name: "Armure du Garde",
    category: "armure",
    rarity: "mythique",
    tagline: "Chaque pièce augmente ta vie, ta vitesse et la hauteur de tes sauts.",
    description:
      "Tu profites du bonus dès que tu portes une pièce de l’armure. Avec les quatre pièces, tu gagnes 6 cœurs, tu cours 30 % plus vite et tu sautes 25 % plus haut.",
    stats: [
      { label: "Enchantements", value: "Protection IX · Épines V · Solidité X · Raccommodage" },
      { label: "Casque", value: "Respiration III · Affinité aquatique" },
      { label: "Jambières", value: "Pas furtifs III" },
      { label: "Bottes", value: "Chute amortie IV · Depth Strider III · Soul Speed III" },
      { label: "Bonus par pièce", value: "+1,5 cœur · +7,5 % vitesse · +6,25 % saut" },
      { label: "Set complet", value: "+6 cœurs · +30 % vitesse · +25 % saut" },
      { label: "Craft", value: "Non-craftable" },
    ],
    obtention: ["Distribuée par le staff lors d'événements"],
    variants: [
      { name: "Casque du Garde" },
      { name: "Plastron du Garde" },
      { name: "Jambières du Garde" },
      { name: "Bottes du Garde" },
    ],
    monogram: "AG",
  },
];

/** Items retirés du gameplay S1 — fiches conservées, hors vitrine. */
export const DEPRECATED_ITEM_SLUGS = ["vie", "rune-de-fortification"] as const;

export const PUBLIC_ITEMS: CatalogItem[] = ITEMS.filter(
  (item) => !DEPRECATED_ITEM_SLUGS.includes(item.slug as (typeof DEPRECATED_ITEM_SLUGS)[number]),
);

export function getItemBySlug(slug: string): CatalogItem | undefined {
  return ITEMS.find((item) => item.slug === slug);
}

export function isDeprecatedItem(slug: string): boolean {
  return (DEPRECATED_ITEM_SLUGS as readonly string[]).includes(slug);
}
