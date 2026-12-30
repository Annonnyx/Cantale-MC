/**
 * Contenu du wiki CANTALE — source de vérité typée.
 * Aligné sur le cahier des charges Saison 1 (docs/CAHIER_DES_CHARGES_REFONTE.md v1.1),
 * pas sur le plugin live actuel. Les pages du wiki rendent ces données de façon générique.
 */

export interface WikiCommand {
  /** Syntaxe exacte, ex. "/r create <nom>" */
  syntax: string;
  description: string;
  /** Alias, permission, cooldown… affiché en label technique. */
  note?: string;
}

export interface WikiTable {
  /** Légende courte au-dessus du tableau. */
  caption?: string;
  headers: string[];
  rows: string[][];
}

export interface WikiSection {
  /** Ancre unique dans l'article (sommaire). */
  id: string;
  title: string;
  paragraphs?: string[];
  list?: string[];
  tables?: WikiTable[];
  commands?: WikiCommand[];
}

export interface WikiArticle {
  slug: string;
  title: string;
  summary: string;
  /** Mis en avant sur l'accueil du wiki. */
  featured?: boolean;
  /** Slugs d'articles liés (toutes catégories confondues). */
  related?: string[];
  sections: WikiSection[];
}

export interface WikiCategory {
  slug: string;
  name: string;
  tagline: string;
  description: string;
  articles: WikiArticle[];
}

