/**
 * Définitions partagées du recrutement — importées par le formulaire client
 * ET par la route API (validation serveur). Aucun import serveur ici.
 */

export type RoleFieldType = "text" | "textarea" | "url";

export type RoleField = {
  id: string;
  label: string;
  placeholder: string;
  type: RoleFieldType;
  required: boolean;
  maxLength: number;
};

export type RoleDefinition = {
  id: string;
  num: string;
  title: string;
  tagline: string;
  description: string;
  fields: RoleField[];
};

export const RECRUITMENT_ROLES: RoleDefinition[] = [
  {
    id: "moderation",
    num: "01",
    title: "Modération",
    tagline: "Modérer le chat et intervenir en jeu",
    description:
      "Tu réponds aux signalements, vérifies ce qui s’est passé et appliques le règlement. Quand tu prends une sanction, tu en expliques la raison.",
    fields: [
      {
        id: "disponibilites",
        label: "Disponibilités",
        placeholder: "Ex. semaine 18h–23h, week-end après-midi",
        type: "text",
        required: true,
        maxLength: 120,
      },
      {
        id: "fuseau",
        label: "Fuseau horaire",
        placeholder: "Ex. Europe/Paris (UTC+2)",
        type: "text",
        required: true,
        maxLength: 60,
      },
      {
        id: "experience_moderation",
        label: "Expérience en modération",
        placeholder: "Serveurs déjà modérés, outils utilisés, durée, taille des communautés…",
        type: "textarea",
        required: true,
        maxLength: 800,
      },
    ],
  },
  {
    id: "reseaux",
    num: "02",
    title: "Réseaux sociaux",
    tagline: "Publier les nouvelles du serveur",
    description:
      "Tu prépares les annonces et les vidéos courtes pour TikTok, Instagram, YouTube et X. Tu peux par exemple filmer un siège ou faire visiter une base.",
    fields: [
      {
        id: "reseaux_geres",
        label: "Réseaux que tu sais gérer",
        placeholder: "Ex. TikTok, Instagram Reels, YouTube Shorts…",
        type: "text",
        required: true,
        maxLength: 120,
      },
      {
        id: "stats",
        label: "Statistiques",
        placeholder: "Ex. 12k abonnés TikTok, 40k vues moyennes, compte géré pour…",
        type: "text",
        required: true,
        maxLength: 200,
      },
      {
        id: "exemples",
        label: "Contenus déjà produits",
        placeholder: "Liens vers tes vidéos, posts ou comptes gérés (un par ligne).",
        type: "textarea",
        required: true,
        maxLength: 800,
      },
    ],
  },
  {
    id: "graphisme",
    num: "03",
    title: "Graphisme",
    tagline: "Créer les visuels de Cantale",
    description:
      "Tu réalises les bannières, les miniatures et les logos du serveur. Tu travailles aussi sur les affiches des événements et l’habillage du site.",
    fields: [
      {
        id: "portfolio",
        label: "Portfolio",
        placeholder: "https://… (Behance, Drive, site perso)",
        type: "url",
        required: true,
        maxLength: 200,
      },
      {
        id: "outils",
        label: "Outils maîtrisés",
        placeholder: "Ex. Photoshop, Illustrator, Figma, After Effects…",
        type: "text",
        required: true,
        maxLength: 120,
      },
      {
        id: "specialite",
        label: "Spécialité",
        placeholder: "Ex. miniatures YouTube, logos, affiches d'event, UI…",
        type: "text",
        required: false,
        maxLength: 120,
      },
    ],
  },
  {
    id: "build3d",
    num: "04",
    title: "3D / Build",
    tagline: "Construire les décors et modéliser les objets",
    description:
      "Tu construis les zones de combat et les décors des événements. Si tu fais de la 3D, tu peux aussi créer des modèles pour les objets du serveur.",
    fields: [
      {
        id: "portfolio",
        label: "Portfolio",
        placeholder: "https://… (PlanetMinecraft, Drive, captures)",
        type: "url",
        required: true,
        maxLength: 200,
      },
      {
        id: "type_creations",
        label: "Ce que tu construis",
        placeholder: "Ex. builds organiques, modèles Blockbench, items 3D, hubs…",
        type: "text",
        required: true,
        maxLength: 120,
      },
      {
        id: "outils",
        label: "Outils",
        placeholder: "Ex. Blockbench, WorldEdit, Litematica, Axiom…",
        type: "text",
        required: false,
        maxLength: 120,
      },
    ],
  },
  {
    id: "developpement",
    num: "05",
    title: "Développement",
    tagline: "Développer le plugin, le site ou le bot",
    description:
      "Selon ce que tu connais le mieux, tu peux travailler sur le plugin Paper en Java, le site ou le bot Discord. En jeu, on développe notamment l’anti-triche et l’économie.",
    fields: [
      {
        id: "stack",
        label: "Stack technique",
        placeholder: "Ex. Java 25, Paper 26.3, TypeScript, Next.js, MySQL, Redis…",
        type: "text",
        required: true,
        maxLength: 200,
      },
      {
        id: "experience_dev",
        label: "Expérience",
        placeholder: "Ex. 3 ans de Java, plugins Paper publiés, contributions open source…",
        type: "text",
        required: true,
        maxLength: 200,
      },
      {
        id: "projets",
        label: "Projets & code public",
        placeholder: "Liens GitHub, plugins publiés, projets marquants (un par ligne).",
        type: "textarea",
        required: false,
        maxLength: 800,
      },
    ],
  },
  {
    id: "animation",
    num: "06",
    title: "Animation / Communauté",
    tagline: "Organiser des événements en jeu et sur Discord",
    description:
      "Tu prépares les tournois et les défis entre royaumes. Tu annonces les horaires sur Discord, expliques les règles aux joueurs et animes les parties.",
    fields: [
      {
        id: "idees_events",
        label: "Events que tu imaginerais sur Cantale",
        placeholder: "Décris deux ou trois formats d'events adaptés à un serveur survie et royaumes.",
        type: "textarea",
        required: true,
        maxLength: 800,
      },
      {
        id: "disponibilites",
        label: "Disponibilités",
        placeholder: "Ex. soirs de semaine, samedi après-midi…",
        type: "text",
        required: true,
        maxLength: 120,
      },
      {
        id: "experience_communaute",
        label: "Expérience communautaire",
        placeholder: "Communautés animées, events organisés, taille, fréquence…",
        type: "textarea",
        required: false,
        maxLength: 800,
      },
    ],
  },
];

export function getRoleById(id: string): RoleDefinition | undefined {
  return RECRUITMENT_ROLES.find((role) => role.id === id);
}

export const EXPERIENCE_LEVELS = [
  { id: "debutant", label: "Débutant", hint: "Je découvre, je veux apprendre" },
  { id: "intermediaire", label: "Intermédiaire", hint: "J'ai déjà contribué quelque part" },
  { id: "confirme", label: "Confirmé", hint: "J'ai tenu un rôle comparable" },
  { id: "expert", label: "Expert", hint: "J'ai dirigé ou formé d'autres membres" },
] as const;

export type ExperienceLevelId = (typeof EXPERIENCE_LEVELS)[number]["id"];

export function getExperienceLabel(id: string): string {
  return EXPERIENCE_LEVELS.find((level) => level.id === id)?.label ?? id;
}

export const MOTIVATION_MIN_LENGTH = 30;
export const MOTIVATION_MAX_LENGTH = 2000;
export const LINK_MAX_LENGTH = 200;
export const MINECRAFT_PSEUDO_PATTERN = /^[A-Za-z0-9_]{3,16}$/;
