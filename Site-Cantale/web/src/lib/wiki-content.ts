/**
 * Contenu du wiki CANTALE — source de vérité typée.
 * Les règles de jeu suivent le plugin Saison 1 et les retours de jeu S1.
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
      "Apprends à rejoindre Cantale, à choisir ton monde et à fonder ton royaume. Tu trouveras aussi les règles de la saison et le détail des classements.",
    articles: [
      {
        slug: "identite-saison-1",
        title: "Bien débuter sur Cantale",
        summary:
          "Tu peux jouer sur Java ou Bedrock avec tes amis, même si vous utilisez des éditions différentes. Connecte-toi à play.cantale.world.",
        featured: true,
        related: ["mondes", "prestige", "commandes-joueur", "mort-respawn"],
        sections: [
          {
            id: "connexion",
            title: "Rejoindre",
            paragraphs: [
              "Ajoute play.cantale.world à ta liste de serveurs. Cantale fonctionne sous Paper 26.3 avec Java 25.",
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
              "Sur Bedrock, utilise /r map pour repérer les claims. Un message t’indique quand tu entres sur les terres d’un royaume ou que tu en sors.",
              "Sur Java, le mod Fabric Braise est facultatif. B ouvre ton accueil, M la carte et N la minicarte. Le bouton Classique te ramène au menu d’inventaire.",
              "Dans /profile, choisis si ta fortune apparaît sur ton profil et au classement individuel. Elle reste privée par défaut.",
              "Les autres mini-cartes, dont JourneyMap, Xaero et VoxelMap, sont interdites.",
              "À la connexion, tu peux accepter ou refuser le pack de ressources. Sans le pack, tu reconnaîtras les objets personnalisés à leur nom, à leur description et à leur matériau.",
            ],
          },
          {
            id: "piliers",
            title: "Que faire dans ton royaume ?",
            paragraphs: [
              "Tu peux créer ton royaume en solo ou rejoindre celui de tes amis. Pour contribuer, choisis ce qui te plaît.",
            ],
            list: [
              "Dans le Build, revendique un terrain pour construire ta base ou agrandir ton village.",
              "Pour le PvP, rejoins la Warzone, chasse les primes ou défends ton royaume pendant un siège.",
              "Pour gagner des Cantox, récolte des ressources et vends-les au shop ou à l’hôtel des ventes.",
            ],
          },
          {
            id: "vocabulaire",
            title: "Les mots du jeu",
            tables: [
              {
                headers: ["Terme", "Sens"],
                rows: [
                  ["Royaume", "Tu peux le créer en solo ou avec des amis. Utilise /r ou son alias /f pour le gérer."],
                  ["Cantox", "Monnaie que tu gagnes en jouant et que tu dépenses au shop ou à l’hôtel des ventes."],
                  ["Couronnes", "Solde commun aux cosmétiques et au confort."],
                  ["Prestige joueur", "Ton niveau personnel. Il améliore par exemple la capacité de tes coffres, sans bonus en PvP."],
                  ["Prestige royaume", "Le niveau collectif qui détermine les limites de terrains, de homes, de warps et de boutiques."],
                  ["Claim renforcé", "Un terrain dont les défenses ne peuvent être détruites qu’avec un kit de siège pendant les heures de siège."],
                  ["Patrimoine", "Chunk de build exceptionnel protégé par le staff, indestructible même en guerre."],
                  ["Cœur de royaume", "Le bloc que ton royaume doit protéger pendant un siège."],
                ],
              },
            ],
          },
          {
            id: "onboarding",
            title: "Première connexion",
            list: [
              "Tu arrives au Hub avec un kit de départ.",
              "Il contient des outils en pierre, 16 pains, un lit, 16 torches, un bateau et le guide du serveur.",
              "Tu commences avec 10 000 Cantox.",
              "Tu peux choisir de télécharger le pack de ressources du serveur.",
              "Tape /guide pour suivre le tutoriel et /lang fr ou /lang en pour changer de langue.",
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
          "Le Hub, le Monde Build, le Monde Ressources et la Warzone sont accessibles avec /mondes. La Warzone est le seul monde où le PvP est ouvert en permanence.",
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
                  ["Monde Build", "Bases, villages et royaumes", "Événement PvP global ou territoire en guerre pendant la fenêtre de siège", "Oui, royaumes uniquement", "Activée"],
                  ["Monde Ressources", "Mine, récolte, exploration", "Interdit", "Aucun", "Activée"],
                  ["Warzone", "Combats et chasse aux primes", "Ouvert 24 h/24", "Aucun", "Activée"],
                ],
              },
            ],
            paragraphs: [
              "Les portails sont désactivés au Hub. Le Nether et l’End ne permettent pas les claims.",
              "Les mini-jeux et tournois ont leurs propres règles. Utilise /event join pour participer ou /event spectate pour les regarder.",
            ],
          },
          {
            id: "hub",
            title: "Hub",
            list: [
              "Pas de PvP, pas de faim. Construction joueur interdite hors zones staff.",
              "/spawn ramène ici.",
              "Les huit PNJ proposent le guide, les quêtes, les collections, le commerce, les enchères, les événements, les primes et le change.",
            ],
          },
          {
            id: "build",
            title: "Monde Build",
            list: [
              "Claims par chunk, uniquement dans ce monde.",
              "Un étranger ne pose pas, ne casse pas, n'ouvre pas les conteneurs d'un claim.",
              "Hors claim, le PvP est désactivé sauf pendant un événement PvP global. La bordure du monde s’agrandit avec le nombre de joueurs.",
              "Dans un claim, le PvP est limité aux fenêtres de siège en guerre et aux événements PvP globaux.",
              "/rtp autorisé hors claims.",
            ],
          },
          {
            id: "ressources",
            title: "Monde Ressources",
            list: [
              "PvP interdit. Pas de claims ni de homes personnels.",
              "Mine et récolte sur 528 × 528 blocs. Les coffres de farm sont autorisés. Les filons se renouvellent toutes les 6 heures. Consulte le décompte dans /mondes.",
              "Il n’y a ni Cœur de royaume ni siège dans ce monde.",
            ],
          },
          {
            id: "warzone",
            title: "Warzone",
            list: [
              "Entre avec /mondes warzone. La zone mesure 528 × 528 blocs, sans claim ni home personnel. Les gisements rares se renouvellent toutes les 12 heures.",
              "Le PvP est ouvert 24 h/24, même en dehors des heures de siège. Lors d’une élimination PvP ordinaire, le vainqueur récupère le butin.",
              "Un combat entre deux royaumes peut déclencher un casus belli. Les règles des zones protégées et des sessions encadrées restent prioritaires.",
              "La chasse aux primes se consulte avec /wanted. Le KOTH est réservé aux événements annoncés.",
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
                note: "Aucune destination au Hub ou en Warzone.",
              },
            ],
          },
        ],
      },
      {
        slug: "prestige",
        title: "Prestige joueur et prestige royaume",
        summary:
          "Ton prestige personnel va de P0 à P6. Celui du royaume va de R0 à R5 et détermine combien de terrains, de homes, de warps et de boutiques vous pouvez avoir. Au départ, ton royaume dispose de 40 claims.",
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
              "Une quête solo rapporte 40 points et /daily en donne 25. Pour monter de rang, réunis les points, les quêtes rares et les collections demandées puis confirme le paiement avec /prestige. Les points supplémentaires sont conservés.",
            ],
            tables: [
              {
                caption: "Conditions de promotion personnelle",
                headers: ["Rang", "Points", "Cantox", "Quêtes rares", "Collections"],
                rows: [
                  ["P1", "500", "5 000", "1", "1 catégorie au palier 1"],
                  ["P2", "1 500", "15 000", "3", "2 catégories au palier 1"],
                  ["P3", "3 500", "40 000", "6", "3 catégories au palier 2"],
                  ["P4", "7 000", "90 000", "12", "4 catégories au palier 2"],
                  ["P5", "12 000", "175 000", "20", "5 catégories au palier 3"],
                  ["P6", "20 000", "350 000", "32", "6 catégories au palier 4"],
                ],
              },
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
              "Au rang P6, tu débloques le vol sur les terres de ton royaume.",
              "Un joueur payant n'obtient aucun avantage PvP.",
              "Les plafonds de vente quotidienne au shop scalent avec le prestige joueur.",
            ],
          },
          {
            id: "royaume",
            title: "Prestige royaume",
            paragraphs: [
              "Chaque quête de royaume remportée vaut 50 points. Les victoires longues concernent les quêtes hebdomadaires, mensuelles et saisonnières. Le chef confirme le paiement depuis la banque dans /r prestige.",
            ],
            tables: [
              {
                caption: "Conditions de promotion du royaume",
                headers: ["Rang", "Points", "Chunks détenus", "Victoires longues", "Cantox"],
                rows: [
                  ["R1", "200", "2", "0", "25 000"],
                  ["R2", "600", "4", "1", "75 000"],
                  ["R3", "1 400", "8", "2", "175 000"],
                  ["R4", "2 800", "12", "4", "350 000"],
                  ["R5", "5 000", "16", "8", "750 000"],
                ],
              },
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
              "Le coffre de royaume est un inventaire virtuel. Même en guerre, tes adversaires ne peuvent pas le piller.",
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
          "Pendant 90 jours, ton royaume progresse dans quatre classements, PvP, Build, Économie et Events. Tu gardes tes cosmétiques et tes Couronnes à la clôture.",
        related: ["prestige", "events-royaume", "cantox", "identite-saison-1"],
        sections: [
          {
            id: "tableaux",
            title: "Quatre classements de royaume",
            paragraphs: [
              "Pour suivre les résultats, tape /top en jeu ou ouvre la page Classements du site. Tu peux consulter tes statistiques personnelles sur ton profil.",
            ],
            tables: [
              {
                headers: ["Classement", "Score", "Votes"],
                rows: [
                  ["PvP", "Éliminations en Warzone, victoires de siège, primes, victoires tournois PvP", "Jusqu’à 5 % du score"],
                  ["Build", "Grille staff : originalité, technique, taille, finition (chacun /25, total /100)", "Jusqu’à 5 % du score"],
                  ["Économie", "Cantox cumulés banque + membres, anti-transferts fictifs", "Jusqu’à 5 % du score"],
                  ["Events", "Mini-jeux du soir, events aléatoires, tournois week-end", "Jusqu’à 5 % du score"],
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
                description: "Affiche le jour de saison ainsi que le jour et l’heure du monde Minecraft.",
              },
            ],
          },
          {
            id: "duree",
            title: "Durée",
            paragraphs: [
              "Une saison dure 90 jours. Utilise /saison pour consulter le jour de saison et la date de fin, à l’heure de Paris. La remise à zéro a lieu quand l’équipe clôture la saison.",
            ],
          },
          {
            id: "soft-reset",
            title: "Que devient ta progression à la clôture ?",
            list: [
              "Tu gardes tes Couronnes et tes cosmétiques.",
              "Ton solde revient à 10 000 Cantox. Les banques des royaumes et l’hôtel des ventes sont vidés.",
              "Les prestiges des joueurs et des royaumes, les quêtes et les classements des royaumes repartent à zéro.",
              "La progression des collections et l’historique des paliers réclamés sont réinitialisés. Certains compteurs sont ensuite recalculés à partir de tes statistiques de jeu.",
              "Le serveur archive les mondes avant la remise à zéro.",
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
    tagline: "Se déplacer, gérer son royaume et commercer",
    description:
      "Retrouve les commandes pour te déplacer, vendre tes ressources et suivre ton prestige. La rubrique Royaumes détaille les commandes de /r.",
    articles: [
      {
        slug: "commandes-joueur",
        title: "Commandes joueur",
        summary:
          "Pour commencer, /mondes ouvre la liste des mondes, /guide lance le tutoriel et /r donne accès aux commandes du royaume.",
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
                syntax: "/mondes warzone",
                description: "Rejoint le point d’arrivée de la Warzone, avec PvP permanent.",
              },
              {
                syntax: "/event join",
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
                syntax: "/cook",
                description: "VIP et GOAT peuvent cuire la pile ordinaire en main principale, sans expérience ni progression de quête. Indisponible en combat, en événement et pendant un échange.",
              },
              {
                syntax: "/fly temps",
                description: "Consulte le temps de vol restant des Statio-Lytras.",
              },
              {
                syntax: "/fly",
                description: "Vol dans les claims de ton royaume si tu y as accès. Quitter tes terres coupe le vol. Le temps des Statio-Lytras continue de défiler.",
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
          "Tape /spawn pour retourner au Hub ou /rtp pour trouver un endroit au hasard dans le Build ou le monde Ressources. La téléportation prend 3 secondes. Attends 30 secondes entre deux téléportations et 5 minutes entre deux /rtp.",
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
                  ["/rtp", "Monde Build ou Monde Ressources", "Jamais au Hub ni en Warzone"],
                  ["/mondes", "Hub, Build, Ressources, Event", "GUI ou argument"],
                  ["/mondes warzone", "Warzone", "PvP 24 h/24, sans claim"],
                  ["/event join", "Événement en cours", "/event spectate pour observer"],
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
              "L’invitation dure 60 secondes. Clique dans le chat ou utilise /trade accept ou /trade decline. /tpaccept (alias /tpyes) et /tpdeny (alias /tpno).",
              "Rejoins la Warzone avec /mondes warzone. La téléportation aléatoire y est désactivée.",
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
          "Ton grade détermine le nombre de homes que tu peux enregistrer. La récompense de /daily reste de 1 000 Cantox pour tout le monde.",
        related: ["prestige", "coffres-inventaires", "couronnes-boutique", "commandes-joueur"],
        sections: [
          {
            id: "confort",
            title: "D'où vient le confort",
            paragraphs: [
              "Tu disposes de 3 homes sans grade, de 5 avec Aventurier, de 8 avec VIP et de 13 avec GOAT. Ton prestige personnel influe sur tes coffres, tes ventes à l’HDV, /feed et le vol sur tes terres. Au niveau P6, tu peux vendre 22 types d’objets à l’HDV. Les grades ne donnent aucun bonus de combat, y compris pour le staff.",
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
    tagline: "Territoires, membres et alliances",
    description:
      "Avec /r, tu peux fonder un royaume, protéger tes terres et choisir qui peut gérer la banque ou ouvrir une boutique. Les mêmes commandes fonctionnent avec /f.",
    articles: [
      {
        slug: "creer-gerer-royaume",
        title: "Créer et gérer son royaume",
        summary:
          "Tu peux créer ton royaume gratuitement avec /r create, même en solo. Tu disposes de 40 claims au départ. Utilise /r perms pour gérer les permissions et /r ally pour proposer une alliance.",
        featured: true,
        related: ["claims-territoire", "vie-de-royaume", "prestige", "guerre-siege"],
        sections: [
          {
            id: "creation",
            title: "Création",
            list: [
              "Un seul joueur sans royaume suffit. Choisis une parcelle libre dans le Monde Build.",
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
              "Dans /r perms, choisis un grade ou compare les droits dans le tableau. La confirmation indique le grade concerné. Le Chef garde tous les droits.",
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
          "Tu peux revendiquer des terrains dans le monde Build. Ton royaume commence avec 40 claims. Le prestige augmente cette limite et te permet de renforcer certains terrains.",
        related: ["creer-gerer-royaume", "guerre-siege", "prestige", "spawners"],
        sections: [
          {
            id: "regles",
            title: "Règles de claim",
            list: [
              "Uniquement dans le Monde Build.",
              "Par défaut, les joueurs extérieurs au royaume ne peuvent pas piller tes coffres ni détruire tes constructions.",
              "Dans un claim, le PvP est limité aux fenêtres de siège en guerre et aux événements PvP globaux.",
              "En dehors des claims, seuls les événements PvP globaux ouvrent le combat dans le Monde Build.",
              "Nombre max de claims = prestige royaume. R0 = 40.",
              "Au-delà de 15 claims, la banque paie chaque jour 5 Cantox par claim avant réduction des Négociants. En cas d’impayé, tu as 24 h pour alimenter la banque.",
              "Si le solde reste insuffisant, le royaume perd jusqu’à cinq claims par jour, les ordinaires les plus récents d’abord. Le patrimoine est protégé. Le royaume conserve au moins 15 claims.",
              "Après un retrait, le prochain paiement attend l’échéance suivante. Le royaume peut à nouveau s’étendre dès qu’une échéance est payée ou exonérée.",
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
          "Écris aux membres avec /rc et partage tes points de téléportation avec /rw. Le prestige du royaume fixe le nombre de homes, de warps et de boutiques.",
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
              "La capacité du coffre de royaume augmente avec le prestige. Les autres royaumes ne peuvent pas le piller.",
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
      "Tu échanges des Cantox au shop et à l’hôtel des ventes. Les Couronnes servent en boutique et ne se convertissent pas en Cantox.",
    articles: [
      {
        slug: "cantox",
        title: "La Cantox",
        summary:
          "Tu commences avec 10 000 Cantox et tu peux en récupérer 1 000 chaque jour avec /daily. Les Cantox se gagnent uniquement en jeu.",
        featured: true,
        related: ["boutique-admin", "hotel-des-ventes-echanges", "couronnes-boutique", "vote"],
        sections: [
          {
            id: "bases",
            title: "Solde et paiements",
            paragraphs: [
              "Tape /balance pour consulter tes soldes de Cantox et de Couronnes. Tu ne peux pas échanger une monnaie contre l’autre.",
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
          "Ouvre /shop pour acheter ou vendre en Cantox. Les ventes avec /sell hand et /sell all comptent dans ta limite quotidienne, qui augmente avec ton prestige.",
        related: ["cantox", "prestige", "hotel-des-ventes-echanges", "guerre-siege"],
        sections: [
          {
            id: "roles",
            title: "Rôle du shop",
            paragraphs: [
              "Le shop te rachète les ressources bien moins cher qu’il ne les vend. Pour fixer ton prix et vendre directement aux autres joueurs, utilise l’hôtel des ventes.",
              "Utilise /shop pour tes achats en Cantox, /boutique pour dépenser tes Couronnes et /shop custom pour les emplacements de prestige.",
            ],
            commands: [
              {
                syntax: "/shop",
                description: "Ouvre le shop Cantox.",
                note: "Alias : /adminshop. `/shop custom` : items custom.",
              },
              {
                syntax: "/shop custom",
                description: "Achète des emplacements de prestige en Cantox.",
                note: "Alias : /boutique custom",
              },
              {
                syntax: "/sell hand",
                description: "Vend l'item en main au shop, dans la limite du plafond restant.",
              },
              {
                syntax: "/sell all",
                description: "Vend immédiatement les ressources admissibles de ton inventaire dans la limite du plafond restant. Tes clés et objets spéciaux sont conservés.",
              },
            ],
          },
          {
            id: "plafonds",
            title: "Plafonds de vente",
            paragraphs: [
              "La limite de vente de chaque matériau se réinitialise à minuit, heure de Paris. Tu touches le même prix avec /sell et /shop.",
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
              "Tu peux acheter le kit de siège dans la section Siège de /shop ou le fabriquer avec la recette définie par le staff. Consulte l’article sur les guerres et les sièges pour les détails.",
            ],
          },
        ],
      },
      {
        slug: "hotel-des-ventes-echanges",
        title: "Hôtel des ventes et échanges",
        summary:
          "L’hôtel des ventes prélève 5 % sur chaque vente. Pour un échange direct, utilise /trade. Tu as 60 secondes pour accepter la demande, puis les deux joueurs confirment l’échange.",
        related: ["cantox", "boutique-admin", "prestige"],
        sections: [
          {
            id: "hdv",
            title: "Hôtel des ventes",
            list: [
              "Taxe de vente : 5 %.",
              "Le plafond HDV compte les types d'items distincts. P0 = 3, P5 = 12, P6 = 22. Aventurier +2, VIP +5, GOAT +10.",
              "Items custom et spawners vendables.",
              "Pour vendre, tiens la pile en main et saisis la quantité et le prix unitaire. Vérifie le total, la taxe et ton revenu net avant de publier.",
              "L’achat porte sur le lot entier. Prévois assez de place et confirme le prix total. Tu ne peux pas racheter ta propre annonce.",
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
              "L’invitation dure 60 secondes. Clique dans le chat ou utilise /trade accept ou /trade decline.",
              "Ajoute tes objets et fixe ta contribution en Cantox avec /trade money 250. Les deux joueurs doivent confirmer.",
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
          "Les Couronnes donnent accès aux cosmétiques et aux options de confort.",
        featured: true,
        related: ["cantox", "prestige", "caisses-cles", "vote"],
        sections: [
          {
            id: "principe",
            title: "Principe",
            paragraphs: [
              "Tu gagnes des Couronnes en passant des paliers de prestige personnel, en participant à des événements ou en ouvrant certaines caisses. Les extensions de prestige se règlent en Cantox.",
              "Les abonnements coûtent 2,99 €, 5,99 € et 13,99 € par mois. Le paiement en euros n’est pas encore ouvert et les tarifs des packs de Couronnes ne sont pas fixés.",
            ],
            list: [
              "Les Cantox se gagnent en jeu. Tu ne peux pas en acheter ni convertir tes Couronnes en Cantox.",
              "Les abonnements ne donnent aucun bonus en PvP ou en événement.",
              "Les spawners, les kits de siège, les claims et les niveaux de prestige ne sont pas en vente dans la boutique en Couronnes.",
              "Les objets communs coûtent 10 Couronnes, les rares 45, les épiques 250 et les mythiques 1 000.",
              "Les clés, les outils, la Cantalame et la Statio-Lytras s’obtiennent en jouant.",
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
              "Si ton compte est lié, tu peux lancer gratuitement la roulette une fois par semaine. Les chances sont les mêmes pour tout le monde et la roulette ne distribue pas de Cantox.",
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
              "Utilise le ticket d’or pour la boutique et le ticket légendaire pour les caisses.",
            ],
          },
        ],
      },
      {
        slug: "vote",
        title: "Vote et récompenses",
        summary:
          "Avec /vote, tu peux choisir un site de vote et suivre la VoteParty. En récompense, tu reçois des Cantox, une clé de vote et parfois des Couronnes.",
        related: ["caisses-cles", "cantox", "couronnes-boutique", "classements-saison"],
        sections: [
          {
            id: "sites",
            title: "Sites",
            list: [
              "Tu peux voter sur Top-Serveurs, Serveur-Prive et ServeurListe.",
              "Tu reçois des Cantox, une clé de vote et parfois quelques Couronnes.",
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
    tagline: "Warzone, guerres et sièges",
    description:
      "Découvre ce que tu gardes après une mort et comment se déroule un siège. Les royaumes en guerre peuvent attaquer le Cœur adverse entre 18 h et 22 h.",
    articles: [
      {
        slug: "mort-respawn",
        title: "Mort, respawn et loot",
        summary:
          "Réapparitions illimitées. Marquage de combat de 20 s. Inventaire conservé au Hub et en mini-jeu. En Warzone et pendant un siège, le vainqueur récupère le butin PvP.",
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
              "Tu gardes le contenu de tes coffres privés et de ton coffre de l’End quand tu meurs.",
              "Les objets du coffre de royaume restent aussi à l’abri.",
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
                  ["Warzone, élimination PvP", "Transfert au tueur"],
                  ["Guerre, kill PvP dans un claim d'un belligérant, pendant une fenêtre de siège", "Transfert au tueur"],
                  ["Monde Build, claim hors guerre", "Drop au sol. Propriétaire tout de suite ; les autres après 5 min"],
                  ["Monde Ressources", "Drop au sol, protection 5 min"],
                  ["Mort PvE, y compris hors claim, hors événements", "Drop au sol, protection 5 min"],
                ],
              },
            ],
            paragraphs: [
              "Transfert au tueur : inventaire du tueur, puis PC, puis EC, puis surplus au sol. Si le tueur est un mob ou l'environnement, drop au sol.",
              "Les participants aux mini-jeux et les combattants enregistrés conservent leur inventaire.",
            ],
          },
        ],
      },
      {
        slug: "guerre-siege",
        title: "Guerre et siège",
        summary:
          "Une fois la guerre déclarée, les sièges ont lieu entre 18 h et 22 h. Pour détruire les défenses adverses et atteindre le Cœur du royaume, il te faut un kit de siège.",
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
              "En Warzone, en dehors des événements, un casus s'ouvre si un joueur Établi tue un joueur Nouveau d'un autre royaume.",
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
              "Hors de cette fenêtre, les territoires sont protégés. La Warzone reste ouverte 24 h/24.",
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
                  ["TNT sismique", "250 000 Cantox", "Endommage les blocs et inflige 40 PV au Cœur proche", "Renforcer les terres"],
                  ["TNT thermique", "300 000 Cantox", "Faiblesse et lenteur dans un rayon de six blocs pendant 8 s", "Sortir de la zone"],
                  ["Bélier de siège", "750 000 Cantox, 3 charges", "Canalisation 30 s sur un mur. Brèche 3×3. Destructible pendant la canalisation.", "Tuer le porteur. Claim renforcé : 45 s"],
                  ["Cœur de royaume", "200 000 Cantox", "Bloc unique dans un claim du défenseur. 200 PV. Visible. Un seul Cœur actif par royaume.", "Le défendre"],
                ],
              },
            ],
            paragraphs: [
              "Ouvre /shop siege pour acheter le matériel. Chaque Architecte apporte 20 PV au Cœur, jusqu’à cinq Architectes.",
            ],
          },
          {
            id: "deroulement",
            title: "Déroulement d'un siège",
            list: [
              "Guerre active et fenêtre ouverte.",
              "Un chef ou un officier récupère une bannière avec /r banniere et la pose sur un territoire ennemi non renforcé. Le siège dure 20 minutes.",
              "Il endommage le Cœur avec le kit. Le Cœur n'est pas cassable à la main.",
              "Cœur à 0 : brèche. Pendant 15 min, les coffres posés de ce claim et des claims adjacents du même royaume deviennent lootables. Les blocs restent soumis au kit.",
              "Après destruction, attends 30 min puis pose un nouveau Cœur avec 50 000 Cantox en banque.",
              "Un siège actif par couple attaquant / défenseur.",
              "Victoire de guerre : Cœurs détruits, capitulation adverse, ou paix.",
            ],
          },
          {
            id: "fin",
            title: "Fin de guerre",
            list: [
              "/r peace : mutuelle, 15 min.",
              "La restauration progressive des blocs enregistrés pendant le siège commence 30 minutes après sa fin.",
              "/r surrender : capitulation unilatérale, réparations de 50 000 Cantox par défaut.",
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
          "Si tu acceptes une prime, tu reçois une alerte quand ta cible se connecte. Sa position reste cachée au Hub et sur les terres de son royaume.",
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
    tagline: "Mini-jeux, tournois et quêtes",
    description:
      "Retrouve les horaires des mini-jeux et des tournois, les quêtes de la saison et les récompenses des collections.",
    articles: [
      {
        slug: "events-royaume",
        title: "Events de royaume",
        summary:
          "Les mini-jeux ont lieu le soir et les tournois le week-end. Tu gardes ton inventaire pendant les mini-jeux. La Cantalame y est interdite.",
        featured: true,
        related: ["reactions-chat", "quetes-collections", "classements-saison", "cantalame"],
        sections: [
          {
            id: "moteur",
            title: "Participer",
            list: [
              "Avec /events, tu peux consulter le programme, rejoindre une partie, la regarder ou la quitter.",
              "Tu gardes ton inventaire pendant les événements PvP.",
              "La Cantalame est interdite pendant les événements. Le serveur te la retire à l’entrée et te la rend à la sortie.",
              "Tu peux gagner des Cantox, des points Events et des clés.",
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
              "Les mini-jeux sont programmés le mercredi, le vendredi et le dimanche entre 20 h 30 et 22 h 30, heure de Paris. Consulte /event status pour connaître la session en cours.",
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
          "Entre 10 h et 22 h, le chat propose jusqu’à neuf défis par jour. Retrouve le mot mélangé ou sois le premier à casser le bloc demandé.",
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
          "Tape /daily pour récupérer tes 1 000 Cantox du jour. Tu peux aussi voter, terminer des quêtes et participer aux événements.",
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
          "100 objectifs de quête en solo et en royaume. Les collections progressent au fil de la saison.",
        related: ["prestige", "events-royaume", "metiers", "vie-de-royaume"],
        sections: [
          {
            id: "quetes",
            title: "Quêtes",
            list: [
              "Les objectifs se renouvellent chaque jour, chaque semaine, chaque mois ou à chaque saison.",
              "Choisis une quête personnelle par période. Tu peux l’abandonner après confirmation, sans nouveau tirage. Les épreuves de royaume se jouent en équipe.",
              "Une étoile bleue indique une quête rare. L’objectif augmente de 25 % et tu gagnes 750 Cantox de plus. Chaque quête solo terminée rapporte 40 points de prestige.",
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
              "Dans /collections, choisis une catégorie, ouvre une entrée puis clique sur un palier atteint pour récupérer tes Cantox, tes clés ou tes spawners.",
              "Chaque ouverture de caisse fait progresser le total et l’une des cinq collections de clés. Chacune a 12 paliers. Le premier demande 10 ouvertures de vote, 5 rares, 3 épiques, 2 mythiques ou 1 légendaire. Le total a son propre premier palier à 15 ouvertures.",
              "Pour /prestige, une catégorie compte dès qu’une de ses entrées atteint le palier requis, même si tu n’as pas encore réclamé le gain. Le blé et les carottes comptent pour une seule catégorie. Le diamant en ajoute une deuxième.",
              "À la clôture de la saison, la progression et les paliers réclamés sont remis à zéro. Les votes, le temps de jeu, le record de Cantox, les réactions du chat et les monstres tués peuvent réapparaître dans le menu, car ces compteurs proviennent de tes statistiques de jeu.",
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
          "Choisis ton premier métier gratuitement avec /r metier. Tu peux être Architecte, Négociant ou Chevalier. Pour chaque métier, le bonus du royaume se limite à cinq membres.",
        related: ["guerre-siege", "claims-territoire", "creer-gerer-royaume", "quetes-collections"],
        sections: [
          {
            id: "choix",
            title: "Choisir un métier",
            list: [
              "Tu peux devenir Architecte, Négociant ou Chevalier.",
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
                  ["Chevalier", "En Warzone, chaque Chevalier ajoute 3 % aux dégâts infligés et réduit de 2 % les dégâts subis, dans la limite de +15 % et −10 %. Ce bonus ne s’applique pas dans les claims et ne s’achète pas."],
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
      "Compare les outils, les armes et les armures de Cantale. Tu trouveras aussi les récompenses des caisses et le fonctionnement des spawners.",
    articles: [
      {
        slug: "items-forges",
        title: "Outils et équipement",
        summary:
          "La Cantaxe coupe les arbres, la Pickantaxe creuse en zone et le Multi-Cantool s’adapte au bloc visé. Leur durée de vie dépend du matériau.",
        featured: true,
        related: ["cantalame", "armure-du-garde", "spawners", "caisses-cles"],
        sections: [
          {
            id: "catalogue",
            title: "Comment utiliser chaque objet ?",
            tables: [
              {
                headers: ["Item", "Règle Saison 1"],
                rows: [
                  ["Cantaxe en fer, diamant ou netherite", "Casse une bûche pour couper le reste du tronc."],
                  ["Pickantaxe 1×1, 3×3, 5×5 ou 7×7", "Vise le centre de la zone à creuser. Sa taille dépend du modèle de pioche."],
                  ["Multi-Cantool", "Casse un bloc à la fois et choisit la pioche, la hache, la pelle ou les cisailles selon le bloc visé."],
                  ["Armure du Garde", "Chaque pièce apporte un quart du bonus. Ensemble complet : 6 cœurs supplémentaires, +30 % de vitesse et +25 % de saut."],
                  ["Cantalame", "Voir l'article dédié"],
                  ["Statio-Lytras", "Fais un clic droit pour voler pendant 15 minutes sur les terres de ton royaume. Tu peux en obtenir très rarement dans le Cadeau du Roi."],
                ],
              },
            ],
            paragraphs: [
              "La Cantaxe, la Pickantaxe et le Multi-Cantool ont 1 000 utilisations en fer, 2 000 en diamant et 4 000 en netherite. Un coup consomme une utilisation, même quand tu casses plusieurs blocs. Les enchantements des outils sont fixes.",
              "Tu ne peux ni désenchanter les objets personnalisés ni les modifier à l’enclume. Le kit de départ ne contient ni Pickantaxe, ni spawner, ni Cantalame.",
            ],
          },
        ],
      },
      {
        slug: "cantalame",
        title: "Cantalame",
        summary:
          "Cette épée progresse jusqu’à 100 éliminations, avec un maximum de trois par adversaire et par jour pour une même lame. Elle est interdite en événement.",
        related: ["items-forges", "events-royaume", "mort-respawn"],
        sections: [
          {
            id: "regles",
            title: "Règles Saison 1",
            list: [
              "Chaque UUID victime compte une seule fois sur toute la durée de vie de la lame. Récidive sur la même victime : aucun incrément.",
              "Tranchant I à 5 éliminations, Tranchant V à 25 et Tranchant X à 75.",
              "Au-delà de trois éliminations du même joueur dans une journée, le compteur de cette épée ne progresse plus contre lui.",
              "Interdite dans tous les events : mini-jeux, tournois, events PvP, KOTH d'event. Confiscation temporaire à l'entrée, rendue à la sortie.",
              "Autorisée en Warzone et en guerre, hors événements.",
              "Disponible uniquement en jeu.",
            ],
          },
        ],
      },
      {
        slug: "armure-du-garde",
        title: "Armure du Garde",
        summary:
          "Chaque pièce portée apporte un quart du bonus de l’ensemble.",
        related: ["items-forges", "guerre-siege", "events-royaume"],
        sections: [
          {
            id: "regle",
            title: "Règle Saison 1",
            paragraphs: [
              "La panoplie complète donne 6 cœurs supplémentaires, 30 % de vitesse et 25 % de saut en plus. Elle ne multiplie pas les dégâts infligés. Le bonus de Chevalier s’applique séparément en Warzone.",
            ],
          },
        ],
      },
      {
        slug: "spawners",
        title: "Spawners Cantale",
        summary:
          "Un spawner de niveau 8 peut faire apparaître jusqu’à huit créatures par cycle. Tu peux récupérer la pile avec Toucher de soie. Une explosion détruit la pile sans rien laisser au sol.",
        related: ["claims-territoire", "cantox", "caisses-cles", "items-forges"],
        sections: [
          {
            id: "cadence",
            title: "Cadence",
            paragraphs: [
              "Chaque palier ajoute une créature par cycle de 8 secondes. Le cycle des golems de fer dure 16 secondes. La charge du serveur peut ralentir la cadence.",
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
          "Il existe cinq types de caisses. Pour la caisse légendaire, ouvre un ticket sur Discord. Les raretés des caisses et celles de la boutique sont indépendantes.",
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
              "Tu gagnes des clés en jouant, notamment avec les votes, les quêtes, le classement PvP, les événements et les collections.",
              "Les clés ne sont pas en vente dans la boutique.",
            ],
          },
          {
            id: "stations",
            title: "Stations au Hub",
            list: [
              "Cadeau du Roi — utilise ton courrier sur le tonneau ou le métier à tisser prévu au Hub.",
              "Trésor Public — utilise la clé rare sur le coffre de la station.",
              "Médaille du Tournoi — clic droit sur la balise ou la table d’enchantement.",
              "Pour ces trois stations, maintiens Maj et fais un clic droit pour ouvrir sans animation toute la pile de ta main principale. Les autres piles restent intactes. Tu peux aussi viser la station et utiliser /cantale pile.",
              "Si tes récompenses ne tiennent plus dans ton inventaire et tes coffres disponibles, ouvre /cantale reserve. Tu peux retirer ce qui tient ou tout récupérer. Les dépôts sont bloqués.",
              "Pièce Mythique — jette une pièce à la fois dans la fontaine ou dans le chaudron d’eau de la station.",
              "Ticket Légendaire — clic droit pour enregistrer ta demande, puis poursuis avec le staff sur Discord.",
            ],
          },
          {
            id: "butin",
            title: "Butin",
            list: [
              "Cantox, items vanilla, spawners à faibles chances, cosmétiques.",
              "Le Cadeau du Roi peut donner une Statio-Lytras, très rarement.",
              "Le montant de Couronnes dépend de la récompense tirée. Les Couronnes reçues vont directement sur ton solde.",
            ],
          },
          {
            id: "legendaire",
            title: "Caisse Légendaire",
            paragraphs: [
              "Le ticket Légendaire des caisses ouvre une demande distincte du ticket d’or de la boutique. Conserve son numéro pour suivre ton dossier.",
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
      "Retrouve les commandes pour ouvrir tes coffres, lier ton compte Discord et personnaliser ton profil.",
    articles: [
      {
        slug: "coffres-inventaires",
        title: "Coffres et inventaires",
        summary:
          "Ouvre ton coffre privé avec /pc et ton coffre de l’End avec /ec. Tu gardes leur contenu quand tu meurs. Le jeu applique la capacité la plus élevée entre ton prestige et ton abonnement.",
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
              "Les objets stockés dans /pc sont à l’abri quand tu meurs.",
              "Entre ton prestige et ton abonnement en Couronnes, le jeu retient la capacité la plus élevée.",
              "À la fin de ton abonnement, tu perds l’accès aux emplacements supplémentaires. Leurs objets sont conservés pendant 14 jours avant d’être déplacés.",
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
          "Le serveur nettoie les objets au sol toutes les 3 minutes. Ceux que tu laisses en mourant sont protégés pendant 5 minutes. Le délai de déconnexion pour inactivité dépend de ton grade.",
        related: ["mort-respawn", "grades-permissions"],
        sections: [
          {
            id: "afk",
            title: "AFK",
            paragraphs: [
              "Le serveur te déconnecte si tu restes inactif trop longtemps. Le délai dépend de ton grade.",
            ],
          },
          {
            id: "clearlag",
            title: "Clear-lag",
            list: [
              "Clear-lag : 180 s.",
              "Les objets tombés au sol à la mort sont protégés 5 min. En PvP en Warzone ou pendant un siège, le butin est transféré au tueur.",
              "Le serveur ajuste automatiquement la charge selon les TPS.",
            ],
          },
        ],
      },
      {
        slug: "discord-site",
        title: "Discord et site",
        summary:
          "Tape /link en jeu pour associer ton compte Minecraft à Discord. Tu pourras ensuite te connecter à cantale.world avec Discord, que tu joues sur Java ou sur Bedrock.",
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
              "Connecte-toi sur /discord pour consulter ton rang en vocal, en messages, au quiz et en assiduité. La liaison Minecraft est facultative pour ces classements.",
              "Lance /quiz dans Discord. Le classement tient compte des bonnes réponses. Les classements des royaumes restent sur /classements.",
              "Fiches royaume : prestige, claims, diplomatie.",
              "Consulte /boutique pour les cosmétiques et le confort, et /shop custom pour les emplacements de prestige.",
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
          "Utilise /profile pour consulter tes statistiques et choisir tes tags. La commande /pass affiche les récompenses cosmétiques gratuites et celles accessibles avec des Couronnes.",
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
              "Actionbar : entrée / sortie de claim, claim renforcé, Warzone.",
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