export const WIKI_CATEGORIES: WikiCategory[] = [
  {
    slug: "saison",
    name: "Saison 1",
    tagline: "Survie, royaumes, quatre mondes",
    description:
      "Identité Saison 1 : accessible, trois piliers, Bedrock, Couronnes, prestige et quatre classements de royaume.",
    articles: [
      {
        slug: "identite-saison-1",
        title: "Identité Saison 1",
        summary:
          "Royaume, trois piliers, respawn libre. Java vanilla, Bedrock via Geyser, mod Fabric optionnel. IP play.cantale.world.",
        featured: true,
        related: ["mondes", "prestige", "commandes-joueur", "mort-respawn"],
        sections: [
          {
            id: "connexion",
            title: "Rejoindre",
            paragraphs: [
              "Le serveur Saison 1 tourne en Paper 26.3, Java 25. L'adresse de jeu est play.cantale.world. Le site public est cantale.world.",
            ],
            tables: [
              {
                headers: ["Client", "Statut Saison 1"],
                rows: [
                  ["Java 26.3", "Natif, référence"],
                  ["Java 26.4 et 26.4.1", "Supporté via ViaVersion"],
                  ["Java 26.0 à 26.2", "Supporté via ViaBackwards"],
                  ["Java 1.21.11", "Supporté via ViaBackwards"],
                  ["Java 1.21.0 à 1.21.10", "Connexion possible, affichage d'items custom au mieux"],
                  ["Java antérieur à 1.21", "Non supporté"],
                  ["Bedrock 26.40 à 26.71", "Supporté via Geyser et Floodgate"],
                ],
              },
            ],
            list: [
              "Bedrock est jouable dès la Saison 1. Pas de minimap Fabric sur Bedrock : les claims restent lisibles via /r map et les messages d'entrée / sortie.",
              "Le mod Fabric Cantale est optionnel. Minimap (touche N) et carte (touche M) : Java uniquement.",
              "Minimaps tierces interdites : JourneyMap, Xaero, VoxelMap.",
              "Le resource pack est proposé à la connexion. Le refuser laisse le joueur connecté ; les items custom restent identifiables par nom, lore et matériau.",
            ],
          },
          {
            id: "piliers",
            title: "Trois piliers",
            paragraphs: [
              "Cantale est un serveur survie / royaumes, jouable entre amis. Un bâtisseur, un farmer, un commerçant et un combattant contribuent de façon comparable.",
            ],
            list: [
              "Build — bases, villages, claims, patrimoine.",
              "PvP — combat hors claim dans le Monde Build, guerres, sièges, primes, events.",
              "Farm — ressources, spawners, shop, HDV, collections.",
            ],
          },
          {
            id: "vocabulaire",
            title: "Vocabulaire joueur",
            tables: [
              {
                headers: ["Terme", "Sens"],
                rows: [
                  ["Royaume", "Groupe de joueurs. Nom officiel partout. /r est la commande principale, /f un alias."],
                  ["Cantox", "Monnaie 100 % in-game. Jamais vendue contre de l'argent réel."],
                  ["Couronnes", "Points boutique. Cosmétiques et confort uniquement. Un seul solde."],
                  ["Prestige joueur", "Progression individuelle. Débloque du confort, jamais un avantage PvP."],
                  ["Prestige royaume", "Progression collective. Fixe claims, homes, warps, shops et claims renforcés."],
                  ["Claim renforcé", "Claim à protection accrue. Tombe uniquement au kit de siège, pendant une fenêtre."],
                  ["Patrimoine", "Chunk de build exceptionnel protégé par le staff, indestructible même en guerre."],
                  ["Cœur de royaume", "Nexus posé dans un claim du défenseur. Objectif de siège."],
                ],
              },
            ],
          },
          {
            id: "onboarding",
            title: "Première connexion",
            list: [
              "Arrivée au spawn du Hub.",
              "Kit de départ : outils pierre, 16 pains, 1 lit, 16 torches, 1 bateau, livre guide.",
              "Solde de départ : 10 000 Cantox.",
              "Resource pack proposé, jamais obligatoire.",
              "Tutoriel via /guide. Langue via /lang fr|en.",
            ],
            commands: [
              {
                syntax: "/guide",
                description: "Ouvre le guide et relance le tutoriel.",
                note: "Alias : /tuto, /aide",
              },
              {
                syntax: "/lang fr|en",
                description: "Choisit la langue des messages.",
              },
              {
                syntax: "/faq",
                description: "FAQ joueur.",
              },
            ],
          },
        ],
      },
      {
        slug: "mondes",
        title: "Les quatre mondes",
        summary:
          "Hub, Monde Build, Monde Ressources, Monde Event. Hors claim, le Monde Build est une warzone où le PvP est ouvert. /spawn ramène au Hub et /rtp fonctionne uniquement dans les mondes Build et Ressources.",
        featured: true,
        related: ["identite-saison-1", "teleportation", "claims-territoire", "guerre-siege"],
        sections: [
          {
            id: "tableau",
            title: "Règles par monde",
            tables: [
              {
                headers: ["Monde", "Rôle", "PvP", "Claims", "Faim"],
                rows: [
                  ["Hub", "Sanctuaire, spawn, shops, PNJ, tutoriel, warps, caisses", "Interdit", "Aucun", "Désactivée"],
                  ["Monde Build", "Bases, villages, claims de royaume", "Ouvert hors claim. Dans un claim, uniquement pendant une fenêtre de siège en guerre ou un événement PvP global.", "Oui, royaumes uniquement", "Activée"],
                  ["Monde Ressources", "Mine, récolte, exploration", "Interdit", "Aucun", "Activée"],
                  ["Monde Event", "Arènes, mini-jeux et tournois", "Forcé", "Aucun", "Activée"],
                ],
              },
            ],
            paragraphs: [
              "Nether et End s'ouvrent depuis le Monde Build et le Monde Ressources, sans claims. Le Hub et le Monde Event n’ouvrent pas de portail.",
              "Les mini-jeux et les tournois ont lieu dans le Monde Event. Rejoins une arène avec /arene 1 ou /arene 2, ou l’événement en cours avec /event.",
            ],
          },
          {
            id: "hub",
            title: "Hub",
            list: [
              "Pas de PvP, pas de faim. Construction joueur interdite hors zones staff.",
              "/spawn ramène ici.",
              "PNJ : shop, quêtes, collections, guide, HDV, events, primes, caisses, info Couronnes.",
            ],
          },
          {
            id: "build",
            title: "Monde Build",
            list: [
              "Claims par chunk, uniquement dans ce monde.",
              "Un étranger ne pose pas, ne casse pas, n'ouvre pas les conteneurs d'un claim.",
              "Hors claim, le PvP est ouvert. Si tu élimines un autre joueur, tu récupères son butin et tu peux déclencher un casus belli.",
              "Dans un claim, le PvP est limité aux fenêtres de siège en guerre et aux événements PvP globaux.",
              "/rtp autorisé hors claims.",
            ],
          },
          {
            id: "ressources",
            title: "Monde Ressources",
            list: [
              "PvP interdit. Pas de claims ni de homes personnels.",
              "Farm et mine. Reset périodique annoncé, timer visible dans /mondes.",
              "Pas de Cœur, pas de siège.",
            ],
          },
          {
            id: "event",
            title: "Monde Event",
            list: [
              "Choisis une arène avec /arene 1, /arene 2 ou le numéro de ton choix.",
              "Utilise /event pour rejoindre l’événement en cours. Tu peux aussi passer par /events join.",
              "Pas de claims ni de homes. Les joueurs ne peuvent pas construire dans ce monde.",
              "Le KOTH n'existe que pendant un event annoncé.",
            ],
          },
          {
            id: "voyage",
            title: "Voyager",
            commands: [
              {
                syntax: "/mondes",
                description: "Ouvre le GUI des quatre mondes : joueurs en ligne et règles PvP.",
                note: "Alias : /worlds. /mondes build téléporte directement.",
              },
              {
                syntax: "/spawn",
                description: "Téléporte au Hub.",
              },
              {
                syntax: "/rtp",
                description: "Téléportation aléatoire dans le Monde Build ou le Monde Ressources.",
                note: "Aucune destination au Hub ou dans le Monde Event.",
              },
            ],
          },
        ],
      },
      {
        slug: "prestige",
        title: "Prestige joueur et prestige royaume",
        summary:
          "Deux pistes séparées. P0 à P6 pour le confort personnel. R0 à R5 pour claims, homes, warps, shops et claims renforcés. Homes perso : 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT. Claims R0 = 40.",
        featured: true,
        related: ["identite-saison-1", "coffres-inventaires", "creer-gerer-royaume", "couronnes-boutique"],
        sections: [
          {
            id: "deux-pistes",
            title: "Deux pistes",
            paragraphs: [
              "Le prestige joueur et le prestige royaume sont indépendants. Aucune des deux pistes ne donne de dégâts, d'armure, de reach, de vitesse de minage PvP ou de bonus d'event.",
            ],
            commands: [
              {
                syntax: "/prestige",
                description: "Ouvre le GUI du prestige joueur.",
              },
              {
                syntax: "/r prestige",
                description: "Ouvre le GUI du prestige du royaume.",
                note: "Alias : /f prestige",
              },
              {
                syntax: "/top",
                description: "Classements de royaume. Le prestige brut n'est pas l'unique score.",
              },
            ],
          },
          {
            id: "joueur",
            title: "Prestige joueur",
            paragraphs: [
              "Sources : temps de jeu, quêtes solo, collections, votes (faible), events, succès. Les seuils ci-dessous sont indicatifs et recalibrables en bêta.",
            ],
            tables: [
              {
                caption: "Paliers P0–P6",
                headers: ["Palier", "Prestige (indicatif)", "Déblocage"],
                rows: [
                  ["P0", "0", "PC 27 slots, /ec 27 slots, 3 annonces HDV, quota shop de base"],
                  ["P1", "500", "Quota shop +25 %, 5 annonces HDV, 10 Couronnes"],
                  ["P2", "1 500", "PC 36 slots, 8 annonces HDV, 20 Couronnes"],
                  ["P3", "3 500", "EC 54 slots, /feed (cooldown 10 min, hors combat), 30 Couronnes"],
                  ["P4", "7 000", "PC 54 slots, 2e PC 27 slots, 45 Couronnes"],
                  ["P5", "12 000", "2e PC 54, 12 types HDV, 60 Couronnes"],
                  ["P6", "20 000", "Vol dans les claims de son propre royaume, 3e PC, 22 types HDV, 100 Couronnes, achat de slots de homes"],
                ],
              },
            ],
            list: [
              "P6 est volontairement long. Un joueur F2P peut atteindre le même confort que l'abonnement payant.",
              "Un joueur payant n'obtient aucun avantage PvP.",
              "Les plafonds de vente quotidienne au shop scalent avec le prestige joueur.",
            ],
          },
          {
            id: "royaume",
            title: "Prestige royaume",
            paragraphs: [
              "Sources : quêtes de royaume, paliers de banque (plafonnés), events de royaume, contribution des membres (plafonnée par membre).",
            ],
            tables: [
              {
                caption: "Paliers R0–R5",
                headers: ["Palier", "Effet"],
                rows: [
                  ["R0", "40 claims, 1 home de royaume, 1 /rw, 1 /rshop, 0 claim renforcé, coffre de royaume 27 (toujours protégé)"],
                  ["R1", "60 claims, 2 homes, 2 /rw, 2 /rshop, 1 claim renforcé, coffre 27"],
                  ["R2", "80 claims, 3 homes, 3 /rw, 3 /rshop, 2 claims renforcés, coffre 36"],
                  ["R3", "100 claims, 4 homes, 4 /rw, 4 /rshop, 3 claims renforcés, coffre 45"],
                  ["R4", "130 claims, 5 homes, 5 /rw, 6 /rshop, 4 claims renforcés, coffre 54"],
                  ["R5", "160 claims, 6 homes, 6 /rw, 8 /rshop, 6 claims renforcés, coffre 54"],
                ],
              },
            ],
            list: [
              "Le coffre de royaume est un inventaire virtuel, distinct des coffres posés. Il ne drop jamais et n'est jamais lootable en guerre.",
              "Un royaume neuf commence à R0 : 40 claims.",
              "À R5, un officier ou supérieur peut acheter des slots extra de homes, /rw et /rshop via /shop custom. Le paiement sort de la banque du royaume.",
            ],
          },
        ],
      },
      {
        slug: "classements-saison",
        title: "Classements et saison",
        summary:
          "Quatre tableaux de royaume : PvP, Build, Économie, Events. Saison de 3 mois. Soft reset : cosmétiques et Couronnes conservés.",
        related: ["prestige", "events-royaume", "cantox", "identite-saison-1"],
        sections: [
          {
            id: "tableaux",
            title: "Quatre classements de royaume",
            paragraphs: [
              "/top et le site affichent ces quatre tableaux de royaumes, plus un profil joueur secondaire. Les scores live ne sont pas figés dans ce wiki.",
            ],
            tables: [
              {
                headers: ["Classement", "Score", "Votes"],
                rows: [
                  ["PvP", "Kills hors claim dans le Monde Build, victoires de siège, primes, victoires tournois PvP", "Bonus d'ambiance, plafonné à 5 %"],
                  ["Build", "Grille staff : originalité, technique, taille, finition (chacun /25, total /100)", "Bonus d'ambiance, plafonné à 5 %"],
                  ["Économie", "Cantox cumulés banque + membres, anti-transferts fictifs", "Bonus d'ambiance, plafonné à 5 %"],
                  ["Events", "Mini-jeux du soir, events aléatoires, tournois week-end", "Bonus d'ambiance, plafonné à 5 %"],
                ],
              },
            ],
            commands: [
              {
                syntax: "/top",
                description: "Ouvre les quatre classements de royaume.",
              },
              {
                syntax: "/saison",
                description: "Infos de la saison en cours.",
              },
              {
                syntax: "/day",
                description: "Affiche le jour de saison. L'heure Minecraft peut rester en lore.",
              },
            ],
          },
          {
            id: "duree",
            title: "Durée",
            paragraphs: [
              "Une saison dure 3 mois. À l'ouverture, les joueurs partent à zéro : nouveaux mondes, économie et prestige remis à plat.",
            ],
          },
          {
            id: "soft-reset",
            title: "Soft reset",
            list: [
              "Claims et builds du Monde Build archivés.",
              "Économie Cantox reset : soldes, banques, HDV.",
              "Prestiges joueur et royaume reset.",
              "Cosmétiques conservés : pass, titres, capes.",
              "Couronnes conservées.",
              "Nouveaux mondes pour la saison suivante.",
              "Quêtes et collections de saison reset. Tout reset sauf cosmétiques.",
            ],
          },
          {
            id: "recompenses",
            title: "Récompenses de fin de saison",
            list: [
              "En jeu : Cantox de départ de la saison suivante (léger), cosmétiques exclusifs, titres.",
              "Les lots hors jeu restent optionnels et ne sont pas promis au lancement.",
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "commandes",
    name: "Commandes",
    tagline: "Le réflexe du clavier",
    description:
      "Commandes joueur Saison 1 : navigation, économie, prestige, téléportation. Les /r détaillés sont dans Royaumes.",
    articles: [
      {
        slug: "commandes-joueur",
        title: "Commandes joueur",
        summary:
          "Répertoire Saison 1 : /r, /rc, /rw, /rshop, /sell, /prestige, /top, /mondes, /guide, /lang. /boutique est distincte de /shop.",
        featured: true,
        related: [
          "teleportation",
          "grades-permissions",
          "discord-site",
          "creer-gerer-royaume",
          "mort-respawn",
          "coffres-inventaires",
          "quetes-collections",
        ],
        sections: [
          {
            id: "lecture",
            title: "Comment lire cette page",
            paragraphs: [
              "Les commandes listées ici sont utilisables par tout joueur, sauf note contraire. Les homes perso suivent le grade : 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT. Coffres, /feed et vol en claim suivent le prestige joueur ou l'abonnement Couronnes.",
              "Les sous-commandes de royaume (/r …, alias /f) sont documentées dans la catégorie Royaumes.",
            ],
          },
          {
            id: "informations",
            title: "Informations, guide, langue",
            commands: [
              {
                syntax: "/cantale",
                description: "Ouvre le menu principal.",
                note: "Alias : /menu",
              },
              {
                syntax: "/guide",
                description: "Guide et tutoriel.",
                note: "Alias : /tuto, /aide",
              },
              {
                syntax: "/faq",
                description: "FAQ joueur.",
              },
              {
                syntax: "/lang fr|en",
                description: "Langue des messages.",
              },
              {
                syntax: "/profile [joueur]",
                description: "Profil, tags, réglages, stats.",
              },
              {
                syntax: "/day",
                description: "Jour de saison.",
              },
              {
                syntax: "/saison",
                description: "Infos de saison.",
              },
              {
                syntax: "/list",
                description: "Joueurs en ligne.",
              },
              {
                syntax: "/bvn <pseudo>",
                description: "Souhaite la bienvenue.",
                note: "Alias : /welcome",
              },
              {
                syntax: "/parrain <joueur>",
                description: "Parrainage : Cantox et prestige pour les deux, une seule fois par filleul.",
              },
              {
                syntax: "/map",
                description: "Lien vers la carte du site. Java + mod : rappel de la touche M.",
              },
            ],
          },
          {
            id: "mondes-tp",
            title: "Mondes et téléportation",
            commands: [
              {
                syntax: "/mondes",
                description: "GUI des quatre mondes, ou TP directe.",
                note: "Alias : /worlds",
              },
              {
                syntax: "/spawn",
                description: "Retour au Hub.",
              },
              {
                syntax: "/rtp",
                description: "TP aléatoire Monde Build ou Monde Ressources.",
                note: "Alias : /wild",
              },
              {
                syntax: "/arene <n>",
                description: "Rejoint une arène du Monde Event. Remplace <n> par le numéro de l’arène.",
              },
              {
                syntax: "/event",
                description: "Rejoint l’événement en cours.",
              },
              {
                syntax: "/warp [nom]",
                description: "Warps publics.",
                note: "Alias : /warps",
              },
              {
                syntax: "/home",
                description: "Homes personnels. 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT.",
                note: "Alias : /homes. Pose : /sethome. Suppression : /delhome.",
              },
              {
                syntax: "/tpa <joueur>",
                description: "Demande de téléportation.",
              },
            ],
          },
          {
            id: "economie-essentiel",
            title: "Économie",
            paragraphs: [
              "/shop vend et achète en Cantox. /boutique vend des cosmétiques et du confort en Couronnes. Les deux commandes sont distinctes.",
            ],
            commands: [
              {
                syntax: "/balance",
                description: "Soldes Cantox et Couronnes.",
                note: "Alias : /bal, /money",
              },
              {
                syntax: "/pay <joueur> <montant>",
                description: "Transfère des Cantox.",
              },
              {
                syntax: "/shop",
                description: "Shop Cantox.",
                note: "Alias : /adminshop. `/shop custom` : items custom.",
              },
              {
                syntax: "/sell hand|all",
                description: "Vend au shop dans la limite du plafond quotidien restant.",
              },
              {
                syntax: "/ah",
                description: "Hôtel des ventes.",
                note: "Alias : /hdv, /auction",
              },
              {
                syntax: "/trade <joueur>",
                description: "Échange sécurisé.",
              },
              {
                syntax: "/daily",
                description: "1 000 Cantox, une fois par jour. Aucun bonus de grade payant.",
                note: "Alias : /journalier",
              },
              {
                syntax: "/boutique",
                description: "Boutique Couronnes.",
                note: "Alias : /store. `/boutique custom` : items custom.",
              },
              {
                syntax: "/vote",
                description: "Sites de vote et récompenses.",
              },
            ],
          },
          {
            id: "progression",
            title: "Progression, PvP, events",
            commands: [
              {
                syntax: "/prestige",
                description: "Prestige joueur.",
              },
              {
                syntax: "/quetes",
                description: "Quêtes solo. /quetes fac pour les quêtes de royaume.",
              },
              {
                syntax: "/collections",
                description: "Collections et paliers.",
              },
              {
                syntax: "/top",
                description: "Quatre classements de royaume.",
              },
              {
                syntax: "/wanted",
                description: "Primes et rôle chasseur.",
              },
              {
                syntax: "/events",
                description: "Events, mini-jeux, tournois.",
              },
              {
                syntax: "/pass",
                description: "Pass cosmétique. Piste gratuite et piste Couronnes.",
              },
              {
                syntax: "/crate",
                description: "Aperçu des caisses.",
              },
            ],
          },
          {
            id: "inventaire",
            title: "Coffres et confort",
            commands: [
              {
                syntax: "/pc",
                description: "Coffre privé virtuel. Taille selon prestige ou abonnement Couronnes.",
                note: "/pc2 et /pc3 selon paliers",
              },
              {
                syntax: "/ec",
                description: "Enderchest à distance. 27 slots dès P0, 54 dès P3 ou abonnement Couronnes.",
              },
              {
                syntax: "/feed",
                description: "Restaure la faim. Débloqué à P3, cooldown 10 min, hors combat.",
              },
              {
                syntax: "/fly",
                description: "Vol dans les claims de son propre royaume, si débloqué (P6 ou abonnement Couronnes).",
              },
            ],
          },
          {
            id: "royaumes-renvoi",
            title: "Royaumes",
            commands: [
              {
                syntax: "/r",
                description: "GUI et commandes de royaume.",
                note: "Alias strict : /f",
              },
              {
                syntax: "/rc [message]",
                description: "Chat de royaume.",
                note: "Alias : /fc",
              },
              {
                syntax: "/rw",
                description: "Warps de royaume.",
                note: "Alias : /fw",
              },
              {
                syntax: "/rshop",
                description: "Coffres-shops de royaume.",
                note: "Alias : /fshop",
              },
              {
                syntax: "/r prestige",
                description: "Prestige du royaume.",
              },
            ],
          },
        ],
      },
      {
        slug: "teleportation",
        title: "Téléportation",
        summary:
          "Warmup 3 s, cooldown global 30 s, /rtp 5 min. /spawn vers le Hub. /rtp Build ou Ressources. Homes perso : 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT.",
        related: ["commandes-joueur", "mondes", "vie-de-royaume", "events-royaume"],
        sections: [
          {
            id: "fonctionnement",
            title: "Règles communes",
            list: [
              "Warmup 3 secondes immobile. Mouvement ou dégâts : téléportation annulée.",
              "Cooldown global 30 secondes.",
              "/rtp : 5 minutes, plus le cooldown global.",
              "Le combat-tag bloque les téléportations de commande.",
              "Exemptés : staff admin et mode trace. L'abonnement Couronnes n'exempte pas.",
            ],
          },
          {
            id: "destinations",
            title: "Destinations",
            tables: [
              {
                headers: ["Commande", "Destination", "Notes"],
                rows: [
                  ["/spawn", "Hub", "Toujours"],
                  ["/rtp", "Monde Build ou Monde Ressources", "Jamais au Hub ni dans le Monde Event"],
                  ["/mondes", "Hub, Build, Ressources, Event", "GUI ou argument"],
                  ["/arene <n>", "Arène du Monde Event", "Exemples : /arene 1, /arene 2"],
                  ["/event", "Événement en cours", "Sinon /events"],
                  ["/home", "Homes perso", "3 / 5 / 8 / 13 selon le grade"],
                  ["/r home", "Homes de royaume", "Claim du royaume, Monde Build"],
                  ["/rw", "Warps de royaume", "Publics si le warp l'est"],
                  ["/events", "Instance d'event", "Join / spectate / leave"],
                ],
              },
            ],
          },
          {
            id: "tpa",
            title: "/tpa",
            list: [
              "Demande valable 60 s. /tpaccept (alias /tpyes) et /tpdeny (alias /tpno).",
              "Le Monde Event se rejoint avec /arene ou /event, pas avec /rtp.",
              "Interdit pendant un siège si l'un des deux est dans un claim belligérant.",
            ],
            commands: [
              {
                syntax: "/tpa <joueur>",
                description: "Demande à te téléporter vers un joueur.",
              },
              {
                syntax: "/tpahere <joueur>",
                description: "Demande à un joueur de venir vers toi.",
              },
              {
                syntax: "/tpaccept",
                description: "Accepte la demande.",
                note: "Alias : /tpyes",
              },
              {
                syntax: "/tpdeny",
                description: "Refuse la demande.",
                note: "Alias : /tpno",
              },
            ],
          },
          {
            id: "homes",
            title: "Homes personnels",
            paragraphs: [
              "Sans grade : 3 homes. Aventurier : 5. VIP : 8. GOAT : 13. Au prestige joueur max, un slot extra s'achète à /shop custom pour 1 000 000 Cantox.",
            ],
            commands: [
              {
                syntax: "/sethome <nom>",
                description: "Pose un home perso.",
              },
              {
                syntax: "/delhome <nom>",
                description: "Supprime un home perso.",
              },
              {
                syntax: "/home [nom]",
                description: "Liste ou téléporte.",
              },
            ],
          },
        ],
      },
      {
        slug: "grades-permissions",
        title: "Confort, prestige et staff",
        summary:
          "Homes perso selon le grade. Le reste du confort suit le prestige joueur ou l'abonnement Couronnes. Daily 1 000 sans bonus payant. Le staff n'a aucun avantage QoL de grade payant.",
        related: ["prestige", "coffres-inventaires", "couronnes-boutique", "commandes-joueur"],
        sections: [
          {
            id: "confort",
            title: "D'où vient le confort",
            paragraphs: [
              "Homes perso : 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT. Coffres privés, enderchest, types HDV, /feed et vol en claim suivent le prestige joueur. Les abonnements ajoutent du confort. P6 atteint 22 types HDV. Jamais un avantage PvP.",
            ],
            tables: [
              {
                headers: ["Confort", "Sans grade / P0", "Grade ou P6"],
                rows: [
                  ["Homes perso", "3", "5 Aventurier, 8 VIP, 13 GOAT"],
                  ["Annonces HDV", "3", "12"],
                  ["PC", "27 slots", "PC 54 + 2e PC 54 + 3e PC"],
                  ["EC", "27 slots", "54 slots"],
                  ["/feed", "Non", "Oui dès P3"],
                  ["Vol dans ses claims", "Non", "Oui"],
                ],
              },
            ],
          },
          {
            id: "daily",
            title: "Daily",
            paragraphs: [
              "/daily verse 1 000 Cantox, une fois par jour, pour tout le monde. Aucun grade payant n'augmente ce montant.",
            ],
          },
          {
            id: "staff",
            title: "Staff",
            list: [
              "Les modos n'ont aucun avantage QoL de grade payant.",
              "Outils staff : modération, inspection d'inventaires, /lastdeath, /waradmin, /chunkprotect, /jury, /combattant, /crate station.",
              "/lastdeath est une commande staff : inventaire de la dernière mort, restitution.",
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "royaumes",
    name: "Royaumes",
    tagline: "Le fer seul, la bannière ensemble",
    description:
      "Création à deux, claims, claims renforcés, banque, homes, /rw, /rshop et permissions. /r est la commande principale ; /f reste un alias.",
    articles: [
      {
        slug: "creer-gerer-royaume",
        title: "Créer et gérer son royaume",
        summary:
          "Créer à deux joueurs, grades, permissions configurables, diplomatie. /r create, /r perms, /r ally. Claims R0 = 40.",
        featured: true,
        related: ["claims-territoire", "vie-de-royaume", "prestige", "guerre-siege"],
        sections: [
          {
            id: "creation",
            title: "Création",
            list: [
              "Minimum 2 joueurs sans royaume dans un rayon de 32 blocs.",
              "Nom : 3 à 16 caractères, lettres, chiffres, _ et -.",
              "Coût : 0 Cantox. Le premier claim du chunk courant est posé s'il est libre, dans le Monde Build uniquement.",
              "Commande : /r create <nom>.",
            ],
            commands: [
              {
                syntax: "/r create <nom>",
                description: "Crée le royaume.",
                note: "Alias : /f create",
              },
              {
                syntax: "/r disband",
                description: "Dissout le royaume, avec confirmation.",
              },
              {
                syntax: "/r rename <nom>",
                description: "Renomme le royaume. Coût en Cantox.",
              },
              {
                syntax: "/r desc <texte>",
                description: "Change la description.",
              },
              {
                syntax: "/r info [royaume]",
                description: "Fiche du royaume.",
              },
              {
                syntax: "/r list",
                description: "Liste des royaumes.",
              },
            ],
          },
          {
            id: "grades",
            title: "Grades internes",
            tables: [
              {
                headers: ["Grade", "Niveau", "Rôle"],
                rows: [
                  ["Recrue", "1", "Nouveau membre"],
                  ["Membre", "2", "Membre confirmé"],
                  ["Vétéran", "3", "Membre de confiance"],
                  ["Officier", "4", "Gestion quotidienne"],
                  ["Chef", "5", "Propriétaire, toutes permissions"],
                ],
              },
            ],
            commands: [
              {
                syntax: "/r invite <joueur>",
                description: "Invite un joueur.",
              },
              {
                syntax: "/r join <royaume>",
                description: "Rejoint après invitation.",
              },
              {
                syntax: "/r leave",
                description: "Quitte le royaume.",
              },
              {
                syntax: "/r kick <joueur>",
                description: "Expulse un grade inférieur.",
              },
              {
                syntax: "/r promote <joueur>",
                description: "Monte un grade.",
              },
              {
                syntax: "/r demote <joueur>",
                description: "Descend un grade.",
              },
              {
                syntax: "/r leader <joueur>",
                description: "Transfère le lead, double confirmation.",
              },
              {
                syntax: "/r members",
                description: "Liste des membres.",
              },
            ],
          },
          {
            id: "perms",
            title: "Permissions",
            paragraphs: [
              "/r perms ouvre un GUI d'interrupteurs par grade. Le Chef a toujours toutes les permissions. Un Vétéran a sa propre ligne dans la matrice.",
            ],
            tables: [
              {
                caption: "Défauts Saison 1",
                headers: ["Clé", "Effet", "Recrue", "Membre", "Vétéran", "Officier", "Chef"],
                rows: [
                  ["BUILD", "Poser / casser dans les claims", "non", "oui", "oui", "oui", "oui"],
                  ["CONTAINERS", "Ouvrir coffres / fours du royaume", "non", "oui", "oui", "oui", "oui"],
                  ["SPAWNERS", "Poser / casser spawners", "non", "non", "oui", "oui", "oui"],
                  ["CLAIM", "Claim / unclaim", "non", "oui", "oui", "oui", "oui"],
                  ["INVITE", "Inviter", "non", "non", "non", "oui", "oui"],
                  ["KICK", "Expulser un grade inférieur", "non", "non", "non", "oui", "oui"],
                  ["BANK_ADD", "Déposer en banque", "oui", "oui", "oui", "oui", "oui"],
                  ["BANK_TAKE", "Retirer de la banque", "non", "non", "non", "oui", "oui"],
                  ["BANK_INFO", "Voir le solde", "non", "oui", "oui", "oui", "oui"],
                  ["HOME_TP", "Utiliser les homes de royaume", "oui", "oui", "oui", "oui", "oui"],
                  ["HOME_SET", "Poser / supprimer un home de royaume", "non", "non", "non", "oui", "oui"],
                  ["WARP", "Créer / supprimer un /rw", "non", "non", "non", "oui", "oui"],
                  ["SHOP", "Créer / prix / item d'un /rshop", "non", "non", "non", "oui", "oui"],
                  ["REINFORCE", "Convertir un claim en claim renforcé", "non", "non", "non", "oui", "oui"],
                  ["WAR", "Guerre, paix, capitulation, diplomatie", "non", "non", "non", "oui", "oui"],
                  ["PERMS", "Modifier la matrice", "non", "non", "non", "non", "oui"],
                ],
              },
            ],
            list: [
              "CULTURES : politique publique, défaut non. Le Chef active le toggle pour autoriser les étrangers à récolter.",
              "Alliés : permissions séparées. Défaut : entrer, sans ouvrir les coffres, sans casser.",
            ],
            commands: [
              {
                syntax: "/r perms",
                description: "Ouvre la matrice de permissions.",
              },
            ],
          },
          {
            id: "diplomatie",
            title: "Diplomatie",
            list: [
              "/r ally <royaume> propose une alliance. Elle n'existe que si l'autre accepte. Expiration 15 min.",
              "/r unally <royaume> (alias /r neutral) rompt l'alliance, annonce aux deux royaumes.",
              "Une guerre rompt l'alliance.",
              "Alliés : claims bleus, pas de tir allié dans les claims alliés hors event.",
              "La guerre a son propre flux. Voir Guerre et siège.",
            ],
            commands: [
              {
                syntax: "/r ally <royaume>",
                description: "Propose ou accepte une alliance.",
              },
              {
                syntax: "/r unally <royaume>",
                description: "Rompt l'alliance.",
                note: "Alias : /r neutral",
              },
            ],
          },
        ],
      },
      {
        slug: "claims-territoire",
        title: "Claims et territoire",
        summary:
          "Claims uniquement dans le Monde Build. Quota selon le prestige royaume, R0 = 40. Claim renforcé, patrimoine et PvP ouvert hors claim.",
        related: ["creer-gerer-royaume", "guerre-siege", "prestige", "spawners"],
        sections: [
          {
            id: "regles",
            title: "Règles de claim",
            list: [
              "Uniquement dans le Monde Build.",
              "Protection par défaut : pas de vol, pas de grief, pas d'ouverture de conteneurs par un étranger.",
              "Dans un claim, le PvP est limité aux fenêtres de siège en guerre et aux événements PvP globaux.",
              "Hors claim, dans le Monde Build, le PvP est ouvert.",
              "Nombre max de claims = prestige royaume. R0 = 40.",
              "Taxe de territoire prélevée sur la banque, réduite par les Négociants.",
            ],
            commands: [
              {
                syntax: "/r claim",
                description: "Revendique le chunk actuel.",
              },
              {
                syntax: "/r unclaim",
                description: "Retire le claim du chunk actuel.",
              },
              {
                syntax: "/r autoclaim",
                description: "Claim automatique en se déplaçant.",
              },
              {
                syntax: "/r map",
                description: "Carte des claims. Utile aussi sur Bedrock, sans minimap.",
              },
            ],
          },
          {
            id: "renforce",
            title: "Claim renforcé",
            paragraphs: [
              "Le claim renforcé remplace l'ancienne protection spéciale. Nom joueur : claim renforcé.",
            ],
            list: [
              "Conversion : /r reinforce (alias /r renforcer) dans un claim du royaume, confirmation, paiement banque. Coût de départ : 50 000 Cantox.",
              "Quota selon prestige royaume : 0 à R0, jusqu'à 6 à R5.",
              "Seuls les membres avec BUILD posent ou cassent.",
              "Conteneurs de stockage interdits à la pose : coffres, trapped chest, barrels, ender chest, shulkers. Fours, fumoirs, hauts fourneaux, hoppers, droppers, dispensers autorisés.",
              "Spawners Cantale autorisés.",
              "En guerre, un claim renforcé reste protégé contre la casse à la main. Il ne cède qu'au kit de siège, et seulement pendant une fenêtre.",
              "Un claim renforcé n'est pas un Patrimoine.",
            ],
            commands: [
              {
                syntax: "/r reinforce",
                description: "Convertit le claim actuel en claim renforcé.",
                note: "Alias : /r renforcer. Permission REINFORCE.",
              },
            ],
          },
          {
            id: "patrimoine",
            title: "Patrimoine",
            list: [
              "Staff uniquement : /chunkprotect add|remove|list.",
              "Chunk de claim, build jugé exceptionnel.",
              "Aucun bloc de stockage dans le chunk. Le système refuse la protection si un stockage est présent.",
              "Indestructible même en guerre, y compris kit de siège.",
              "Le stockage est interdit pour empêcher d'y cacher le butin.",
            ],
          },
        ],
      },
      {
        slug: "vie-de-royaume",
        title: "Vie de royaume",
        summary:
          "Chat /rc, homes, spawn, /rw, banque, coffre de royaume, /rshop. Quotas selon le prestige royaume.",
        related: ["creer-gerer-royaume", "claims-territoire", "prestige", "boutique-admin"],
        sections: [
          {
            id: "chat",
            title: "Chat",
            commands: [
              {
                syntax: "/rc [message]",
                description: "Chat de royaume. Sans message : bascule.",
                note: "Alias : /fc",
              },
            ],
          },
          {
            id: "homes",
            title: "Homes et spawn",
            list: [
              "Pose uniquement dans un claim du royaume, Monde Build.",
              "Tous les membres avec HOME_TP peuvent se téléporter. Défaut : tout le monde.",
              "Nombre max de homes = prestige royaume. R0 = 1. Commandes : /r home, /r sethome, /r delhome, /r homes (alias /rhome, /fhome).",
              "Tous les membres avec HOME_TP s'y téléportent. Au prestige royaume max, un officier peut acheter un slot extra via /shop custom, payé par la banque.",
              "/r spawn est un home spécial, distinct des homes nommés.",
            ],
            commands: [
              {
                syntax: "/r sethome <nom>",
                description: "Pose un home de royaume.",
              },
              {
                syntax: "/r delhome <nom>",
                description: "Supprime un home de royaume.",
              },
              {
                syntax: "/r home [nom]",
                description: "Téléporte vers un home de royaume.",
                note: "Alias : /rhome, /fhome",
              },
              {
                syntax: "/r spawn",
                description: "Téléporte au spawn de royaume.",
              },
              {
                syntax: "/r setspawn",
                description: "Pose le spawn de royaume.",
              },
            ],
          },
          {
            id: "warps",
            title: "Warps publics /rw",
            list: [
              "Création dans un claim, permission WARP.",
              "Tout le serveur peut s'y téléporter si le warp est public.",
              "Quota = prestige royaume. R0 = 1.",
            ],
            commands: [
              {
                syntax: "/rw [nom]",
                description: "GUI ou téléportation vers un warp de royaume.",
                note: "Alias : /fw",
              },
              {
                syntax: "/r setwarp <nom>",
                description: "Crée un warp dans un claim.",
              },
              {
                syntax: "/r delwarp <nom>",
                description: "Supprime un warp.",
              },
            ],
          },
          {
            id: "banque",
            title: "Banque et coffre",
            list: [
              "La banque sert aux claims renforcés, taxes, réparations de capitulation, stock /rshop et prestige.",
              "Le coffre de royaume est virtuel, jamais lootable, taille selon prestige.",
            ],
            commands: [
              {
                syntax: "/r bank",
                description: "Banque : dépôt, retrait selon permission, historique.",
              },
            ],
          },
          {
            id: "rshop",
            title: "/rshop",
            list: [
              "/rshop create en regardant un coffre dans un claim du royaume.",
              "Un seul type d'item par coffre-shop.",
              "Clic : GUI d'achat x1, x16, x64.",
              "Permission SHOP pour créer, changer l'item, changer le prix, retirer.",
              "Quota = prestige royaume. R0 = 1.",
              "Mode Saison 1 : le client achète au royaume.",
              "Le stock est le contenu du coffre. Retirer le shop ne détruit pas le contenu.",
            ],
            commands: [
              {
                syntax: "/rshop",
                description: "Coffres-shops de royaume.",
                note: "Alias : /fshop",
              },
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "economie",
    name: "Économie",
    tagline: "Cantox en jeu, Couronnes en boutique",
    description:
      "Cantox jamais vendue. Shop, /sell, HDV, trade, daily 1 000. Boutique Couronnes distincte, sans avantage PvP.",
    articles: [
      {
        slug: "cantox",
        title: "La Cantox",
        summary:
          "Monnaie in-game. Solde de départ 10 000. Daily 1 000 sans bonus payant. Jamais vendue contre de l'argent réel.",
        featured: true,
        related: ["boutique-admin", "hotel-des-ventes-echanges", "couronnes-boutique", "vote"],
        sections: [
          {
            id: "bases",
            title: "Solde et paiements",
            paragraphs: [
              "Nouveau joueur : 10 000 Cantox. /balance affiche Cantox et Couronnes. Les Couronnes ne se convertissent jamais en Cantox.",
            ],
            commands: [
              {
                syntax: "/balance",
                description: "Soldes Cantox et Couronnes.",
                note: "Alias : /bal, /money",
              },
              {
                syntax: "/pay <joueur> <montant>",
                description: "Transfère des Cantox.",
              },
            ],
          },
          {
            id: "sources",
            title: "Sources",
            list: [
              "Vente au shop, plafonnée par jour et par prestige.",
              "HDV entre joueurs.",
              "Votes, quêtes, events, daily, KOTH d'event, primes, collections.",
            ],
          },
          {
            id: "puits",
            title: "Puits",
            list: [
              "Achat shop, spawners, items custom, kit de siège, claims renforcés.",
              "Taxes de territoire, taxe HDV 5 %, rename de royaume, changement de métier.",
              "Réparations de capitulation, rerolls de quêtes.",
            ],
          },
          {
            id: "daily",
            title: "Daily",
            paragraphs: [
              "/daily verse 1 000 Cantox. Aucun bonus de grade payant.",
            ],
            commands: [
              {
                syntax: "/daily",
                description: "Récompense quotidienne : 1 000 Cantox.",
                note: "Alias : /journalier",
              },
            ],
          },
          {
            id: "cible",
            title: "Ordre de grandeur",
            paragraphs: [
              "En milieu ou fin de saison, un gros royaume vise environ 100 000 000 Cantox cumulés (banque + membres). Les prix d'achat shop, spawners, kit de siège et claims renforcés sont calés pour rester des puits.",
            ],
          },
        ],
      },
      {
        slug: "boutique-admin",
        title: "Shop Cantox et /sell",
        summary:
          "/shop achète et vend en Cantox. /sell hand et /sell all respectent le plafond quotidien, multiplié par le prestige. Distinct de /boutique.",
        related: ["cantox", "prestige", "hotel-des-ventes-echanges", "guerre-siege"],
        sections: [
          {
            id: "roles",
            title: "Rôle du shop",
            paragraphs: [
              "Le shop admin est un plancher de vente et un puits, pas un marché équitable. Le prix d'achat est toujours très supérieur au prix de vente. Le HDV reste le marché entre joueurs.",
              "/shop et /boutique sont deux commandes distinctes. /boutique ouvre les Couronnes. `/shop custom` ouvre la catégorie Items custom.",
            ],
            commands: [
              {
                syntax: "/shop",
                description: "Ouvre le shop Cantox.",
                note: "Alias : /adminshop. `/shop custom` : items custom.",
              },
              {
                syntax: "/shop custom",
                description: "Catégorie Items custom : slots, clés, outils, Cantalame, Statio-Lytras.",
                note: "Alias : /boutique custom",
              },
              {
                syntax: "/sell hand",
                description: "Vend l'item en main au shop, dans la limite du plafond restant.",
              },
              {
                syntax: "/sell all",
                description: "Vend le contenu vendable de l'inventaire, dans la limite du plafond restant.",
              },
            ],
          },
          {
            id: "plafonds",
            title: "Plafonds de vente",
            paragraphs: [
              "Plafonds quotidiens par matériau. Reset à 00h00 Europe/Paris. /sell n'offre pas un meilleur prix que /shop.",
            ],
            tables: [
              {
                caption: "Multiplicateur de plafond selon le prestige joueur",
                headers: ["Prestige", "Multiplicateur"],
                rows: [
                  ["P0", "×1,0"],
                  ["P1", "×1,25"],
                  ["P2", "×1,5"],
                  ["P3", "×1,75"],
                  ["P4", "×2,0"],
                  ["P5", "×2,5"],
                  ["P6", "×3,0"],
                ],
              },
            ],
          },
          {
            id: "siege",
            title: "Catégorie Siège",
            paragraphs: [
              "Le kit de siège s'achète au /shop, catégorie Siège, ou via un craft défini par le staff. Jamais en boutique Couronnes. Détail : article Guerre et siège.",
            ],
          },
        ],
      },
      {
        slug: "hotel-des-ventes-echanges",
        title: "Hôtel des ventes et échanges",
        summary:
          "/ah : taxe 5 %, nombre d'annonces selon le prestige. /trade : demande 60 s, GUI, double confirmation.",
        related: ["cantox", "boutique-admin", "prestige"],
        sections: [
          {
            id: "hdv",
            title: "Hôtel des ventes",
            list: [
              "Taxe de vente : 5 %.",
              "Le plafond HDV compte les types d'items distincts. P0 = 3, P5 = 12, P6 = 22. Aventurier +2, VIP +5, GOAT +10.",
              "Items custom et spawners vendables.",
              "Confirmation à l'achat. Impossible d'acheter sa propre annonce.",
            ],
            commands: [
              {
                syntax: "/ah",
                description: "Ouvre l'hôtel des ventes.",
                note: "Alias : /hdv, /auction",
              },
            ],
          },
          {
            id: "trade",
            title: "Trade",
            list: [
              "Demande valable 60 s.",
              "GUI d'échange, Cantox possibles, double confirmation, compte à rebours.",
              "Restitution hors ligne si l'échange est interrompu.",
            ],
            commands: [
              {
                syntax: "/trade <joueur>",
                description: "Propose un échange.",
              },
            ],
          },
        ],
      },
      {
        slug: "couronnes-boutique",
        title: "Couronnes et boutique",
        summary:
          "Un seul solde de Couronnes. Commun 10, Rare 45, Épique 250, Mythique 1 000. Légendaire via ticket d'or. Cantox jamais vendue. Items custom, dont la Cantalame, au /shop custom.",
        featured: true,
        related: ["cantox", "prestige", "caisses-cles", "vote"],
        sections: [
          {
            id: "principe",
            title: "Principe",
            paragraphs: [
              "Les Couronnes s'achètent sur la boutique web, et se gagnent via votes, caisses épiques et plus, events, et paliers de prestige joueur. Elles servent aux cosmétiques, au confort, et à la catégorie Items custom. Le joueur a un seul solde, affiché en Couronnes.",
              "Les packs de Couronnes n'ont pas encore de tarif euro. Les abonnements affichent 2,99 €, 5,99 € et 13,99 € par mois ; le paiement reste fermé.",
            ],
            list: [
              "Jamais de Cantox vendue.",
              "Jamais de conversion Couronnes vers Cantox.",
              "Jamais d'avantage PvP ou d'event.",
              "Jamais de spawners, kit de siège, claims ou prestige en boutique.",
              "Items custom (`/shop custom`) : Cadeau du Roi, clés rare / épique / mythique, Cantaxe, Pickantaxe, Multi-Cantool, Cantalame, Statio-Lytras.",
            ],
            commands: [
              {
                syntax: "/boutique",
                description: "Ouvre la boutique Couronnes.",
                note: "Alias : /store. Distincte de /shop. `/boutique custom` ouvre Items custom.",
              },
            ],
          },
          {
            id: "raretes",
            title: "Raretés boutique",
            paragraphs: [
              "Les raretés sont des paliers d'articles, pas cinq monnaies. Un achat Commun, Rare, Épique ou Mythique débite le solde unique du montant du palier.",
            ],
            tables: [
              {
                headers: ["Rareté", "Valeur Saison 1", "Achat direct en Couronnes"],
                rows: [
                  ["Commun", "10 Couronnes", "Oui"],
                  ["Rare", "45 Couronnes", "Oui"],
                  ["Épique", "250 Couronnes", "Oui"],
                  ["Mythique", "1 000 Couronnes", "Oui"],
                  ["Légendaire", "Hors grille d'achat normal", "Non. Ticket d'or staff / Discord"],
                ],
              },
            ],
          },
          {
            id: "vendable",
            title: "Ce qui se vend",
            list: [
              "Cosmétiques : titres, auras, capes, tags.",
              "Piste premium du pass de saison, cosmétique uniquement.",
              "Abonnements Aventurier, VIP, GOAT : coffres, HDV en types d'items, TP, file, roulette. GOAT vole dans ses claims.",
              "Roulette hebdomadaire : 1 lancer gratuit si le compte site est lié. Mêmes chances pour tous. Jamais de Cantox.",
              "Abonnement QoL Couronnes : stockage Aventurier et vol en claims, sans grade chat.",
            ],
          },
          {
            id: "abonnement",
            title: "Abonnement confort",
            list: [
              "Résiliable. À l'expiration, le joueur retombe sur ses paliers de prestige.",
              "Le contenu des PC au-delà de la taille F2P est inaccessible mais conservé 14 jours, puis déplacé vers le PC restant ou le mail interne.",
              "QoL Couronnes : 250 Couronnes / 30 jours. Pass premium : 250 Couronnes. Abonnements euros : paiement bientôt.",
            ],
          },
          {
            id: "legendaire",
            title: "Légendaire et ticket d'or",
            list: [
              "Un article Légendaire ne s'achète pas contre un solde de Couronnes.",
              "Le joueur ouvre une demande de ticket d'or, staff / Discord.",
              "Le staff n'accorde qu'un cosmétique ou un confort déjà autorisé.",
              "Le ticket d'or boutique et le ticket Légendaire des caisses restent deux flux distincts.",
            ],
          },
        ],
      },
      {
        slug: "vote",
        title: "Vote et récompenses",
        summary:
          "/vote : sites, VoteParty, paliers. Cantox modéré, clé Vote, parfois quelques Couronnes. Les votes ne décident pas les classements.",
        related: ["caisses-cles", "cantox", "couronnes-boutique", "classements-saison"],
        sections: [
          {
            id: "sites",
            title: "Sites",
            list: [
              "Top-Serveurs, Serveur-Prive et ServeurListe restent les sites de vote.",
              "Récompense : Cantox modéré, clé Vote, éventuellement Couronnes en très faible quantité.",
            ],
            commands: [
              {
                syntax: "/vote",
                description: "Sites, VoteParty, paliers.",
              },
            ],
          },
          {
            id: "classements",
            title: "Votes et classements",
            paragraphs: [
              "Les votes ne déterminent pas les classements PvP, Économie ou Events. Pour le Build, les votes sont un bonus d'ambiance seulement, plafonné à 5 %.",
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "combat",
    name: "Combat",
    tagline: "PvP hors claim, guerres, sièges",
    description:
      "Respawn libre, loot selon le lieu, guerres déclarées par les joueurs, fenêtre 18h–22h, kit de siège et Cœur.",
    articles: [
      {
        slug: "mort-respawn",
        title: "Mort, respawn et loot",
        summary:
          "Respawn infini. Combat-tag 20 s. Keep inventory au Hub et en event. Transfert au tueur hors claim dans le Monde Build et en guerre pendant la fenêtre de siège.",
        featured: true,
        related: ["mondes", "guerre-siege", "primes-wanted", "claims-territoire"],
        sections: [
          {
            id: "respawn",
            title: "Respawn",
            paragraphs: [
              "Le respawn est infini. Saturation courte au respawn, confort uniquement.",
            ],
            list: [
              "PC et EC ne droppent jamais.",
              "Le coffre de royaume ne drop jamais.",
            ],
          },
          {
            id: "tag",
            title: "Combat-tag",
            tables: [
              {
                headers: ["Règle", "Valeur"],
                rows: [
                  ["Durée", "20 s"],
                  ["Téléportation de commande", "Bloquée"],
                  ["Fuite Hub", "Bloquée"],
                  ["Déconnexion", "Compte comme une mort. Le loot suit les règles du lieu."],
                ],
              },
            ],
          },
          {
            id: "loot",
            title: "Loot à la mort",
            tables: [
              {
                headers: ["Lieu / contexte", "Inventaire + armure + offhand"],
                rows: [
                  ["Event PvP (mini-jeu, tournoi, event global annoncé)", "Keep inventory"],
                  ["Hub", "Keep inventory"],
                  ["Monde Build hors claim, kill PvP", "Transfert au tueur"],
                  ["Guerre, kill PvP dans un claim d'un belligérant, pendant une fenêtre de siège", "Transfert au tueur"],
                  ["Monde Build, claim hors guerre", "Drop au sol. Propriétaire tout de suite ; les autres après 5 min"],
                  ["Monde Ressources", "Drop au sol, protection 5 min"],
                  ["Mort PvE, y compris hors claim, hors événements", "Drop au sol, protection 5 min"],
                ],
              },
            ],
            paragraphs: [
              "Transfert au tueur : inventaire du tueur, puis PC, puis EC, puis surplus au sol. Si le tueur est un mob ou l'environnement, drop au sol.",
              "Tu conserves ton inventaire pendant les événements du Monde Event.",
            ],
          },
        ],
      },
      {
        slug: "guerre-siege",
        title: "Guerre et siège",
        summary:
          "Déclaration mutuelle, casus belli, fenêtre 18h–22h. Pas de casse à la main. Kit de siège uniquement. Claims renforcés : kit de siège pendant la fenêtre. Cœur de royaume.",
        featured: true,
        related: ["claims-territoire", "mort-respawn", "metiers", "creer-gerer-royaume"],
        sections: [
          {
            id: "declaration",
            title: "Déclaration",
            paragraphs: [
              "Les joueurs déclarent. Le staff n'arbitre que les litiges. Une guerre mutuelle est requise hors casus belli.",
            ],
            list: [
              "Officier+ de A : /r war <B>.",
              "La déclaration reste en attente 15 min.",
              "Officier+ de B : /r war <A> pour accepter.",
              "Sans acceptation : expiration, pas de guerre.",
              "Annonce serveur et Discord.",
              "Coût : 25 000 Cantox banque, prélevé à l'acceptation des deux côtés.",
            ],
            commands: [
              {
                syntax: "/r war <royaume>",
                description: "Déclare ou accepte une guerre.",
              },
            ],
          },
          {
            id: "casus",
            title: "Casus belli",
            paragraphs: [
              "Nouveau : moins de 7 jours depuis la première connexion Saison 1, ou prestige joueur P0. Établi : ni l'un ni l'autre. Les grades internes et les Couronnes ne comptent pas.",
            ],
            list: [
              "Hors claim dans le Monde Build, en dehors des événements, un casus s'ouvre si un joueur Établi tue un joueur Nouveau d'un autre royaume.",
              "Il s'ouvre aussi si le même royaume tueur totalise 5 kills sur le même royaume victime en 24 h, victimes Établies comprises.",
              "Un kill Nouveau contre Nouveau, ou Établi contre Établi isolé, n'ouvre pas de casus.",
              "Le royaume victime a 24 h pour répondre.",
            ],
            commands: [
              {
                syntax: "/r war restitute",
                description: "Le tueur ou son royaume rend le stuff looté. Casus annulé.",
              },
              {
                syntax: "/r war accept-casus",
                description: "La guerre démarre sans acceptation de l'agresseur.",
              },
            ],
          },
          {
            id: "fenetre",
            title: "Pendant la guerre",
            list: [
              "Les claims des deux belligérants deviennent vulnérables uniquement pendant la fenêtre 18h00–22h00 Europe/Paris.",
              "Hors fenêtre : claims de nouveau protégés, PvP de claim coupé. Hors claim, le PvP reste ouvert 24 h/24 dans le Monde Build.",
              "Casse à la main interdite sur les blocs de claim ennemi.",
              "Pose de TNT vanilla, cristaux, wither, seaux pour grief : interdite.",
              "Destruction uniquement par le kit de siège.",
              "Claims renforcés : même règle, plus résistants. Ils ne tombent qu'au kit de siège, pendant la fenêtre.",
              "Patrimoine : indestructible.",
              "Coffre de royaume virtuel : intouchable.",
              "Pas de friendly fire dans son claim.",
              "Le fly de confort se coupe dès l'entrée en combat ou dès qu'une guerre est active dans le claim.",
            ],
          },
          {
            id: "kit",
            title: "Kit de siège",
            tables: [
              {
                headers: ["Item", "Coût indicatif", "Effet", "Contre"],
                rows: [
                  ["TNT sismique", "15 000 Cantox", "Explosion efficace contre pierre, obsidienne, eau. N'ouvre pas les coffres.", "Claim renforcé : 2 TNT sismiques pour le même volume qu'1 TNT sur claim normal"],
                  ["TNT thermique", "25 000 Cantox", "Affaiblit armures / résistance dans la zone 8 s. Pas un one-shot.", "S'éloigner. Claim renforcé : durée 4 s"],
                  ["Bélier de siège", "80 000 Cantox, réutilisable, 3 charges", "Canalisation 30 s sur un mur. Brèche 3×3. Destructible pendant la canalisation.", "Tuer le porteur. Claim renforcé : 45 s"],
                  ["Cœur de royaume", "100 000 Cantox à poser", "Bloc unique dans un claim du défenseur. 200 PV. Visible. Un seul Cœur actif par royaume.", "Le défendre"],
                ],
              },
            ],
            paragraphs: [
              "Achat : /shop catégorie Siège. Jamais en boutique Couronnes. Les Architectes ajoutent des PV au Cœur et des points de structure aux blocs de claim.",
            ],
          },
          {
            id: "deroulement",
            title: "Déroulement d'un siège",
            list: [
              "Guerre active et fenêtre ouverte.",
              "L'attaquant entre dans un claim ennemi.",
              "Il endommage le Cœur avec le kit. Le Cœur n'est pas cassable à la main.",
              "Cœur à 0 : brèche. Pendant 15 min, les coffres posés de ce claim et des claims adjacents du même royaume deviennent lootables. Les blocs restent soumis au kit.",
              "Un Cœur détruit se repose après 30 min, pour 50 000 Cantox banque.",
              "Un siège actif par couple attaquant / défenseur.",
              "Victoire de guerre : Cœurs détruits, capitulation adverse, ou paix.",
            ],
          },
          {
            id: "fin",
            title: "Fin de guerre",
            list: [
              "/r peace : mutuelle, 15 min.",
              "/r surrender : unilatérale, réparations banque vers banque, 50 000 Cantox par défaut.",
              "Après la guerre, les builds non protégés restent détruits. Le défenseur reconstruit. Pas de rollback automatique des claims ordinaires.",
              "Les chunks Patrimoine ne sont pas détruits.",
            ],
            commands: [
              {
                syntax: "/r peace <royaume>",
                description: "Propose ou accepte la paix.",
              },
              {
                syntax: "/r surrender <royaume>",
                description: "Capitule. Réparations prélevées en banque.",
              },
            ],
          },
        ],
      },
      {
        slug: "primes-wanted",
        title: "Primes wanted",
        summary:
          "Primes en Cantox, rôle chasseur, alertes de connexion, pings hors claim. Pas de ping dans le Hub ni dans un claim du royaume de la cible.",
        related: ["mort-respawn", "cantox", "guerre-siege"],
        sections: [
          {
            id: "fonctionnement",
            title: "Fonctionnement",
            list: [
              "Un joueur ou un officier pose une prime en Cantox, montant séquestré.",
              "Le staff peut poser une prime système.",
              "Rôle chasseur de primes : /wanted join et /wanted leave.",
              "Alertes connexion / déconnexion de la cible aux chasseurs inscrits.",
              "Si la cible n'est pas dans un claim de son royaume : ping de position périodique.",
              "Tuer la cible hors event verse la prime. En event keep-inventory, pas de prime.",
            ],
            commands: [
              {
                syntax: "/wanted",
                description: "Liste des primes.",
              },
              {
                syntax: "/wanted add",
                description: "Pose une prime.",
              },
              {
                syntax: "/wanted join",
                description: "Rejoint le rôle chasseur.",
              },
              {
                syntax: "/wanted leave",
                description: "Quitte le rôle chasseur.",
              },
            ],
          },
          {
            id: "pings",
            title: "Intervalle des pings",
            tables: [
              {
                headers: ["Prime", "Intervalle"],
                rows: [
                  ["Moins de 10 000", "10 min"],
                  ["10 000 – 49 999", "5 min"],
                  ["50 000 – 199 999", "2 min"],
                  ["200 000 et plus", "1 min"],
                ],
              },
            ],
            paragraphs: [
              "Pas de ping dans le Hub ni dans un claim du royaume de la cible.",
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "evenements",
    name: "Événements",
    tagline: "Le soir, le week-end, le chat",
    description:
      "Mini-jeux du soir, tournois, events aléatoires, KOTH d'event, quêtes, collections et métiers.",
    articles: [
      {
        slug: "events-royaume",
        title: "Events de royaume",
        summary:
          "Mini-jeux du soir, tournois du week-end, events aléatoires, KOTH uniquement en event. Keep inventory. Cantalame interdite.",
        featured: true,
        related: ["reactions-chat", "quetes-collections", "classements-saison", "cantalame"],
        sections: [
          {
            id: "moteur",
            title: "Participer",
            list: [
              "Planning, join, spectate, leave via /events.",
              "Keep inventory pendant les events PvP.",
              "Cantalame interdite : retirée à l'entrée, rendue à la sortie.",
              "Récompenses : Cantox, points Events, clés.",
            ],
            commands: [
              {
                syntax: "/events",
                description: "Liste, rejoint ou quitte un event.",
              },
            ],
          },
          {
            id: "soir",
            title: "Mini-jeux du soir",
            paragraphs: [
              "Créneau cible : 20h30–22h30 Europe/Paris, au moins 3 soirs par semaine. Types : arène PvP, parkour, dropper, KOTH d'event.",
            ],
          },
          {
            id: "weekend",
            title: "Tournois du week-end",
            paragraphs: [
              "Inscription via /events. Types : PvP, parkour, manhunt, LG UHC. Bracket ou points. Récompense classement Events.",
            ],
          },
          {
            id: "aleatoires",
            title: "Events aléatoires",
            list: [
              "Récolte via /recolte, minage, PvP global.",
              "PvP global : keep inventory, Cantalame interdite.",
              "Fenêtre de base : 10h–22h, max 9 par jour.",
            ],
            commands: [
              {
                syntax: "/recolte",
                description: "Dépose les ressources d'un event récolte.",
              },
            ],
          },
          {
            id: "koth",
            title: "KOTH",
            list: [
              "Le KOTH est un event / mini-jeu du soir, plus une farm permanente.",
              "Annonce, /events join, bossbar de progression.",
              "Majorité stricte : une égalité laisse le KOTH contesté.",
              "Durée d'event : 15 à 20 min, plusieurs captures possibles.",
              "Récompense : Cantox banque et points Events.",
              "Cantalame interdite.",
            ],
          },
        ],
      },
      {
        slug: "reactions-chat",
        title: "Réactions chat",
        summary:
          "Mot mélangé ou premier à casser. Fenêtre de base 10h–22h, max 9 par jour. Vocabulaire royaume.",
        related: ["events-royaume", "cantox", "profil-tags"],
        sections: [
          {
            id: "types",
            title: "Les deux épreuves",
            list: [
              "Mot mélangé : premier à écrire le mot correctement.",
              "Premier à casser : premier à casser le bloc annoncé.",
            ],
          },
          {
            id: "calendrier",
            title: "Calendrier",
            tables: [
              {
                headers: ["Paramètre", "Valeur de base"],
                rows: [
                  ["Fenêtre", "10h–22h Europe/Paris"],
                  ["Max / jour", "9"],
                ],
              },
            ],
          },
        ],
      },
      {
        slug: "recompenses-regulieres",
        title: "Récompenses régulières",
        summary:
          "/daily : 1 000 Cantox, sans bonus payant. Votes, quêtes et events complètent le quotidien.",
        related: ["cantox", "vote", "quetes-collections", "prestige"],
        sections: [
          {
            id: "daily",
            title: "Daily",
            paragraphs: [
              "Une fois par jour : 1 000 Cantox pour tout joueur. Aucun grade payant n'augmente ce montant. Le confort payant passe par les Couronnes ou le prestige.",
            ],
            commands: [
              {
                syntax: "/daily",
                description: "Réclame 1 000 Cantox.",
                note: "Alias : /journalier. Aussi en Discord si le compte est lié.",
              },
            ],
          },
          {
            id: "autres",
            title: "Autres rendez-vous",
            list: [
              "/vote : Cantox, clé Vote, parfois quelques Couronnes.",
              "Quêtes journalières, hebdomadaires, mensuelles.",
              "Events du soir et VoteParty.",
            ],
          },
        ],
      },
      {
        slug: "quetes-collections",
        title: "Quêtes et collections",
        summary:
          "Quêtes journalières, hebdomadaires, mensuelles, plus saisonnières optionnelles. Solo et royaume. Collections : agriculture, minage, mobs, distance, temps de jeu, commerce.",
        related: ["prestige", "events-royaume", "metiers", "vie-de-royaume"],
        sections: [
          {
            id: "quetes",
            title: "Quêtes",
            list: [
              "Journalières, hebdomadaires, mensuelles. Saisonnières conservées en plus, optionnelles.",
              "Solo et royaume.",
              "Récompenses : Cantox, clés, prestige. Pas d'item PvP exclusif.",
            ],
            commands: [
              {
                syntax: "/quetes",
                description: "Quêtes solo.",
              },
              {
                syntax: "/quetes fac",
                description: "Quêtes de royaume.",
              },
            ],
          },
          {
            id: "collections",
            title: "Collections",
            paragraphs: [
              "Catégories : agriculture, minage, mobs, distance, temps de jeu, commerce. Paliers réclamables. Prestige joueur et clés.",
            ],
            commands: [
              {
                syntax: "/collections",
                description: "Ouvre les collections.",
              },
            ],
          },
        ],
      },
      {
        slug: "metiers",
        title: "Métiers",
        summary:
          "Trois métiers : Architecte, Négociant, Chevalier. Premier choix gratuit. Changement 2 500 Cantox et 6 h. Plafond 5 membres pour le bonus de royaume.",
        related: ["guerre-siege", "claims-territoire", "creer-gerer-royaume", "quetes-collections"],
        sections: [
          {
            id: "choix",
            title: "Choisir un métier",
            list: [
              "Exactement trois métiers.",
              "Premier choix gratuit.",
              "Changement : 2 500 Cantox et 6 h, interdit en combat.",
              "Plafond : 5 membres comptent pour le bonus de royaume. Un 6e n'ajoute rien.",
            ],
            commands: [
              {
                syntax: "/r metier",
                description: "Choisit ou consulte le métier.",
                note: "Alias : /f metier",
              },
            ],
          },
          {
            id: "effets",
            title: "Effets",
            tables: [
              {
                headers: ["Métier", "Effet Saison 1"],
                rows: [
                  ["Architecte", "Siège : le Cœur gagne +20 PV par Architecte (max +100). Blocs de claim : +1 coup de kit requis par Architecte, max +3. Hors siège : aucun bonus."],
                  ["Négociant", "−4 % par Négociant, max −20 %, sur : taxe de territoire, coût de claim renforcé, taxe HDV des membres. Aucune création de monnaie."],
                  ["Chevalier", "Monde Build hors claim et Monde Event. +3 % dégâts / −2 % dégâts reçus par Chevalier, max +15 % / −10 %. Jamais dans un claim, jamais vendu, jamais lié aux Couronnes."],
                ],
              },
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "items",
    name: "Items",
    tagline: "Outils, lame, armure, spawners, caisses",
    description:
      "Items custom Saison 1, spawners à cadence 8 s, caisses et clés. Le shop Items custom vend outils, Cantalame, Statio-Lytras et clés en Couronnes.",
    articles: [
      {
        slug: "items-forges",
        title: "Outils forgés",
        summary:
          "Cantaxe, Pickantaxe, Multi-Cantool. Shift + clic droit change le mode de Pickantaxe. Non désenchantables, non modifiables à l'enclume.",
        featured: true,
        related: ["cantalame", "armure-du-garde", "spawners", "caisses-cles"],
        sections: [
          {
            id: "catalogue",
            title: "Familles conservées",
            tables: [
              {
                headers: ["Item", "Règle Saison 1"],
                rows: [
                  ["Cantaxe Fer / Diamant / Netherite", "Coupe un arbre entier, bois, melons, pastèques"],
                  ["Pickantaxe 1x1 / 3x3 / 5x5 / 7x7, trois matériaux", "Shift + clic droit change le mode. One-shot pierre et blocs de pioche hors minerais"],
                  ["Multi-Cantool", "Outil polyvalent, bascule visuelle"],
                  ["Armure du Garde", "Set 4 pièces, confort et lisibilité. Bonus de combat éventuels désactivés hors claim, en guerre et pendant les événements s'ils donnent un avantage PvP"],
                  ["Cantalame", "Voir l'article dédié"],
                  ["Statio-Lytras", "Consommable : clic droit, vol libre 15 min. Non équipable. Très rare en Cadeau du Roi, aussi au /shop custom"],
                ],
              },
            ],
            paragraphs: [
              "Les items custom restent non désenchantables et non modifiables à l'enclume. Le kit de départ ne contient ni Pickantaxe, ni spawner, ni Cantalame. Cantaxe, Pickantaxe, Multi-Cantool, Cantalame et Statio-Lytras s'achètent aussi au /shop custom.",
            ],
          },
        ],
      },
      {
        slug: "cantalame",
        title: "Cantalame",
        summary:
          "Kills de joueurs uniques, jusqu'à 100. −1 kill si le porteur meurt avec la lame. Interdite dans tous les events. Autorisée hors claim dans le Monde Build et en guerre, hors événements.",
        related: ["items-forges", "events-royaume", "mort-respawn"],
        sections: [
          {
            id: "regles",
            title: "Règles Saison 1",
            list: [
              "Chaque UUID victime compte une seule fois sur toute la durée de vie de la lame. Récidive sur la même victime : aucun incrément.",
              "Monte jusqu'à 100 kills uniques, paliers d'enchants.",
              "Si le porteur meurt avec la Cantalame dans l'inventaire : −1 kill.",
              "Interdite dans tous les events : mini-jeux, tournois, events PvP, KOTH d'event. Confiscation temporaire à l'entrée, rendue à la sortie.",
              "Autorisée hors claim dans le Monde Build et en guerre, hors événements.",
              "Vendue au shop Items custom pour 1 000 Couronnes (`/shop custom`).",
            ],
          },
        ],
      },
      {
        slug: "armure-du-garde",
        title: "Armure du Garde",
        summary:
          "Set 4 pièces. Effets de confort et de lisibilité. Tout bonus qui donnerait un avantage PvP est désactivé hors claim, en guerre et pendant les événements.",
        related: ["items-forges", "guerre-siege", "events-royaume"],
        sections: [
          {
            id: "regle",
            title: "Règle Saison 1",
            paragraphs: [
              "L'Armure du Garde reste un set 4 pièces. Les effets visent le confort et la lisibilité. Si un bonus augmente les dégâts ou un autre avantage de combat, il est retiré hors claim, en guerre et pendant les événements.",
            ],
          },
        ],
      },
      {
        slug: "spawners",
        title: "Spawners Cantale",
        summary:
          "Palier N spawn N mobs toutes les 8 secondes. T8 = 8 mobs / 8 s = 1 mob par seconde. Silk Touch récupère le stack. Explosion : destruction sans drop.",
        related: ["claims-territoire", "cantox", "caisses-cles", "items-forges"],
        sections: [
          {
            id: "cadence",
            title: "Cadence",
            paragraphs: [
              "Formule Saison 1 : palier N spawn N mobs toutes les 8 secondes. T8 atteint 1 mob par seconde.",
            ],
            tables: [
              {
                headers: ["Palier", "Mobs / cycle", "Intervalle", "Débit"],
                rows: [
                  ["T1", "1", "8 s", "7,5 / min"],
                  ["T2", "2", "8 s", "15 / min"],
                  ["T3", "3", "8 s", "22,5 / min"],
                  ["T4", "4", "8 s", "30 / min"],
                  ["T5", "5", "8 s", "37,5 / min"],
                  ["T6", "6", "8 s", "45 / min"],
                  ["T7", "7", "8 s", "52,5 / min"],
                  ["T8", "8", "8 s", "60 / min = 1 mob / s"],
                ],
              },
            ],
          },
          {
            id: "regles",
            title: "Règles",
            list: [
              "Prix shop / HDV élevés : puits majeur. T1 : ordre 250 000 Cantox et plus, recalibrable.",
              "Stack jusqu'au palier 8.",
              "Silk Touch : récupère le stack au palier actuel. Shift + casser avec Silk Touch : même récupération.",
              "Sans Silk Touch : aucun drop.",
              "Explosion, y compris TNT de siège : destruction sans drop.",
              "Golem de fer : intervalle ×2.",
              "Pose dans les claims du royaume, y compris claims renforcés. Permission SPAWNERS.",
              "Jamais vendus en boutique Couronnes.",
            ],
          },
        ],
      },
      {
        slug: "caisses-cles",
        title: "Caisses et clés",
        summary:
          "Cinq raretés : Vote, Rare, Épique, Mythique, Légendaire. Distinctes des raretés boutique Couronnes. Ticket Discord pour la caisse Légendaire.",
        featured: true,
        related: ["vote", "items-forges", "couronnes-boutique", "spawners"],
        sections: [
          {
            id: "types",
            title: "Types",
            paragraphs: [
              "Les raretés de caisses sont distinctes des raretés boutique Couronnes. La caisse Vote n'est pas un palier Commun.",
            ],
            tables: [
              {
                headers: ["Caisse", "Obtention typique"],
                rows: [
                  ["Vote", "Votes, tutoriel"],
                  ["Rare", "Quêtes, paliers, events"],
                  ["Épique", "Quêtes, events, collections"],
                  ["Mythique", "Paliers hauts, events"],
                  ["Légendaire", "Ticket Discord, choix staff"],
                ],
              },
            ],
          },
          {
            id: "sources",
            title: "Clés",
            list: [
              "Votes, quêtes, classement PvP, events, collections.",
              "Jamais d'achat de clé contre argent réel si le contenu peut donner un avantage de jeu.",
              "Cadeau du Roi, clef rare, clef épique et clef mythique s'achètent en Couronnes au /shop custom.",
            ],
          },
          {
            id: "stations",
            title: "Stations au Hub",
            list: [
              "Cadeau du Roi : clic droit sur la boîte aux lettres en tenant le courrier.",
              "Trésor Public : clic droit sur le coffre du Hub avec la clef.",
              "Médaille du Tournoi : clic droit sur l'autel.",
              "Pièce Mythique : jeter la pièce dans l'eau de la fontaine.",
              "Ticket Légendaire : clic droit, sans station.",
            ],
          },
          {
            id: "butin",
            title: "Butin",
            list: [
              "Cantox, items vanilla, spawners à faibles chances, cosmétiques.",
              "Le Cadeau du Roi peut donner une Statio-Lytras, très rarement.",
              "À partir de l'Épique, une caisse crédite des Couronnes sur le solde unique : Rare 1, Épique 2, Mythique 3, Légendaire 5. Elle ne donne pas de jetons de rareté Couronne.",
            ],
          },
          {
            id: "legendaire",
            title: "Caisse Légendaire",
            paragraphs: [
              "La caisse Légendaire conserve le ticket Discord. Ce ticket n'est pas un achat boutique. La récompense suit les tables de caisses autorisées, jamais un avantage PvP ou d'event. Un article boutique Légendaire passe par le ticket d'or.",
            ],
            commands: [
              {
                syntax: "/crate",
                description: "Aperçu des caisses. Ouverture aux stations du Hub.",
                note: "/crate preview",
              },
            ],
          },
        ],
      },
    ],
  },
  {
    slug: "autre",
    name: "Autre",
    tagline: "Coffres, Discord, profil",
    description:
      "Coffres privés, AFK, clear-lag, liaison Discord, site cantale.world, profil et pass cosmétique.",
    articles: [
      {
        slug: "coffres-inventaires",
        title: "Coffres et inventaires",
        summary:
          "/pc virtuel, /ec à distance. Tailles selon prestige joueur ou abonnement Couronnes, le plus élevé des deux. PC et EC ne droppent jamais.",
        related: ["prestige", "grades-permissions", "couronnes-boutique", "mort-respawn"],
        sections: [
          {
            id: "pc-ec",
            title: "/pc et /ec",
            tables: [
              {
                headers: ["Palier", "/pc", "/ec"],
                rows: [
                  ["P0", "27 slots", "27 slots"],
                  ["P2", "36 slots", "27 slots"],
                  ["P3", "36 slots", "54 slots"],
                  ["P4", "54 slots + 2e PC 27", "54 slots"],
                  ["P5", "2e PC 54", "54 slots"],
                  ["P6", "3e PC", "54 slots"],
                ],
              },
            ],
            list: [
              "/pc ne drop jamais.",
              "Tailles : prestige joueur ou abonnement Couronnes, le plus élevé des deux.",
              "À l'expiration de l'abonnement, le surplus de PC est inaccessible 14 jours puis déplacé, jamais détruit tout de suite.",
            ],
            commands: [
              {
                syntax: "/pc",
                description: "Coffre privé virtuel.",
                note: "/pc2, /pc3 selon paliers",
              },
              {
                syntax: "/ec",
                description: "Enderchest à distance.",
              },
            ],
          },
        ],
      },
      {
        slug: "afk-clearlag",
        title: "AFK et clear-lag",
        summary:
          "Kick AFK selon le grade. Clear-lag 180 s. Items de mort protégés 5 min.",
        related: ["mort-respawn", "grades-permissions"],
        sections: [
          {
            id: "afk",
            title: "AFK",
            paragraphs: [
              "Le kick AFK reste actif. Les timeouts suivent le grade.",
            ],
          },
          {
            id: "clearlag",
            title: "Clear-lag",
            list: [
              "Clear-lag : 180 s.",
              "Les objets tombés au sol à la mort sont protégés 5 min. En PvP hors claim dans le Monde Build ou pendant un siège, le butin est transféré au tueur.",
              "Gouverneur TPS conservé.",
            ],
          },
        ],
      },
      {
        slug: "discord-site",
        title: "Discord et site",
        summary:
          "Liaison /link. Site cantale.world via Discord. Vocabulaire Royaume. Bedrock supporté. Relais guerres, casus belli, wanted, events.",
        related: ["profil-tags", "commandes-joueur", "vie-de-royaume", "identite-saison-1"],
        sections: [
          {
            id: "liaison",
            title: "Liaison Discord",
            list: [
              "En jeu : /link génère un code.",
              "Sur Discord : /link avec le code et le pseudo Minecraft.",
              "Bedrock : UUID Floodgate distinct, liaison /link comme Java.",
              "/unlink pour délier.",
            ],
            commands: [
              {
                syntax: "/link",
                description: "Génère le code de liaison.",
              },
              {
                syntax: "/unlink",
                description: "Délie le compte Discord.",
              },
            ],
          },
          {
            id: "relais",
            title: "Ce que Discord relaie",
            list: [
              "Chat, guerres, casus belli, wanted, events, sanctions, VoteParty.",
              "Tickets support, ticket Légendaire des caisses, ticket d'or boutique.",
            ],
          },
          {
            id: "site",
            title: "Site cantale.world",
            list: [
              "Connexion Discord sur /connexion.",
              "Classements des 4 tableaux de royaumes.",
              "Fiches royaume : prestige, claims, diplomatie.",
              "Boutique Couronnes : cosmétiques et confort, raretés Commun à Mythique, Légendaire via ticket d'or.",
              "Votes, wiki, règlement.",
              "Bedrock supporté. Minimap officielle : Java uniquement.",
            ],
          },
        ],
      },
      {
        slug: "profil-tags",
        title: "Profil, tags et pass",
        summary:
          "/profile : stats, tags cosmétiques, scoreboard. /pass : piste gratuite et piste Couronnes, aucun avantage de jeu.",
        related: ["discord-site", "commandes-joueur", "couronnes-boutique", "events-royaume"],
        sections: [
          {
            id: "profil",
            title: "Profil",
            paragraphs: [
              "Le profil rassemble tags, réglages et statistiques. Le scoreboard affiche Cantox, royaume, prestige, event actif. Il est désactivable.",
            ],
            commands: [
              {
                syntax: "/profile [joueur]",
                description: "Ouvre le profil.",
              },
            ],
          },
          {
            id: "pass",
            title: "Pass cosmétique",
            list: [
              "Piste gratuite et piste Couronnes.",
              "Aucun avantage de jeu.",
              "Cosmétiques conservés au soft reset.",
            ],
            commands: [
              {
                syntax: "/pass",
                description: "Ouvre le pass de saison.",
              },
              {
                syntax: "/tag",
                description: "Tag cosmétique.",
              },
            ],
          },
          {
            id: "hud",
            title: "Bossbar et actionbar",
            list: [
              "Bossbar : combat-tag, event, guerre, KOTH, VoteParty.",
              "Actionbar : entrée / sortie de claim, claim renforcé, zone PvP hors claim.",
            ],
          },
        ],
      },
    ],
  },
];

export interface WikiArticleRef {
  category: WikiCategory;
  article: WikiArticle;
}

export function getCategory(slug: string): WikiCategory | undefined {
  return WIKI_CATEGORIES.find((category) => category.slug === slug);
}

export function getArticle(
  categorySlug: string,
  articleSlug: string,
): WikiArticleRef | undefined {
  const category = getCategory(categorySlug);
  const article = category?.articles.find((entry) => entry.slug === articleSlug);
  return category && article ? { category, article } : undefined;
}

export function getAllArticles(): WikiArticleRef[] {
  return WIKI_CATEGORIES.flatMap((category) =>
    category.articles.map((article) => ({ category, article })),
  );
}

export function findArticleBySlug(slug: string): WikiArticleRef | undefined {
  return getAllArticles().find(({ article }) => article.slug === slug);
}

export function getFeaturedArticles(): WikiArticleRef[] {
  return getAllArticles().filter(({ article }) => article.featured);
}

export function getRelatedArticles(article: WikiArticle): WikiArticleRef[] {
  return (article.related ?? [])
    .map((slug) => findArticleBySlug(slug))
    .filter((ref): ref is WikiArticleRef => ref !== undefined);
}

export function getArticleHref(ref: WikiArticleRef): string {
  return `/wiki/${ref.category.slug}/${ref.article.slug}`;
}

export interface WikiSearchEntry {
  title: string;
  summary: string;
  categoryName: string;
  href: string;
  /** Titre + résumé + contenu complet, pour la recherche plein texte. */
  text: string;
}

export function getSearchIndex(): WikiSearchEntry[] {
  return getAllArticles().map((ref) => {
    const { category, article } = ref;
    const body = article.sections
      .map((section) =>
        [
          section.title,
          ...(section.paragraphs ?? []),
          ...(section.list ?? []),
          ...(section.tables ?? []).flatMap((table) => [
            table.caption ?? "",
            ...table.headers,
            ...table.rows.flat(),
          ]),
          ...(section.commands ?? []).map(
            (command) =>
              `${command.syntax} ${command.description} ${command.note ?? ""}`,
          ),
        ].join(" "),
      )
      .join(" ");
    return {
      title: article.title,
      summary: article.summary,
      categoryName: category.name,
      href: getArticleHref(ref),
      text: `${article.title} ${article.summary} ${body}`,
    };
  });
}
