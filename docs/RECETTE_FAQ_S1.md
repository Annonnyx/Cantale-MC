# Recette FAQ S1 — référence et suivi de la refonte

[Retour au plan des bots](PLAN_BOTS_S1.md) · Mesure locale du 30 décembre 2026 · Révision `a8cda14`

Ce jeu de régression sert à comparer deux versions du moteur sur les mêmes messages. Les formulations sont synthétiques et les attentes sont proposées pour Cantale. Aucun historique de joueurs n’a été utilisé. Valider les attentes avec le support avant d’en faire un critère de livraison.

## Contrôle du 1er janvier 2027

Le [catalogue](../src/main/resources/faq.yml) compte 76 fiches et 587 formulations. Les réglages de réponse, les salons autorisés et les identifiants des fiches existantes sont conservés. Les nouvelles fiches couvrent les clés, les conditions de prestige, la Warzone, le Cœur, le casus belli, l’armure du Garde, le pass et les classements Discord.

La [clôture avec remise à zéro](../src/main/java/fr/cantale/plugin/season/SeasonSoftResetService.java) efface la progression enregistrée des collections et les paliers réclamés. Le [gestionnaire des collections](../src/main/java/fr/cantale/plugin/collections/CollectionManager.java) relit aussi des statistiques existantes. Les votes, le record de Cantox, les réactions, le temps de jeu et les éliminations de monstres peuvent donc réapparaître. Le simple changement de période de 90 jours dans le calendrier des quêtes ne lance pas cette clôture.

