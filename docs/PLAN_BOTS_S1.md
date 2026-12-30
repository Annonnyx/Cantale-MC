# Cantale S1 — Plan d’amélioration des bots

Audit du 30 décembre 2026 · Révision `a8cda14` · [Mesures et messages de test](RECETTE_FAQ_S1.md) · [Suivi S1](TODO_SAISON_1.md#10-discord--staff--anti-cheat)

[Diagnostic](#1-ce-qui-explique-les-réponses-faibles) · [Exemples de réponses](#2-parcours-visés) · [Lots et estimations](#3-plan-dexécution) · [Indicateurs](#4-mesurer-lefficacité) · [Mise en service](#5-lot-9--recette-et-mise-en-service)

Les constats et estimations ci-dessous correspondent au diagnostic initial. Les [résultats après refonte](RECETTE_FAQ_S1.md#après-refonte-locale) et la [TODO principale](../TODO.md) suivent les livraisons et les validations restantes.

## Décision proposée

**Refondre le classement des réponses, sécuriser les échanges entre plateformes et conserver JDA dans Paper.** Une seule FAQ alimente déjà les deux plateformes. Corriger le moteur profite aux deux. Les problèmes de livraison, de confidentialité et de transactions demandent des corrections distinctes.

| Périmètre | Niveau de travail | Résultat recherché |
|---|---|---|
| Décision de la FAQ | Refonte ciblée | Même intention quel que soit l’ordre des fiches. Le bot sait répondre, demander une précision ou se taire. |
| Base de connaissances | Révision du contenu et de sa publication | Commandes exactes, faits S1 vérifiés, même version sur les deux plateformes. |
| Minecraft | Amélioration de `/faq`, `/guide`, du PNJ Guide et des MP | Une action utile dès le premier message, en privé, accessible aussi sur Bedrock. |
| Discord | Découpage progressif des commandes, vérification et support | Recherche à la demande, rôles fiables, tickets privés suivis et confirmations exactes. |
| Chat et opérations sensibles | Corrections prioritaires puis refonte du routage | Aucun MP publié, aucun message annulé relayé, une seule opération par demande. |
| Relais, animations et statistiques | Fiabilisation des fonctions existantes | Reprise après incident, suivi des échecs et charge bornée sur Paper. |

**Ordre conseillé** — après la mesure initiale, traiter les risques de publication et de transaction (lots 1 et 2). En parallèle, corriger les fiches trompeuses (lot 3) et tester le nouveau moteur sans diffuser ses réponses (lot 4). Préparer le registre Discord du lot 6 avant d’ouvrir la recherche joueur du lot 5. Poursuivre avec le support et les automatisations. Appliquer les contrôles du lot 9 à chaque livraison.

## 1. Ce qui explique les réponses faibles

| Essai local | Résultat | Conséquence |
|---|---|---|
| Rejouer les 348 déclencheurs des 64 fiches actives, avec un espace avant le `?` | 19 donnent une autre fiche que leur fiche d’origine. Les 348 scores valent 100. | Même le seuil maximal laisserait passer les 19 conflits. |
| Inverser les fiches, mêmes textes | 53 choix changent, dont le spawn, les homes et le solde. | L’ordre du fichier influence la réponse. Déplacer une fiche peut en dégrader une autre. |
| Coller le `?` au dernier mot | 12 absences de résultat, contre 0 avec un espace. | La ponctuation perturbe les abréviations et le classement. |
| 40 questions de support synthétiques | 37 fiches attendues, 9 décisions sensibles à l’ordre. | Une bonne fiche ne suffit pas. La réponse au port Bedrock n’indique aucun port. |
| 10 conversations ordinaires et 10 demandes ambiguës | 7 interventions indésirables et 6 réponses catégoriques sur les demandes ambiguës. | Évaluer l’intention de demander de l’aide avant de chercher un sujet. |
| 10 demandes courtes sans `?` | 2 franchissent le filtre du chat. La recherche volontaire retrouve 9 fiches attendues. | Rendre la recherche directe évidente, laisser le chat général discret. |

Ces essais testent le code et la ressource du dépôt. Les huit tests existants de FAQ et d’aide Discord passent. Aucun chiffre ci-dessus ne mesure le taux de résolution des joueurs en production. La configuration installée, les permissions Discord, la latence et la fréquence réelle des demandes restent à relever en bêta. Les risques de livraison ci-dessous viennent de la lecture du code. Aucun incident réel n’est présumé.

### Où intervenir

Le [cahier des charges S1, §5.4 et §16.1](CAHIER_DES_CHARGES_REFONTE.md) conserve le bot embarqué. Dans cette révision, le [POM](../pom.xml) cible Java 25, Paper 26.3 et JDA 5.1.0, malgré les anciennes versions indiquées dans `AGENTS.md`. Aucune montée de version n’est requise pour commencer. Le site local utilise aussi [Discord en REST](../Site-Cantale/web/src/server/discord.ts) pour les rôles et les tickets. Sa copie déployée reste à comparer avant toute intervention.

- [CantalePlugin](../src/main/java/fr/cantale/plugin/CantalePlugin.java) crée un seul [FaqCore](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqCore.java). [FaqChatListener](../src/main/java/fr/cantale/plugin/chatbot/FaqChatListener.java) répond en privé par défaut. [FaqDiscordListener](../src/main/java/fr/cantale/plugin/discord/listeners/FaqDiscordListener.java) publie un encart dans les salons autorisés. Dans les ressources livrées, le salon du pont Minecraft est distinct des deux salons FAQ.
- [FaqCommand](../src/main/java/fr/cantale/plugin/commands/FaqCommand.java) cherche un identifiant exact puis appelle `lookup` sans exiger une question. Sans argument, il affiche au plus 16 identifiants. [DiscordHelp](../src/main/java/fr/cantale/plugin/discord/DiscordHelp.java) présente `/faq` côté jeu. Le registre Discord contient `/help`, `/aide` et `/faq-admin`, sans recherche joueur équivalente.
- [FaqNormalizer](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqNormalizer.java) conserve le `?` collé au mot, confond `shop` et `boutique`, et transforme `vip` en `grade`. Après expansion de `stp`, le retrait mot par mot laisse « s il te plait » devant « comment ». [FaqQuestionDetector](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqQuestionDetector.java) laisse passer toute phrase avec `?`, y compris un rendez-vous entre amis.
- [FaqMatcher](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqMatcher.java) donne 100 à une expression contenue dans le texte et garde le premier maximum. Le filtrage des mots courants réduit aussi « r spawn » au mot « spawn ». Chaque recherche renormalise les déclencheurs, reconstruit les expressions régulières et calcule des distances de mots. Mesurer son coût avant et après indexation.
- [FaqCore](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqCore.java) renvoie la même absence de réponse pour une question filtrée, une recherche infructueuse ou un délai actif. Le délai est enregistré avant l’envoi. [FaqLogger](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqLogger.java) écrit le texte original et normalisé directement sur disque pour les recherches automatiques sans résultat. Les erreurs à 100 points lui échappent.

## 2. Parcours visés

| Message ou situation | Comportement proposé |
|---|---|
| « Combien de Cantox j’ai ? » | « Tape `/balance` en jeu ou sur Discord si ton compte est lié. » Ne jamais afficher de solde personnel dans un salon. |
| « Comment vendre au shop ? » | « Tiens l’objet et tape `/sell` pour le vendre. Pour consulter les prix, ouvre `/shop`. » Réserver `/ah` à la vente entre joueurs. |
| « Je veux vendre » dans `/faq` | Deux choix, « Vendre au serveur » et « Vendre à un joueur ». Conserver uniquement ce choix en attente pour cet utilisateur et ce canal, avec expiration. |
| « Comment aller au spawn ? » | « Pour le Hub, tape `/spawn`. Pour ton royaume, tape `/r spawn`. » Si le royaume est explicite, commencer par sa commande. |
| « cmt creer une fac? » | « Dans le monde Build, réunis deux joueurs sans royaume, toi compris, à 32 blocs maximum. Tape `/r create <nom>`. » Proposer les conditions de nom en détail. |
| « Je suis sur Bedrock, il faut un mod ? » | « Aucun mod requis. La minimap Fabric est réservée à Java. Utilise `/r map` sur Bedrock. » Proposer le guide de connexion. |
| « Mon code Discord ne marche pas » | Indiquer `/link` en jeu, puis sur Discord les champs **code** et **pseudo Minecraft**, validité de 10 minutes. Proposer le diagnostic privé. Ne jamais demander le code dans le chat. |
| « On se retrouve au spawn ? » | Silence dans les deux chats. |
| Question inconnue ou problème individuel | En recherche directe, proposer un sujet proche ou « Contacter le staff ». Pour un litige, un paiement ou une sanction, proposer directement le canal privé approprié. |

Une bonne réponse commence par l’action, donne au plus une condition importante, puis propose un détail ou un humain. Aucune action de paiement, sanction, liaison ou téléportation ne découle de l’analyse d’un message libre.

## 3. Plan d’exécution

Estimations en jours-personne pour une personne connaissant le dépôt, tests du lot inclus. Les références aux lots indiquent les dépendances d’intégration. Les autorisations de configuration, le temps d’observation en bêta et la disponibilité des serveurs de test sont hors estimation.

| Lot | Priorité et livrable | Dépend de | Charge |
|---|---|---|---:|
| 0 | P0 · Mesures, banc et tests de régression | — | 1–2 j |
| 1 | P0 · Confidentialité, routage et doublons | 0 | 2–3 j |
| 2 | P0 · Paiements, liaisons et récompenses | 0 | 3–5 j |
| 3 | P1 · Réponses S1 et cohérence des commandes | 0 | 1–2 j |
| 4 | P1 · Nouveau moteur et publication de la FAQ | 0, 3 | 4–6 j |
| 5 | P1 · Recherche et aide Minecraft / Discord | 1, 4, registre du 6 | 3–5 j |
| 6 | P1 · Démarrage JDA, commandes et rôles | 0, 1 pour les arrivées, 2 pour les rôles liés | 3–5 j |
| 7 | P1 · Tickets et modération | 1, 6 | 3–5 j |
| 8 | P2 · Animations, performances et suivi des relais | 1, 6 | 2–4 j |
| 9 | Validation · Bêta, déploiement et retour arrière | Lots à publier | 2–3 j |

**Ordre de grandeur** — 6 à 10 jours pour les lots 0 à 2. Le chantier des réponses (3 à 5) représente 8 à 13 jours, hors dépendances. Le programme complet représente 24 à 40 jours. Réestimer après le lot 0, surtout si les variantes déployées divergent du dépôt. Un service indépendant, une IA externe, une traduction exhaustive et une refonte du site restent hors chiffrage.

### Lot 0 — Établir la référence

- **Développement** — convertir la [recette](RECETTE_FAQ_S1.md) en tests paramétrés sur le vrai catalogue. Séparer classement, texte, acheminement et résultat de l’opération. Figer les cas en échec avant chaque correction. Ajouter une horloge contrôlée et des adaptateurs simulant Discord indisponible, SQL lent ou refus de permission.
- **Exploitation** — relever en lecture seule la révision du JAR, la version du catalogue effectivement chargé, les salons autorisés, les rôles, la guilde et les nœuds Paper lançant JDA. Vérifier quels services utilisent la même application Discord. Aucun jeton ni contenu de MP dans le rapport.
- **Support** — valider les intentions et les exemples avec le staff. Préparer une série indépendante de 200 messages minimum, dont 100 questions couvertes, 50 conversations ordinaires et 50 demandes ambiguës ou inconnues. Utiliser des exemples consentis et expurgés ou des reformulations synthétiques. Réserver cette série à la validation.

**Sortie** — reproduire les chiffres du §1 sur la révision de référence, documenter toute différence sur le banc et disposer de comptes de test joueur, modérateur et administrateur.

### Lot 1 — Protéger les conversations et fiabiliser le relais

1. **Réponses privées.** [`handleMsg`](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L1479) recommande `/discord <nom affiché> <texte>`. [DiscordCommand](../src/main/java/fr/cantale/plugin/commands/DiscordCommand.java#L82) teste le premier mot et bascule en public quand il ne trouve personne. Employer un bouton de réponse lié au destinataire stable et une syntaxe explicite `/discord mp`. Exiger une destination publique explicite ou une confirmation pour les anciennes formes ambiguës. En cas d’échec, de plusieurs homonymes ou de MP fermés, le message reste privé. Éviter la recherche JDA séquentielle de tous les comptes liés.
2. **Messages annulés.** [ChatListener](../src/main/java/fr/cantale/plugin/listeners/ChatListener.java#L21) relaie à la priorité `HIGH` sans ignorer les annulations. [TradeListener](../src/main/java/fr/cantale/plugin/trade/TradeListener.java#L31), [KingdomShopChat](../src/main/java/fr/cantale/plugin/rshop/KingdomShopChat.java#L28) et [ModerationListener](../src/main/java/fr/cantale/plugin/moderation/ModerationListener.java#L24) peuvent avoir déjà annulé le message. Séparer le formatage de l’envoi final à `MONITOR` avec `ignoreCancelled=true`, comme le fait déjà la FAQ. Vérifier la visibilité finale et isoler `/rc`. Le défaut `false` a été vérifié sur l’API locale et figure dans la [documentation Paper](https://jd.papermc.io/paper/26.1.2/org/bukkit/event/EventHandler.html).
3. **Modération Discord.** Les écouteurs de modération, FAQ et relais traitent indépendamment le même événement. Faire précéder tout transfert d’une décision commune sur la guilde, le salon, l’auteur, la visibilité et la modération. Interdire les mentions de masse issues du chat. Exclure les canaux privés, tickets, compteur, vérification et piège anti-bot de l’automatisation générale.
4. **Anti-boucle.** [ChatBridgeListener](../src/main/java/fr/cantale/plugin/discord/listeners/ChatBridgeListener.java) ignore globalement les envois vers Discord pendant 2 s après une réception et les entrées Discord pendant 5 ticks après un envoi. Remplacer ces fenêtres par une origine, un identifiant de message et une déduplication bornée par destination. Réutiliser les contrôles de [WebChatBridge](../src/main/java/fr/cantale/plugin/web/WebChatBridge.java) et [RedisRelayPolicy](../src/main/java/fr/cantale/plugin/web/RedisRelayPolicy.java). En multi-nœud, un seul responsable d’envoi Discord par événement.
5. **Permissions pendant un raid.** [ModListener](../src/main/java/fr/cantale/plugin/discord/listeners/ModListener.java#L214) applique une interdiction d’écrire, puis retire toute la surcharge de permissions du rôle public. D’autres restrictions peuvent disparaître. Avant d’activer les événements d’arrivée du lot 6, limiter les salons concernés, mémoriser l’état antérieur et ne restaurer que le droit modifié, sans écraser un changement du staff. Prévoir une reprise après redémarrage.
6. **Confidentialité des demandes.** Écarter les codes de liaison et les données de compte des journaux FAQ dès l’entrée. Pour les demandes de boutique, vérifier que les destinataires sont habilités avant tout envoi. Si ce contrôle échoue, orienter le joueur vers un ticket privé et signaler l’indisponibilité au staff.

**Sortie** — aucun MP, texte de joueur muet, prix de boutique, montant de trade ou message de royaume dans le fil public du site, sur Discord public ou dans l’index FAQ. Deux joueurs qui écrivent simultanément sur des plateformes différentes sont chacun livrés une fois. Rejouer avec Redis disponible puis coupé. Les droits de lecture des salons privés restent identiques avant, pendant et après un raid simulé, y compris après redémarrage.

### Lot 2 — Garantir le résultat des commandes sensibles

- **`/pay`.** [Le gestionnaire Discord](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L1106) lit le solde puis effectue deux écritures séparées. La recherche du pseudo force une collation MySQL. Réutiliser le transfert transactionnel de [PlayerDAO](../src/main/java/fr/cantale/plugin/database/PlayerDAO.java#L256), déjà utilisé en jeu, avec validation du montant fini et positif, résolution compatible SQLite, clé unique par interaction et vérification après échec. Conserver les règles de destinataire propres à chaque interface.
- **`/link`.** [La validation Discord](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L1008) sépare lecture, consommation du code et remplacement des liens. Centraliser dans [DiscordLinkService](../src/main/java/fr/cantale/plugin/discord/DiscordLinkService.java) une transaction qui vérifie expiration, pseudo Java/Floodgate, unicité et consommation conditionnelle du code. Refuser les conflits ordinaires et réserver le remplacement forcé au staff habilité, avec trace. Appliquer les changements de rôles après validation SQL et distinguer « compte lié » de « rôle en attente ».
- **`/daily`.** [Le gestionnaire](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L1275) conserve une connexion pendant que [RankManager](../src/main/java/fr/cantale/plugin/rank/RankManager.java#L186) en demande une autre. Le pool SQLite n’en propose qu’une. Libérer la première avant l’appel ou partager la transaction. Garder la réservation quotidienne existante et distinguer indisponibilité SQL et récompense déjà reçue.
- **Réponse Discord.** Pour `/link`, `/pay` et toute opération lente, accuser réception de façon éphémère avant l’accès SQL ou réseau. Modifier ensuite la réponse avec le résultat réel, y compris si le rôle ou la notification échoue. Discord impose un premier accusé en moins de trois secondes selon sa [documentation des interactions](https://docs.discord.com/developers/interactions/receiving-and-responding).

**Sortie** — sur MySQL et SQLite, injecter un échec entre débit et crédit, une répétition de la même interaction, deux dépenses concurrentes, un double usage du code et un `/daily` simultané en jeu et sur Discord. Somme des soldes conservée lors d’un paiement, aucun découvert, une seule liaison et une seule récompense. Une notification échouée ne rejoue jamais l’opération.

### Lot 3 — Corriger ce que le bot enseigne

| Priorité de contenu | Constat et correction | Référence à contrôler |
|---|---|---|
| Liaison, connexion, aide | La [fiche de liaison](../src/main/resources/faq.yml#L493) omet le pseudo obligatoire. Distinguer vérification Discord, liaison Minecraft et connexion au site. Ajouter les erreurs courantes, les deux plateformes et les ports uniquement après validation de l’hébergement. | [Commande jeu](../src/main/java/fr/cantale/plugin/commands/LinkCommand.java), [options Discord](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L163), [page de connexion](../Site-Cantale/web/src/app/connexion/page.tsx#L154). |
| Spawners et claims | La [fiche spawners](../src/main/resources/faq.yml#L637) annonce une interdiction en claim renforcé, l’autre [fiche](../src/main/resources/faq.yml#L684) les autorise. Le contrôle de pose vérifie l’appartenance au royaume. Vérifier la pose en jeu et harmoniser. Corriger la cadence en « N mobs par cycle de 8 s par défaut » avec exceptions du golem et du ralentissement serveur. | [SpawnerManager](../src/main/java/fr/cantale/plugin/spawners/SpawnerManager.java#L340), [contrôle de pose](../src/main/java/fr/cantale/plugin/spawners/SpawnerManager.java#L639), [ClaimListener](../src/main/java/fr/cantale/plugin/listeners/ClaimListener.java#L166). |
| Économie et progression | Distinguer gagner, consulter, payer, vendre au serveur, HDV, coffre-shop de royaume et boutique Couronnes. Distinguer capacités d’un grade et du prestige. Expliquer les votes non reçus. | Commandes enregistrées dans [plugin.yml](../src/main/resources/plugin.yml), gestionnaires métier et état réel de la boutique. |
| Royaumes et orientation | Séparer spawn, homes personnels et de royaume, warps, permissions de claim et siège. Ajouter `/rshop`, les horaires de siège et les motifs fréquents de refus. | [Guide actuel](../src/main/java/fr/cantale/plugin/tutorial/TutorialManager.java#L97), CDC §6, §10 et commandes du plugin. |

Réviser les 64 fiches avec un référent support. Chaque fiche porte un identifiant stable, un titre lisible, une réponse courte, les conditions, un détail facultatif, des exemples positifs et négatifs, une source et une date de vérification. Préserver les anciens mots des joueurs comme alias. Utiliser les valeurs de jeu lues par les services pour les données variables. Afficher une aide de repli quand elles manquent. Préparer les libellés pour `/lang` avec repli français.

**Sortie** — valider toutes les commandes citées sur la plateforme indiquée. Comparer les fiches critiques avec le guide, le wiki, l’accueil Discord et la page de connexion. Le staff doit pouvoir corriger une réponse sans déplacer d’autres sujets.

### Lot 4 — Refaire la sélection des réponses

**Contrat partagé** — le moteur reçoit la demande, le mode (automatique ou volontaire), la plateforme, la langue et le contexte autorisé. Il renvoie une décision, les identifiants candidats, leurs scores, le motif et la révision du catalogue. Les adaptateurs gèrent l’affichage et la remise. Aucun accès Bukkit, JDA ou SQL dans le calcul du score.

1. **Préparer le catalogue au chargement.** Normaliser une fois les déclencheurs, indexer les termes et les commandes, signaler les doublons, fiches vides ou inaccessibles. Exclure les fiches hors périmètre avant le classement. Les restrictions par fiche lues par [FaqRepository](../src/main/java/fr/cantale/plugin/chatbot/faq/FaqRepository.java) ne sont actuellement pas appliquées par l’écouteur Discord.
2. **Lire la demande.** Extraire le marqueur interrogatif séparément, reconnaître les commandes avant les synonymes et traiter les expressions de politesse complètes. Préserver les distinctions `/shop` et `/boutique`, `/home` et `/r home`, `/link` et `/unlink`. Dans le chat, reconnaître aussi les conversations sociales. Dans `/faq`, accepter les formulations courtes sans ponctuation.
3. **Classer les intentions.** Priorité à l’identifiant demandé, puis à la commande exacte et à l’expression spécifique. Pondérer les termes distinctifs, couvrir la question entière, pénaliser les contradictions et limiter la correction orthographique aux mots assez longs. Séparer les mots d’action du sujet, par exemple « gagner » et « solde » pour Cantox. Une simple inclusion de mot ne doit plus suffire à donner 100.
4. **Décider avec les deux meilleurs sujets distincts.** Si le premier est fiable et nettement devant, répondre. S’ils sont proches, poser une seule question en recherche directe ou dans une conversation adressée au bot. En chat ambiant, s’abstenir. En l’absence de résultat, guider la recherche volontaire vers les catégories ou le staff. Calibrer seuil et écart sur les exemples de travail, vérifier sur la série réservée. Le score reste un indicateur de classement.
5. **Maîtriser les répétitions.** Réserver atomiquement l’envoi par auteur, canal et intention, puis confirmer le délai après remise. Expirer les réservations et plafonner les tailles de cache. Borner les réponses publiques par salon et regrouper les répétitions. Garder la recherche volontaire disponible avec sa propre limite. Limiter la longueur analysée et le travail en attente.
6. **Publier une seule version.** Regrouper `/faq` staff et `/faq-admin` dans un service de validation, aperçu, publication et historique. Les deux commandes écrivent aujourd’hui séparément. Seul le parcours Minecraft rafraîchit explicitement les salons. Remplacer ensemble catalogue, règles et salons par une version immuable. Rejeter les écritures concurrentes incompatibles. Le dernier catalogue valide reste actif en cas d’erreur.

**Migration** — garder la lecture des clés existantes et les identifiants. [La migration actuelle](../src/main/java/fr/cantale/plugin/CantalePlugin.java#L1340) se fonde sur deux chaînes et une sauvegarde `faq.yml.pre-s1`. Préférer une version de schéma explicite, une copie datée, un diff avec les ajouts locaux et une validation avant publication. Une demande de retrait staff peut désactiver la fiche en conservant son historique. Toute modification de configuration reste soumise à accord.

**Sortie** — les décisions sont indépendantes de l’ordre du fichier, les 19 écarts sont corrigés ou arbitrés comme ambiguïtés et les 64 fiches restent accessibles. Un rechargement invalide ou simultané depuis Discord et le jeu ne laisse jamais un mélange de versions.

### Lot 5 — Rendre l’aide utilisable en quelques secondes

| Interface | Évolution | Vérification |
|---|---|---|
| Minecraft | Remplacer la liste d’identifiants par des rubriques paginées, des exemples et la complétion des titres. Donner une réponse privée courte et des actions « Détail », « Autre sujet » et « Aide humaine ». Proposer la commande à saisir via Adventure. | Texte lisible et commande saisissable sans clic sur Bedrock. Vérifier déconnexion du joueur en cours de réponse, absence de publication et séparation du chat `/rc`. |
| Guide et découverte | Garder `/guide`, `/guide next`, `/guide skip` et le [PNJ Guide](../src/main/java/fr/cantale/plugin/npc/NPCManager.java#L246). Associer chaque étape à un sujet FAQ et aux commandes pertinentes. Afficher l’aide statique de `/discord` même si JDA est déconnecté. | Le joueur peut revenir au tutoriel sans perdre sa progression. Tester un nouvel arrivant Java et Bedrock, puis un vétéran. |
| Discord | Ajouter une commande joueur `/faq question` éphémère avec suggestions. Mettre la recherche dans `/help` et `/aide`. Pour l’automatique, répondre au message initial sans mention dans les salons autorisés. Traiter les fils uniquement si leur périmètre est approuvé. | Même réponse métier qu’en jeu. Un message relayé, un webhook ou un autre bot ne provoque aucune réponse. La recherche directe reste disponible si l’écoute du contenu est indisponible et que JDA est connecté. |
| Support | Proposer « Utile », « Pas résolu » et « Contacter le staff ». Une seule relance contextuelle, liée à l’auteur et au canal pendant 2 minutes proposées. Montrer le résumé expurgé avant toute transmission. | Un tiers ne peut ni valider la réponse d’un autre ni ouvrir un ticket à sa place. L’expiration ramène au menu. |

**Sortie** — en deux choix maximum depuis la rubrique appropriée, trouver comment se connecter, lier un compte, créer un royaume, vendre ou ouvrir un ticket. L’identifiant technique reste accepté pour les habitués.

### Lot 6 — Rendre Discord fiable au démarrage et pendant les commandes

- [DiscordBot](../src/main/java/fr/cantale/plugin/discord/DiscordBot.java#L58) demande `MESSAGE_CONTENT` et omet `GUILD_MEMBERS`. [VerificationListener](../src/main/java/fr/cantale/plugin/discord/listeners/VerificationListener.java#L42) et [ModListener](../src/main/java/fr/cantale/plugin/discord/listeners/ModListener.java#L192) attendent pourtant les arrivées. Après le lot 1, vérifier les autorisations du portail et demander les événements nécessaires dans JDA. Les [événements et autorisations Discord](https://docs.discord.com/developers/events/gateway#gateway-intents) doivent correspondre des deux côtés. L’état réel du portail est inconnu.
- Contrôler au démarrage la guilde, les salons, les rôles gérables, les droits et les fonctionnalités disponibles. Distinguer connexion JDA, commandes enregistrées et services prêts. Une panne Discord laisse le jeu et la FAQ locale fonctionnels. Remplacer progressivement les identifiants codés en dur par des références validées, après accord.
- Réunir les 37 déclarations de [SlashCommandManager](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L70) et `/ticket` dans un registre. Le remplacement global et l’ajout séparé du ticket sont lancés sans enchaînement. Inventorier les commandes existantes avant publication, car [le remplacement de la liste de guilde](https://docs.discord.com/developers/interactions/application-commands#bulk-overwrite-guild-application-commands) couvre tous les types. Comparer le résultat attendu à la liste effectivement disponible.
- Extraire progressivement du gestionnaire de 1 566 lignes les familles aide, comptes, économie, modération, statistiques et annonces. Conserver les alias utiles. Partager contrôle des permissions à l’exécution, accusé de réception, erreurs et suivi. Exécuter les interactions avec le jeu sur le thread Paper approprié, les accès SQL et réseau sur des files bornées. Confirmer les annonces après retour de l’API.
- Pour la vérification, remplacer les confirmations anticipées par un état vérifié après attribution réelle. Éviter les doubles logs d’arrivée. Mettre à jour les panneaux par leur identifiant, reprendre la synchronisation des rôles Joueur, royaume et abonnement après reconnexion ou déliaison. Vérifier les liens publics d’accueil, notamment la divergence entre `cantale.store` et la boutique du site.

**Sortie** — deux redémarrages et une reconnexion ne dupliquent ni panneaux, ni tâches, ni rôles. Tester arrivée, règlement, MP refusés, rôle inaccessible, création et dissolution de royaume, perte de connexion, liaison et déliaison. Les commandes restent découvrables selon le rôle réel.

### Lot 7 — Donner une suite aux demandes de support

- **Droits et suivi.** [TicketListener](../src/main/java/fr/cantale/plugin/discord/listeners/TicketListener.java#L56) réserve par défaut toute la commande à `MODERATE_MEMBERS`, alors que l’aide joueur propose `/ticket close`. Distinguer installation staff et fermeture par propriétaire ou staff. Vérifier guilde, catégorie, propriétaire et état sur les boutons comme sur les commandes. Réserver la réouverture au staff tant que le salon est masqué au demandeur. Tester les droits effectifs, y compris les dérogations de la guilde.
- **Continuité.** Dédupliquer les doubles clics avant création, accuser réception immédiatement, puis indiquer le salon ou la cause d’échec. Suivre demande, prise en charge, attente joueur, résolution et réouverture. Enregistrer identifiant de salon, motif, responsable et dates. Ne pas copier toute la conversation. Conserver la lecture des sujets `ticket:<propriétaire>:<motif>` du [site](../Site-Cantale/web/src/server/discord-tickets.ts#L193), dont `ticket:web:…` sans compte Discord. Tester recrutement et partenariat.
- **Deux parcours distincts.** [`/boutique ticket`](../src/main/java/fr/cantale/plugin/commands/BoutiqueCommand.java#L34) annonce un envoi au staff via le relais des événements, qui peut abandonner sans retour. [LegendaryTicketManager](../src/main/java/fr/cantale/plugin/crate/LegendaryTicketManager.java#L61) donne un numéro puis annonce l’ouverture avant la création Discord. Préserver les deux motifs et leurs droits. Distinguer demande enregistrée, salon ouvert et échec récupérable. Confirmer l’accès du joueur, y compris si son compte n’est pas en cache. Ne pas publier les demandes individuelles dans les annonces.
- **Modération.** [`/infractions`](../src/main/java/fr/cantale/plugin/discord/commands/SlashCommandManager.java#L643) affiche un texte fixe. L’escalade automatique de `ModListener` utilise une mémoire locale. Donner au staff un historique restreint des mesures avec origine, motif, auteur, durée et résultat. Distinguer sanction de jeu relayée et action Discord. Éviter les doubles notifications. L’option anti-spam du fichier livré ne décrit pas le comportement de [AntiSpamListener](../src/main/java/fr/cantale/plugin/discord/listeners/AntiSpamListener.java), dédié au salon piège. Tester un filtre de répétitions en observation avant toute mesure, sans nouvelle sanction automatique par défaut.

**Sortie** — en guilde de test, deux clics donnent un ticket, un tiers ne peut ni le lire ni agir dessus. Après échec de création, le joueur reçoit une marche à suivre fiable. Un avertissement Discord se retrouve après redémarrage sans sanction Minecraft associée. Vérifier séparément les droits de configuration et les actions réservées au propriétaire.

### Lot 8 — Alléger Paper et surveiller les automatisations

- [DiscordBot](../src/main/java/fr/cantale/plugin/discord/DiscordBot.java#L620) construit l’encart de statistiques toutes les 10 secondes avant de parcourir les abonnés. [ServerOptimizer](../src/main/java/fr/cantale/plugin/optimization/ServerOptimizer.java#L359) repasse sur le thread principal et parcourt les chunks et leurs entités de bloc. Ne rien collecter sans abonné, partager une mesure légère horodatée, plafonner les mises à jour et arrêter les éditions en échec définitif. Mesurer le temps de tick sous charge avant et après.
- [GiveawayManager](../src/main/java/fr/cantale/plugin/discord/commands/GiveawayManager.java) conserve concours actifs et participants en mémoire, puis écrit les récompenses dans `pending_rewards`. Persister échéance, participants et résultat du tirage. À la reprise, rapprocher les remises par concours, gagnant et lot avant toute nouvelle écriture. Ne pas refaire le tirage après une erreur d’annonce.
- [DiscordRelay](../src/main/java/fr/cantale/plugin/discord/DiscordRelay.java) peut sortir sans signaler l’absence de bot ou de salon. Tracer le résultat par type. Mettre les notifications critiques en file persistante avec expiration, déduplication et reprise bornée. Écarter les vieux messages de chat. Pour une remise incertaine, vérifier le résultat avant une nouvelle tentative.
- Tester guerres, casus belli, wanted, VoteParty, saison, sanctions, annonces de maintenance, rappels de bump, classements de 18 h et compteur. Préserver les exclusions publiques. Contrôler les changements d’heure, la persistance du compteur et la reprise avec plusieurs nœuds. Garder la synchronisation historique Supabase inactive conformément au choix MySQL S1.

**Sortie** — aucun calcul lourd de statut sans abonné, un seul tirage et une seule remise par lot après redémarrage. Un défaut de permission ou de connexion est visible et localisé. Une panne de Discord ne bloque aucun tick en attente d’I/O.

## 4. Mesurer l’efficacité

Objectifs proposés à confirmer après le lot 0. Mesurer séparément Minecraft et Discord, chat ambiant et recherche volontaire. Publier effectifs et erreurs avec chaque taux. Si le volume est insuffisant, poursuivre l’observation.

| Indicateur | Calcul et cible proposée |
|---|---|
| Précision des réponses automatiques | Réponses pertinentes **et factuellement justes** / réponses émises et revues par le staff. Viser ≥ 95 %. |
| Couverture des questions claires | Réponses correctes / questions couvertes et clairement adressées au bot, silences inclus. Viser ≥ 90 %. |
| Intrusions dans les conversations | Réponses automatiques / messages sociaux du lot indépendant. Viser ≤ 2 %, soit au plus 1 sur 50, et aucune sur les 10 témoins du groupe B. |
| Ambiguïtés | Zéro choix arbitraire sur le groupe C. Une précision en recherche directe, une abstention acceptable dans le chat ambiant. |
| Cohérence | Zéro décision différente après permutation du catalogue. Tous les cas critiques de liaison, achat, confidentialité et permissions passent. |
| Délai | 95 % des classements locaux en moins de 10 ms sur le banc. 95 % des accusés Discord sous 1 s et aucun au-delà de 3 s en recette. Mesurer séparément attente SQL, API, remise et temps de tick. |
| Résolution | Compter « Utile », « Pas résolu », reformulations et escalades par sujet. Afficher aussi le taux de participation. L’absence de clic ne vaut pas résolution. Comparer à la référence après deux semaines de bêta. |

**Boucle de correction.** Compter par plateforme, mode, sujet, décision, motif de rejet et version. Inclure les échecs de remise et les mauvaises réponses signalées. Remplacer le journal brut des questions inconnues par des agrégats. Toute collecte d’exemples requiert un périmètre validé, des champs expurgés, une durée définie et un accès limité. Aucun code, MP, identifiant nominatif ou contenu de ticket dans les statistiques. Chaque semaine, le support classe les erreurs récurrentes, fait valider la correction métier et ajoute un cas de test avant publication.

**Quand envisager une recherche sémantique ?** Si la couverture reste sous 90 % après deux cycles de correction malgré des fiches justes, isoler les paraphrases réellement manquées. Comparer hors ligne une recherche sémantique locale au moteur lexical sur un nouveau lot réservé. Ne la retenir que si elle améliore la couverture d’au moins 5 points, maintient la précision et respecte le budget de latence. Toujours répondre avec une fiche validée. Les réponses générées librement et l’envoi de conversations à un service externe ne font pas partie du plan S1.

## 5. Lot 9 — Recette et mise en service

1. **Avant tout changement** — faire approuver séparément les changements de configuration, d’intents, de salons et de permissions. Sauvegarder les versions du JAR, des ressources installées et des données concernées. Tester la restauration sur le banc. Prévoir des migrations de données additives et compatibles avec la version antérieure. Préserver les ajouts locaux.
2. **Tests isolés** — exécuter les tests Java et le corpus, puis les scénarios de concurrence MySQL / SQLite. Vérifier permissions, confidentialité, reprise et erreurs de remise. Dans une guilde dédiée, utiliser des comptes de test et des données fictives. Tester les parcours Java et Bedrock, puis Redis actif et indisponible. Rejouer les relais sur deux nœuds si le proxy est utilisé.
3. **Observation** — comparer ancien et nouveau moteur sur les mêmes questions autorisées sans seconde réponse, écriture métier ou consommation de délai. Relever les divergences au moins 48 h en bêta et atteindre les effectifs du lot indépendant. Le staff arbitre les erreurs sans exposer de conversations privées.
4. **Activation progressive** — ouvrir la recherche volontaire aux testeurs, puis l’automatique dans un salon support pilote et les réponses privées en jeu. Étendre seulement après validation des seuils. Garder une commande de diagnostic staff indiquant révision, état des modules et causes de refus, sans contenu sensible. La publication sur la guilde réelle reste une opération distincte.
5. **Retour arrière** — prévoir une commande d’arrêt indépendante par fonction. Arrêter immédiatement le flux touché en cas de fuite, de double crédit, de permission incorrecte ou de commande sensible exécutée sans accord. En cas de régression de pertinence, suspendre l’automatique et garder la recherche directe validée. Restaurer le dernier catalogue ou module sain, vérifier les droits et rapprocher les opérations en attente avant reprise. Ne jamais annuler à l’aveugle des transactions déjà validées.

**Validation finale** — le support valide le contenu et les parcours, le développement signe les tests et l’exploitation vérifie les permissions, la surveillance et la reprise. Reporter dans [la TODO principale](../TODO.md) les résultats réellement observés et les écarts restants.
