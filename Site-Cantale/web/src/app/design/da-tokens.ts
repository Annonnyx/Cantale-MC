/** Échelle Fibonacci utilisée par les exemples DA (px). */
export const FIBONACCI_SCALE = [3, 5, 8, 13, 21, 34, 55, 89, 144] as const;

export type DaId =
  | "registre"
  | "forge"
  | "banniere"
  | "veille"
  | "oriflamme"
  | "gazette"
  | "mondes";

export type DaFamily = "legacy" | "oriflamme" | "gazette" | "mondes";

export type DaPalette = {
  bg: string;
  bgDeep: string;
  surface: string;
  surfaceRaised: string;
  line: string;
  accent: string;
  accentSoft: string;
  metal: string;
  muted: string;
  fg: string;
  ink: string;
};

export type DaExample = {
  id: DaId;
  name: string;
  kicker: string;
  intent: string;
  radius: string;
  shadow: string;
  family: DaFamily;
  palette: DaPalette;
};

export const DA_EXAMPLES: DaExample[] = [
  {
    id: "registre",
    name: "Le Registre",
    kicker: "DA actuelle, affinée",
    intent:
      "Sombre et chaud. Tampons, plaques, braise. C’est la charte live du site, recalée sur Fibonacci.",
    radius: "0px",
    shadow: "3px 5px 0 0 rgba(0,0,0,0.78)",
    family: "legacy",
    palette: {
      bg: "#15130f",
      bgDeep: "#0e0c09",
      surface: "#221e19",
      surfaceRaised: "#2c2721",
      line: "#3a342c",
      accent: "#c6491f",
      accentSoft: "#e8703c",
      metal: "#d9a441",
      muted: "#8d877a",
      fg: "#eee7d8",
      ink: "#15130f",
    },
  },
  {
    id: "forge",
    name: "La Forge",
    kicker: "Plus industrielle",
    intent:
      "Charbon, cuivre, plaques épaisses. Les CTA pèsent plus, les filets sont plus larges, l’or reste rare.",
    radius: "0px",
    shadow: "5px 8px 0 0 rgba(0,0,0,0.85)",
    family: "legacy",
    palette: {
      bg: "#1a120e",
      bgDeep: "#100b09",
      surface: "#2a1c16",
      surfaceRaised: "#3a261c",
      line: "#5a3a2c",
      accent: "#e24a1a",
      accentSoft: "#f0783c",
      metal: "#d4a05a",
      muted: "#a89080",
      fg: "#f3ead8",
      ink: "#1a120e",
    },
  },
  {
    id: "banniere",
    name: "La Bannière",
    kicker: "Héraldique, vélin",
    intent:
      "Fond d’encre, panneaux de vélin, oriflamme et or. Les cartes deviennent des feuillets, pas des tuiles identiques.",
    radius: "2px",
    shadow: "0 0 0 1px rgba(28,24,18,0.18)",
    family: "legacy",
    palette: {
      bg: "#12110e",
      bgDeep: "#0b0a08",
      surface: "#e8dcc4",
      surfaceRaised: "#f3ead6",
      line: "#c4b496",
      accent: "#b42318",
      accentSoft: "#d44532",
      metal: "#c9a227",
      muted: "#6b5e4a",
      fg: "#1c1812",
      ink: "#1c1812",
    },
  },
  {
    id: "veille",
    name: "La Veille",
    kicker: "Éditoriale, bronze",
    intent:
      "Nuit mate, bronze oxydé, filets fins. Plus d’air, moins d’ornement. Le mot CANTALE reste le seul geste fort.",
    radius: "0px",
    shadow: "none",
    family: "legacy",
    palette: {
      bg: "#0c0d0c",
      bgDeep: "#080908",
      surface: "#171916",
      surfaceRaised: "#1f221e",
      line: "#2c312c",
      accent: "#c45c26",
      accentSoft: "#d9844a",
      metal: "#a67c52",
      muted: "#9a9386",
      fg: "#e6dfd0",
      ink: "#0c0d0c",
    },
  },
  {
    id: "oriflamme",
    name: "L’Oriflamme",
    kicker: "Bannière poussée — toile, cire, hampe",
    intent:
      "Champ d’encre, panneaux d’encre relevée, oriflamme en bande, sceaux de cire. Les cartes ont une queue d’aronde, pas une plaque. Le vélin reste pour un mode clair.",
    radius: "0px",
    shadow: "0 13px 0 -8px rgba(158,27,20,0.55)",
    family: "oriflamme",
    palette: {
      bg: "#0a0908",
      bgDeep: "#070605",
      surface: "#161310",
      surfaceRaised: "#1f1a15",
      line: "#cbb892",
      accent: "#9e1b14",
      accentSoft: "#e07058",
      metal: "#d4af37",
      muted: "#cbb892",
      fg: "#f7efdc",
      ink: "#1a140e",
    },
  },
  {
    id: "gazette",
    name: "La Gazette",
    kicker: "Veille poussée — une de journal",
    intent:
      "Plus d’air, plus d’éditorial. Masthead, colonnes, filets d’un pixel, presque pas de cartes. Le bronze n’est qu’un trait.",
    radius: "0px",
    shadow: "none",
    family: "gazette",
    palette: {
      bg: "#10110f",
      bgDeep: "#0b0c0a",
      surface: "#141613",
      surfaceRaised: "#1a1c18",
      line: "#3a3d36",
      accent: "#b56a32",
      accentSoft: "#d08a4e",
      metal: "#8a6a45",
      muted: "#a39c8e",
      fg: "#ece6d8",
      ink: "#10110f",
    },
  },
  {
    id: "mondes",
    name: "Les Quatre Mondes",
    kicker: "Option plus libre — table de claims",
    intent:
      "Carte de saison : grille de claims, quatre teintes de monde (sanctuaire, citadelles, ressources, warzone). Pas de violet, pas de crème terracotta générique.",
    radius: "0px",
    shadow: "inset 0 0 0 1px rgba(201,162,39,0.28)",
    family: "mondes",
    palette: {
      bg: "#0d1210",
      bgDeep: "#090d0b",
      surface: "#151c18",
      surfaceRaised: "#1c2620",
      line: "#2d3a32",
      accent: "#b42318",
      accentSoft: "#d44532",
      metal: "#c9a227",
      muted: "#8b978c",
      fg: "#e4eadf",
      ink: "#0d1210",
    },
  },
];

/** Teintes des quatre mondes S1 — uniquement pour la planche Les Quatre Mondes. */
export const WORLD_TONES = {
  hub: "#c9a227",
  factions: "#b42318",
  resources: "#6b7f4a",
  warzone: "#c45c26",
} as const;