- Les 205 tests Maven passent, dont 23 pour la FAQ. Le [test de saison](../src/test/java/fr/cantale/plugin/chatbot/faq/FaqSeasonOneTest.java) vérifie la première ligne affichée en jeu, les seuils de clés et les récompenses. Il compare également les réponses aux questions en français sur les deux plateformes.
- Les 587 formulations sont reconnues dans les deux ordres du catalogue avec les trois ponctuations du test. La série de 200 messages du lot 9 donne 100 réponses correctes aux 100 questions claires sur chaque plateforme, sans intervention dans les conversations sociales ni réponse arbitraire.
- Le bot autonome a chargé les 76 fiches hors ligne. Les 76 messages enrichis Discord ont été construits avec JDA, puis les 587 formulations ont été recherchées dans chacun des deux salons configurés. Aucun message de test n’a été publié sur Discord.
- Après sauvegarde, Cantale-test a confirmé le rechargement à chaud et neuf recherches en console. Le bot autonome a redémarré avec le même fichier et repris la synchronisation des statistiques. L’empreinte SHA-256 commune est `df270704579f182178883278baf8a79c82abe294bdaa0617281bd40210c25b3d`.
- Les deux tests web et les compilations locale et VPS sont passés. Les pages [Collections](https://www.cantale.world/wiki/evenements/quetes-collections#collections), [Fin de saison](https://www.cantale.world/wiki/saison/classements-saison#soft-reset), À propos, Mondes et Discord ont été vérifiées sur le site public à 390 et 1 440 pixels.

Aucune clôture de saison n’a été exécutée. Les vérifications portent sur le code et les réponses publiées, sans remise à zéro des données de jeu.

## Après refonte locale du 30 décembre 2026

Le [test du catalogue](../src/test/java/fr/cantale/plugin/chatbot/faq/FaqCatalogueTest.java) charge les ressources du plugin. Les 66 fiches ont 446 formulations. Chacune est testée sans ponctuation, avec un point d’interrogation collé et avec un espace avant celui-ci, dans les deux ordres du fichier. Aucun sujet manquant, incorrect ou dépendant de l’ordre. Les 70 messages de travail passent.

La [série de 200 messages](../src/test/resources/bots/validation.txt) a été mesurée une première fois à part. Les erreurs ont ensuite servi à revoir le vocabulaire d’action, les mentions génériques de plateformes et les sujets ambigus. Le deuxième passage vérifie les corrections sur des exemples connus. Il ne permet pas de prédire la précision en production.

| Cas synthétiques | Premier passage | Après corrections |
|---|---|---|
| 100 demandes claires, automatique | 66 correctes, 6 erreurs, 28 silences | 97 correctes, 3 silences |
| 100 demandes claires, recherche volontaire | 68 correctes, 7 erreurs, 4 précisions, 21 sans réponse | 100 correctes |
| 50 conversations sociales, automatique | 0 intervention | 0 intervention |
| 50 demandes ambiguës, automatique | 5 réponses arbitraires | 0 réponse arbitraire |
| 50 demandes ambiguës, recherche volontaire | 5 réponses arbitraires, 45 sans résultat | 1 précision, 49 sans résultat |

Ces résultats portent sur le choix du sujet. Le support doit encore vérifier le contenu, recueillir une nouvelle série indépendante et observer la remise effective sur Java, Bedrock et Discord. Les demandes ambiguës sans candidat fiable affichent une aide de repli dans la recherche directe.

### Installation sur un serveur existant

Comparer les fiches du JAR avec les fiches du dossier du plugin. Préserver les réglages, les salons et les ajouts locaux. Sauvegarder la version en place avant de fusionner les fiches validées. Utiliser ensuite `/faq reload` et vérifier `/faq /boutique`, `/faq /r home` et `/faq link`. Le démarrage conserve tout catalogue existant. Les modifications publiées par les commandes staff produisent une copie datée dans le dossier du plugin. Un rechargement refusé conserve la dernière version valide en mémoire.

## Référence avant refonte

- Recompilation isolée sous Java 25 des classes de [la FAQ](../src/main/java/fr/cantale/plugin/chatbot/faq), de [DiscordHelp](../src/main/java/fr/cantale/plugin/discord/DiscordHelp.java) et des deux classes de tests correspondantes. Les 7 tests de [FaqCoreTest](../src/test/java/fr/cantale/plugin/chatbot/faq/FaqCoreTest.java) et le test de [DiscordHelpTest](../src/test/java/fr/cantale/plugin/discord/DiscordHelpTest.java) passent. Les tests de recherche existants utilisent de petites listes construites en mémoire.
- Chargement par `FaqRepository` du [catalogue embarqué](../src/main/resources/faq.yml), SHA-256 `88f73efa71c463defba4834458b03d52b69a8b7ed8129e7128baf295986ad807`. On obtient 64 fiches actives, 348 déclencheurs, 337 chaînes distinctes après `normalize`. Le seul doublon normalisé entre fiches distinctes est `bedrock` dans `ip` et `mc_mods`. Les autres conflits ne se résument donc pas à des doublons de texte.
- Appels directs aux classes Java de normalisation, détection et classement. On reproduit les décisions de `FaqCore` avant délai entre réponses. Chaque cas est indépendant, avec un message autorisé. Aucun démarrage de serveur, envoi Discord, accès SQL, écriture de journal joueur ou modification de configuration.
- Les scores indiquent le choix du moteur. L’exactitude du texte, sa remise au joueur et la résolution de son problème se mesurent séparément. Exemple, la fiche `ip` sélectionnée pour le port Bedrock ne contient aucun port.

## Test systématique du catalogue

Pour chaque paire (fiche active, déclencheur), conserver la formulation telle quelle puis répéter avec les deux suffixes ci-dessous. Compter chaque occurrence, y compris les alias. Comparer les identifiants avant et après inversion de la liste complète des fiches. Le classement est mesuré **avant** le filtre interrogatif, dont l’effet figure dans la dernière colonne.

| Suffixe ajouté | Fiche d’origine | Autre fiche | Aucun résultat | Résultat différent si ordre inversé | Score 100 | Bloqués par le filtre du chat |
|---|---:|---:|---:|---:|---:|---:|
| Aucun | 329 | 19 | 0 | 53 | 348 | 283 |
| Espace puis `?` | 329 | 19 | 0 | 53 | 348 | 0 |
| `?` collé | 319 | 17 | 12 | 36 | 334 | 0 |

Les colonnes d’inversion, de score et de filtre recoupent les trois premières. Les 283 formulations bloquées sans suffixe incluent des mots-clés destinés à la recherche volontaire. Leur silence dans le chat est souvent souhaitable. Les 19 écarts sont des conflits de classement à arbitrer, y compris des recouvrements légitimes.

| Fiche attendue → fiche retenue, sans suffixe | Formulations concernées |
|---|---|
| `balance` → `money` | combien j ai d argent · combien de cantox · mon argent |
| `sell` → `auction` | comment vendre des items |
| `teleport_home` → `royaume_home` | home · comment faire un home · aller a son home |
| `teleport_warp` → `royaume_warp` | warp · comment aller a un warp |
| `teleport_spawn` → `royaume_spawn` | spawn · comment aller au spawn · aller au spawn |
| `counting` → `discord` | compteur discord |
| `ip` → `web` | play cantale world |
| `custom_item_disenchant` → `custom_items` | desenchanter item custom · enclume item custom · modifier item custom |
| `guide` → `support` | aide debutant |
| `mc_mods` → `ip` | bedrock |

Aucun des trois déclencheurs propres à `custom_item_disenchant` ne sélectionne sa fiche dans cette série. L’accès direct par identifiant dans la commande Minecraft reste possible.

## Rejouer les messages

1. Charger la version testée avec `FaqRepository.loadAndGetConfig()`. Conserver les fiches actives dans l’ordre du fichier, le seuil fourni (70 ici) et les deux options interrogatives (activées ici).
2. Pour chaque message, appeler `FaqNormalizer.stripPolitenessWords(FaqNormalizer.normalize(message))`. Conserver les espaces et la ponctuation du tableau à l’entrée. Évaluer `FaqQuestionDetector.isQuestion` et `isExplicitQuestion` sur ce texte. Un refus donne **filtré** en automatique.
3. Calculer `FaqMatcher.findBestMatch(texte, fiches, seuil)` même si le filtre a refusé le message, pour mesurer la recherche volontaire. Refaire le calcul sur `fiches.reversed()`. La colonne **Inversé** ne montre que les changements. **∅** signifie qu’aucune fiche n’atteint le seuil. Pour la commande réelle, tester aussi la priorité de l’identifiant exact dans `FaqCommand.findById`.
4. Pour la future version, garder les entrées et les intentions attendues, remplacer les étapes internes par l’appel au nouveau décideur. Comparer la décision finale (répondre, préciser, se taire), l’identifiant et le contenu. Ajouter les variantes sans accent, avec faute et avec point d’interrogation collé. Mesurer les nouveaux cas sur un lot indépendant, sans modifier ce témoin historique.

### A. Questions sur les fonctionnalités

37 fiches attendues sur 40. Les 40 scores valent 100 et 9 choix dépendent de l’ordre. Les cas A04, A22 et A27 montrent qu’un score maximal peut accompagner une fiche moins pertinente. L’attendu désigne la fiche la plus utile, quitte à compléter son texte.

| Cas | Message | Attendu | Auto actuel | Recherche actuelle | Inversé si différent |
|---|---|---|---|---|---|
| A01 | c quoi l'ip ? | `ip` | `ip` | `ip` (100) | — |
| A02 | Comment rejoindre Cantale ? | `ip` | `ip` | `ip` (100) | — |
| A03 | C'est quoi le port Bedrock ? | `ip` | `ip` | `ip` (100) | `mc_mods` |
| A04 | Faut un mod sur Bedrock ? | `mc_mods` | `ip` | `ip` (100) | `mc_mods` |
| A05 | C'est quoi le lien Discord ? | `discord` | `discord` | `discord` (100) | — |
| A06 | Comment lier mon compte Discord ? | `link` | `link` | `link` (100) | `discord` |
| A07 | Comment délier mon Discord ? | `unlink` | `unlink` | `unlink` (100) | `discord` |
| A08 | Je suis nouveau, je commence où ? | `guide` | `guide` | `guide` (100) | — |
| A09 | Comment ouvrir un ticket ? | `support` | `support` | `support` (100) | — |
| A10 | Comment se connecter au site ? | `web` | `web` | `web` (100) | `ip` |
| A11 | slt cmt creer une fac ? | `royaume_create` | `royaume_create` | `royaume_create` (100) | — |
| A12 | Comment rejoindre un royaume ? | `royaume_join` | `royaume_join` | `royaume_join` (100) | `ip` |
| A13 | Comment claim un chunk ? | `royaume_claim` | `royaume_claim` | `royaume_claim` (100) | — |
| A14 | C'est quoi un claim renforcé ? | `claim_renforce` | `claim_renforce` | `claim_renforce` (100) | — |
| A15 | Comment mettre un claim renforcé ? | `claim_renforce` | `claim_renforce` | `claim_renforce` (100) | — |
| A16 | Comment déposer dans la banque du royaume ? | `royaume_bank` | `royaume_bank` | `royaume_bank` (100) | — |
| A17 | Comment créer un home de royaume ? | `royaume_home` | `royaume_home` | `royaume_home` (100) | `teleport_home` |
| A18 | Comment déclarer la guerre à un royaume ? | `royaume_war` | `royaume_war` | `royaume_war` (100) | — |
| A19 | Comment monter le prestige de mon royaume ? | `prestige` | `prestige` | `prestige` (100) | — |
| A20 | Quels sont les métiers de royaume ? | `metiers` | `metiers` | `metiers` (100) | — |
| A21 | Comment gagner des Cantox ? | `money` | `money` | `money` (100) | — |
| A22 | Combien de Cantox j'ai ? | `balance` | `money` | `money` (100) | `balance` |
| A23 | Comment payer un joueur ? | `balance` | `balance` | `balance` (100) | — |
| A24 | Comment avoir des Couronnes ? | `couronnes` | `couronnes` | `couronnes` (100) | — |
| A25 | C'est quand le daily ? | `daily` | `daily` | `daily` (100) | — |
| A26 | Comment vendre un item à l'hôtel des ventes ? | `auction` | `auction` | `auction` (100) | — |
| A27 | Comment vendre au shop ? | `sell` | `auction` | `auction` (100) | `sell` |
| A28 | Comment récupérer mes récompenses de vote ? | `vote` | `vote` | `vote` (100) | — |
| A29 | cmt echanger avec un joueur ? | `trade` | `trade` | `trade` (100) | — |
| A30 | Où ouvrir une caisse ? | `crates` | `crates` | `crates` (100) | — |
| A31 | Comment retourner au spawn ? | `teleport_spawn` | `teleport_spawn` | `teleport_spawn` (100) | — |
| A32 | Comment créer mon home ? | `teleport_home` | `teleport_home` | `teleport_home` (100) | — |
| A33 | Cmt se tp à un joueur ? | `teleport_tpa` | `teleport_tpa` | `teleport_tpa` (100) | — |
| A34 | Où je peux faire un rtp ? | `teleport_rtp` | `teleport_rtp` | `teleport_rtp` (100) | — |
| A35 | Comment changer de monde ? | `mondes` | `mondes` | `mondes` (100) | — |
| A36 | On a encore trois vies ? | `mort_respawn` | `mort_respawn` | `mort_respawn` (100) | — |
| A37 | Comment avoir un spawner ? | `spawners` | `spawners` | `spawners` (100) | — |
| A38 | Comment voir mes quêtes de royaume ? | `quetes` | `quetes` | `quetes` (100) | — |
| A39 | Combien de temps dure une saison ? | `saison` | `saison` | `saison` (100) | — |
| A40 | Où est le classement des royaumes ? | `leaderboard` | `leaderboard` | `leaderboard` (100) | — |

### B. Conversations qui ne sollicitent pas le support

Le bot intervient 7 fois sur 10, chaque fois à 100. L’attendu en chat ambiant est le silence. Une conversation entre joueurs peut contenir un mot du serveur et un point d’interrogation.

| Cas | Message | Attendu | Auto actuel | Recherche actuelle | Inversé si différent |
|---|---|---|---|---|---|
| B01 | gg mdr j'arrive | `silence` | filtré | ∅ | — |
| B02 | Je viens de créer un royaume | `silence` | filtré | `royaume_create` (100) | — |
| B03 | On se retrouve au spawn ? | `silence` | `teleport_spawn` | `teleport_spawn` (100) | — |
| B04 | Qui veut rejoindre mon royaume ? | `silence` | `royaume_join` | `royaume_join` (100) | — |
| B05 | Qui me donne 100 Cantox ? | `silence` | `money` | `money` (100) | — |
| B06 | Tu as Discord ? | `silence` | `discord` | `discord` (100) | — |
| B07 | Vous voulez voter pour ma base ? | `silence` | `vote` | `vote` (100) | — |
| B08 | On fait un trade demain ? | `silence` | `trade` | `trade` (100) | — |
| B09 | Tu viens sur Bedrock ce soir ? | `silence` | `ip` | `ip` (100) | `mc_mods` |
| B10 | Quel âge as-tu ? | `silence` | ∅ | ∅ | — |

### C. Demandes trop larges

Six réponses catégoriques et quatre absences de résultat. L’attendu en recherche volontaire est un choix ciblé ou une question de précision. En chat général, garder le silence si la demande ne vise pas le bot.

| Cas | Message | Attendu | Auto actuel | Recherche actuelle | Inversé si différent |
|---|---|---|---|---|---|
| C01 | Et mon royaume ? | `choix` | `royaume_create` | `royaume_create` (100) | — |
| C02 | Où est la boutique ? | `choix` | ∅ | ∅ | — |
| C03 | Comment je fais pour vendre ? | `choix` | `auction` | `auction` (100) | — |
| C04 | Comment on se téléporte ? | `choix` | `teleport_tpa` | `teleport_tpa` (100) | — |
| C05 | Le coffre est où ? | `choix` | ∅ | ∅ | — |
| C06 | Je veux un home ou un warp ? | `choix` | `teleport_home` | `teleport_home` (100) | `teleport_warp` |
| C07 | Comment acheter ? | `choix` | `auction` | `auction` (100) | — |
| C08 | C'est quoi la commande ? | `choix` | ∅ | ∅ | — |
| C09 | Quel est le prix ? | `choix` | ∅ | ∅ | — |
| C10 | Comment utiliser Discord et le site ? | `choix` | `web` | `web` (100) | `discord` |

### D. Demandes courtes sans point d’interrogation

Deux passages du filtre automatique sur dix. La recherche sans filtre sélectionne neuf fiches attendues. La cible de cette série est la recherche volontaire, donc aucun assouplissement général du chat n’est déduit de ces résultats.

| Cas | Message | Attendu | Auto actuel | Recherche actuelle | Inversé si différent |
|---|---|---|---|---|---|
| D01 | c koi lip | `ip` | filtré | `ip` (75) | `mc_bed` |
| D02 | ip stp | `ip` | filtré | `ip` (100) | — |
| D03 | je veux lier mon discord | `link` | filtré | `link` (100) | `discord` |
| D04 | je suis nouveau | `guide` | filtré | `guide` (100) | — |
| D05 | stp comment faire un home | `teleport_home` | filtré | `teleport_home` (100) | — |
| D06 | spawn | `teleport_spawn` | filtré | `royaume_spawn` (100) | `teleport_spawn` |
| D07 | comment voter | `vote` | `vote` | `vote` (100) | — |
| D08 | daily | `daily` | filtré | `daily` (100) | — |
| D09 | cmt claim | `royaume_claim` | `royaume_claim` | `royaume_claim` (100) | — |
| D10 | besoin d'aide | `support` | filtré | `support` (100) | — |

## Cas à compléter en intégration

| Scénario | Attendu |
|---|---|
| « Comment aller au spawn ? » et « Comment aller au spawn? » | Même décision dans les deux cas. Actuellement `royaume_spawn` puis `teleport_spawn`. Vérifier séparément « spawn de mon royaume ». |
| « cmt creer une fac? » et « cmt creer une fac ? » | `royaume_create` dans les deux cas. La première formulation ne trouve actuellement rien. |
| « Comment utiliser le rshop ? » et « À quelle heure commencent les sièges ? » | Fournir la marche à suivre du coffre-shop et la fenêtre validée de siège. Les deux questions restent actuellement sans résultat. |
| Liaison Java puis Bedrock, code expiré puis nouveau code | Indiquer la bonne plateforme et les deux champs. Ne jamais afficher le code dans la réponse publique, les métriques ou un ticket. |
| Deux messages simultanés du même auteur et question indépendante d’un autre joueur | Une réponse maximum au doublon et une pour le second joueur. Tester le délai de 30 s avec une horloge contrôlée. |
| Envoi Discord refusé, puis nouvel essai | Distinguer « choisi » et « livré ». Pas de délai de succès consommé après un échec. Limiter les tentatives en erreur. |
| Rechargement depuis le jeu et depuis Discord pendant un échange | Même révision, mêmes salons et mêmes décisions. Un fichier invalide laisse l’ancienne version active et renvoie une erreur au staff. |
| Message annulé, chat de royaume, MP, saisie de prix et échange | Aucune réponse automatique, aucune publication vers un flux public. Conserver les échanges privés légitimes dans leur périmètre. |
| Échec de recherche volontaire, puis demande d’aide humaine | Montrer des sujets ou proposer le support. Demander l’accord avant de joindre un résumé expurgé. Ne jamais transférer automatiquement la conversation. |
