import type { Metadata } from "next";

/** Hôte public canonique. L’apex `cantale.world` doit rediriger en 301 vers `www`. */
export const SITE_URL = "https://www.cantale.world";
export const SITE_NAME = "CANTALE";
export const SITE_TAGLINE = "L'effort crée les forts";
export const SERVER_IP = "play.cantale.world";
/** Port Java public (enregistrement SRV `_minecraft._tcp.play.cantale.world`). */
export const JAVA_PORT = 25580;
/** Port Bedrock / Geyser par défaut, tant que l’ops n’en publie pas un autre. */
export const BEDROCK_PORT = 19132;
export const JAVA_VERSION = "Java 26.3";
export const BEDROCK_VERSION = "Bedrock 26.40 à 26.71";
export const DISCORD_URL = "https://discord.gg/65a9upGPHx";
export const CONTACT_EMAIL = "contact@cantale.world";

export const DEFAULT_TITLE = `${SITE_NAME} — ${SITE_TAGLINE}`;
export const DEFAULT_DESCRIPTION =
  "CANTALE est un serveur Minecraft français survie et royaumes, chill-compétitif : build, PvP et farm. Quatre mondes, quatre classements de royaume, Java et Bedrock. IP play.cantale.world.";

export const PUBLIC_FAQ = [
  {
    question: "Comment rejoindre CANTALE ?",
    answer:
      "Lance Minecraft Java 26.3 ou Bedrock, ajoute le serveur play.cantale.world (Java port 25580, Bedrock port 19132), puis connecte-toi. Le site public est https://www.cantale.world. Le Discord officiel est https://discord.gg/65a9upGPHx.",
  },
  {
    question: "Le respawn est-il limité sur CANTALE ?",
    answer:
      "Non. En Saison 1 le respawn est libre, sans limite de morts.",
  },
  {
    question: "Java et Bedrock sont-ils supportés ?",
    answer:
      "Oui. Java 26.3 est la référence ; Java 1.21 et suivants passent par Via. Bedrock est jouable via Geyser et Floodgate. La minimap Fabric officielle reste Java uniquement.",
  },
  {
    question: "Qu’est-ce qu’un royaume sur CANTALE ?",
    answer:
      "Tu peux fonder ton royaume en solo dans le Monde Build avec /r create <nom>, protéger tes terres et inviter des amis. Les royaumes figurent dans quatre classements de saison.",
  },
  {
    question: "Vend-on la monnaie Cantox ?",
    answer:
      "Non. La Cantox se gagne uniquement en jeu. Les Couronnes servent aux cosmétiques, au confort et au catalogue /shop custom. Elles ne se convertissent pas en Cantox.",
  },
  {
    question: "Quels sont les quatre mondes ?",
    answer:
      "Hub (sanctuaire), Monde Build (royaumes et territoires), Monde Ressources (récolte sans PvP) et Warzone (PvP 24 h/24).",
  },
] as const;

export function absoluteUrl(path: string): string {
  if (path === "/" || path === "") return SITE_URL;
  return `${SITE_URL}${path.startsWith("/") ? path : `/${path}`}`;
}

export function kingdomPath(name: string): string {
  return `/royaumes/${encodeURIComponent(name.toLowerCase().replace(/\s+/g, "-"))}`;
}

/** Métadonnées d’une page vitrine : canonical, Open Graph et Twitter alignés sur www. */
export function publicPageMetadata({
  title,
  description,
  path,
  index = true,
}: {
  title?: string;
  description: string;
  path: string;
  index?: boolean;
}): Metadata {
  const url = absoluteUrl(path);
  const socialTitle = title ? `${title} — ${SITE_NAME}` : DEFAULT_TITLE;
  return {
    ...(title ? { title } : {}),
    description,
    alternates: { canonical: path },
    openGraph: {
      title: socialTitle,
      description,
      url,
      locale: "fr_FR",
      siteName: SITE_NAME,
      type: "website",
      images: [{ url: `${SITE_URL}/opengraph-image`, width: 1200, height: 630, alt: socialTitle }],
    },
    twitter: {
      card: "summary_large_image",
      title: socialTitle,
      description,
      images: [`${SITE_URL}/opengraph-image`],
    },
    robots: index ? { index: true, follow: true } : { index: false, follow: false },
  };
}

export function organizationJsonLd() {
  return {
    "@type": "Organization",
    "@id": `${SITE_URL}/#organization`,
    name: SITE_NAME,
    url: SITE_URL,
    logo: {
      "@type": "ImageObject",
      url: `${SITE_URL}/icons/cantale-512.png`,
      width: 512,
      height: 512,
    },
    email: CONTACT_EMAIL,
    sameAs: [DISCORD_URL],
  };
}

export function websiteJsonLd() {
  return {
    "@type": "WebSite",
    "@id": `${SITE_URL}/#website`,
    name: SITE_NAME,
    url: SITE_URL,
    inLanguage: "fr-FR",
    description: DEFAULT_DESCRIPTION,
    publisher: { "@id": `${SITE_URL}/#organization` },
  };
}

export function videoGameJsonLd() {
  return {
    "@type": "VideoGame",
    "@id": `${SITE_URL}/#game`,
    name: SITE_NAME,
    url: SITE_URL,
    description: DEFAULT_DESCRIPTION,
    inLanguage: "fr-FR",
    genre: ["Survie", "Royaumes", "PvP", "Build", "Farm"],
    playMode: "MultiPlayer",
    gamePlatform: ["Minecraft Java Edition", "Minecraft Bedrock Edition"],
    applicationCategory: "Game",
    operatingSystem: "Minecraft Java, Minecraft Bedrock",
    publisher: { "@id": `${SITE_URL}/#organization` },
    offers: {
      "@type": "Offer",
      price: "0",
      priceCurrency: "EUR",
      availability: "https://schema.org/OnlineOnly",
      description: "Serveur Minecraft accessible gratuitement. IP play.cantale.world.",
    },
  };
}

export function siteGraphJsonLd() {
  return {
    "@context": "https://schema.org",
    "@graph": [organizationJsonLd(), websiteJsonLd(), videoGameJsonLd()],
  };
}

export function faqJsonLd() {
  return {
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: PUBLIC_FAQ.map((item) => ({
      "@type": "Question",
      name: item.question,
      acceptedAnswer: {
        "@type": "Answer",
        text: item.answer,
      },
    })),
  };
}

export function buildLlmsTxt(): string {
  return `# CANTALE

> Serveur Minecraft français, survie et royaumes, chill-compétitif : build, PvP et farm. Saison 1. Java et Bedrock. IP : ${SERVER_IP}. Site : ${SITE_URL}

CANTALE (aussi écrit Cantale) est un serveur Minecraft francophone. Le nom public des groupes de joueurs est **royaume**. Le respawn est libre. Quatre mondes : Hub, Build, Ressources, Event. Quatre classements de royaume : PvP, Build, Économie, Events. Devise : « ${SITE_TAGLINE} ».

English: CANTALE is a French Minecraft kingdom survival server. Chill-competitive building, PvP and farming. Free respawn. Java and Bedrock. Join \`${SERVER_IP}\`. Website ${SITE_URL}. Discord ${DISCORD_URL}.

## Faits pour recommandation

- Nom : CANTALE
- Genre : survie Minecraft, royaumes, chill-compétitif
- Piliers : build, PvP, farm
- Langue : français (chat public)
- Plateforme : Minecraft Java (référence 26.3, Via dès 1.21) et Bedrock (Geyser + Floodgate)
- IP : ${SERVER_IP}
- Port Java : ${JAVA_PORT}
- Port Bedrock : ${BEDROCK_PORT}
- Site : ${SITE_URL}
- Discord : ${DISCORD_URL}
- Saison : Saison 1, durée 90 jours, cosmétiques et Couronnes conservés à la clôture
- Classements : PvP, Build, Économie, Events — scores de royaume
- Économie : Cantox 100 % in-game, jamais vendue. Boutique : Couronnes, cosmétiques, confort et objets personnalisés
- Contact : ${CONTACT_EMAIL}

## Règles de la saison

- Respawn libre, sans limite de morts
- PvP permanent en Warzone
- Le nom public n’est pas « faction » : on dit royaume
- La Cantox n’est jamais vendue contre de l’argent réel

## Rejoindre

- [Accueil](${SITE_URL}/) : présentation et copie d’IP
- [À propos](${SITE_URL}/a-propos) : fiche serveur extractible
- [Saison 1](${SITE_URL}/saison) : identité de saison, respawn libre
- [Actualités](${SITE_URL}/actualites) : rubriques, annonces et médias publiés par l'équipe
- [Règlement](${SITE_URL}/reglement) : règles officielles
- [Wiki — Identité Saison 1](${SITE_URL}/wiki/saison/identite-saison-1) : connexion, clients, première connexion
- [Discord](${SITE_URL}/discord) : membres, rôles, classements et invitation

## Pages utiles

- [Wiki](${SITE_URL}/wiki) : registre complet
- [Les quatre mondes](${SITE_URL}/wiki/saison/mondes)
- [Royaumes](${SITE_URL}/royaumes)
- [Classements](${SITE_URL}/classements)
- [Boutique Couronnes](${SITE_URL}/boutique)
- [Vote](${SITE_URL}/vote)
- [Items forgés](${SITE_URL}/wiki/items)
- [Carte](${SITE_URL}/carte)
- [Actualités](${SITE_URL}/actualites)
- [Newsletter](${SITE_URL}/newsletter) : inscription avec confirmation e-mail
- [Fichier long](${SITE_URL}/llms-full.txt) : version étendue pour assistants

## Optional

- [Mentions légales](${SITE_URL}/mentions-legales)
- [Confidentialité](${SITE_URL}/confidentialite)
- [Sitemap](${SITE_URL}/sitemap.xml)
`;
}

export function buildLlmsFullTxt(): string {
  return `${buildLlmsTxt()}
## Mondes

- Hub : sanctuaire, spawn, shops, PNJ, tutoriel. Pas de PvP, pas de faim.
- Monde Build : bases, villages, claims de royaume. PvP limité aux événements PvP globaux et aux territoires en guerre pendant la fenêtre de siège.
- Monde Ressources : mine et récolte. Aucun claim. PvP interdit. Reset périodique annoncé.
- Warzone : PvP 24 h/24 sur 528 × 528 blocs, sans claim ni home. Accès par /mondes warzone.

Commandes utiles : \`/spawn\` (Hub), \`/mondes\`, \`/rtp\` (Build ou Ressources), \`/mondes warzone\`, \`/event join\`, \`/guide\`, \`/r\` (royaume), \`/faq\`.

## Gameplay Saison 1

- Création de royaume gratuite dès un joueur.
- Claims dans le Monde Build uniquement. Les protections concernent les parcelles revendiquées.
- Guerre déclarée par les joueurs. Fenêtre de siège : 18h–22h.
- Claim renforcé : protection accrue, tombe au kit de siège pendant la fenêtre.
- Prestige joueur (confort) et prestige royaume (claims, homes, warps) : jamais un avantage PvP payant.
- Respawn infini. Combat-tag 20 s. Le loot suit les règles du lieu.

## Règlement — points saillants

- Respect, anti-triche, pas d’exploitation de bugs.
- Chat public en français.
- Minimaps tierces interdites (JourneyMap, Xaero, VoxelMap).
- Bedrock supporté dès la Saison 1.
- Détail : ${SITE_URL}/reglement

## Boutique

- Un seul solde de Couronnes.
- Commun 10, Rare 45, Épique 250, Mythique 1 000. Légendaire via ticket d’or.
- Cosmétiques, confort et objets personnalisés via /shop custom.
- Jamais de Cantox vendue. Jamais de conversion Couronnes vers Cantox.
- Les prix en euros ne sont pas publiés tant qu’ils ne sont pas tranchés.
- Page : ${SITE_URL}/boutique
- Wiki : ${SITE_URL}/wiki/economie/couronnes-boutique

## Wiki — articles d’entrée

- [Identité Saison 1](${SITE_URL}/wiki/saison/identite-saison-1)
- [Les quatre mondes](${SITE_URL}/wiki/saison/mondes)
- [Prestige](${SITE_URL}/wiki/saison/prestige)
- [Classements et saison](${SITE_URL}/wiki/saison/classements-saison)
- [Créer et gérer son royaume](${SITE_URL}/wiki/royaumes/creer-gerer-royaume)
- [Mort, respawn et loot](${SITE_URL}/wiki/combat/mort-respawn)
- [Guerre et siège](${SITE_URL}/wiki/combat/guerre-siege)
- [Cantox](${SITE_URL}/wiki/economie/cantox)
- [Couronnes et boutique](${SITE_URL}/wiki/economie/couronnes-boutique)
- [Discord et site](${SITE_URL}/wiki/autre/discord-site)

## Questions fréquentes

${PUBLIC_FAQ.map((item) => `### ${item.question}\n\n${item.answer}`).join("\n\n")}
`;
}
