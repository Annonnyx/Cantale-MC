# Lot 9 — contrôles et mise en service des bots S1

## Banc du 30 décembre 2026

Le VPS exécute le service JDA autonome sous Java 25. Le plugin Paper utilise les mêmes commandes, filtres et règles métier. Le transport Redis et le lanceur du service autonome ne figurent pas dans les sources du dépôt. Le [constructeur du JAR](../scripts/build_discord.py) utilise donc la version S1 sauvegardée du service comme dépendance binaire, vérifie son SHA-256 et recompile les classes partagées. Conserver cette archive d’origine dans les sauvegardes privées. Ne pas installer le JAR Paper à la place du service.

| Vérification | Résultat observé |
|---|---|
| Maven hors ligne, Java 25 | 135 tests, aucun échec ni test ignoré. JAR Paper lisible et ses deux ressources FAQ et commandes identiques aux sources. |
| Transactions | Les 16 scénarios de base de données passent sur SQLite et MySQL. Deux appelants concurrents, reprise de récompenses, isolation des guildes et refus d’une modification obsolète. |
| Restauration | Les 14 tables synthétiques ont été restaurées dans une autre base MySQL. Les deux exports ordonnés sont identiques. La sauvegarde du VPS a été contrôlée sur place, sans restauration sur la base de production. |
| Service autonome | Chargement des 66 fiches, sérialisation des 41 commandes et des 12 formulaires sans jeton. Accès JDBC à la base de recette. Lecture et écriture sur un Redis de test du VPS, puis indisponibilité vérifiée après arrêt de cette instance. |
| Guilde avant mise à jour | 38 commandes. Les deux capacités privilégiées sont disponibles. Rappel dans le salon existant moderator-only. Les anciens boutons de concours encore visibles correspondent à des échéances passées. |
| Latence locale | Sur 200 messages, p95 du classement automatique puis de la recherche privée de 153 et 149 µs côté Minecraft, 57 et 47 µs côté Discord. Mesure sur le moteur partagé uniquement, hors réseau et temps de tick. |

## Qualité des réponses

Sur le [nouveau corpus](../src/test/resources/bots/lot9.txt), le JAR du VPS avec ses 64 fiches trouve 72 sujets sur 100, se trompe 22 fois et reste silencieux six fois. Il intervient dans 24 conversations sur 50 et tranche deux demandes ambiguës sur 50. Exécution hors ligne sans envoi réel.

Avant les corrections du lot 9, le nouveau moteur trouvait 76 sujets sur 100, en choisissait quatre à tort, sans intrusion sociale mais avec deux choix arbitraires. Une ambiguïté déjà présente dans la série précédente a été remplacée après ce premier passage. Sur la série finale rejouée après correction, 100 bons sujets en automatique et en recherche, aucune intrusion sur 50 conversations et aucun choix arbitraire sur 50 cas ambigus. Même résultat pour les deux plateformes et l’ordre inversé des fiches. Ces chiffres mesurent le choix du sujet. Le contenu métier et la résolution nécessitent une revue humaine. Le corpus réutilisé est désormais un test de régression.

## Exploitation Discord

- Utiliser `/bot-etat` pour voir les services, les capacités manquantes, la révision des réglages et la file d’annonces. Utiliser `/modconfig` pour modifier une rubrique. Les modifications validées sont partagées via `bot_state` par guilde. L’instance qui enregistre applique le changement immédiatement, les autres relisent la base toutes les 20 secondes.
- Le rôle administrateur donne accès aux services, au salon piège et au bump. Les responsables autorisés avec le droit de modérer accèdent aux autres rubriques. Les changements ne remplacent aucun fichier de configuration. Les autres commandes staff conservent leurs contrôles de permission.
- La configuration installée indiquait avertissement à 3, timeout à 2 et expulsion à 2. Le service impose une progression stricte et utilise initialement 3, 4, 5 puis 7 pour le ban. En dessous du premier seuil, le contenu interdit est retiré. Les mentions massives et le salon piège ont des actions distinctes. Les répétitions sont en observation seule par défaut. Les seuils comptent sur 24 heures.
- `/rappel-bump` indique l’état. Le paramètre booléen `actif` permet de suspendre ou réactiver le rappel. La rubrique Bump permet aussi de désactiver la mention. Aucun bump n’est effectué automatiquement.
- En cas d’incident, suspendre uniquement le module touché dans Services Discord. La recherche directe reste disponible lorsque la FAQ automatique est suspendue. Si nécessaire, arrêter le service, conserver l’archive en cause et réinstaller le JAR et la FAQ sauvegardés ensemble. Vérifier la connexion, les commandes, les panneaux et les opérations en attente avant de réouvrir. Ne pas rejouer une transaction dont le résultat est incertain. Voir la [procédure de reprise](RECETTE_BOTS_LOTS_5_8.md).

## Reproduction

Exécuter Maven `package` dans une copie de travail isolée avec Java 25. Sans variable de recette, les scénarios SQL utilisent SQLite. Pour MySQL, utiliser une base locale vierge dédiée aux tests avec les variables `CANTALE_TEST_MYSQL_URL`, `CANTALE_TEST_MYSQL_USER` et `CANTALE_TEST_MYSQL_PASSWORD` et le pilote JDBC de test sur le chemin de classes. Ne jamais utiliser les identifiants réels pour ce banc.

Depuis la racine du dépôt, définir `BASE` sur la sauvegarde du JAR autonome S1 et `BUILD` sur un nouveau dossier. Dans un environnement sans jeton, exécuter les commandes suivantes.

```sh
python3 scripts/build_discord.py "$BASE" "$BUILD"
javac -proc:none -cp "$BUILD/cantale-discord-bot.jar" -d "$BUILD" scripts/DiscordSmoke.java
unzip -q "$BUILD/cantale-discord-bot.jar" faq.yml discord-bot.yml -d "$BUILD/recette"
java -Xverify:all -cp "$BUILD:$BUILD/cantale-discord-bot.jar" DiscordSmoke "$BUILD/recette"
```

## Déploiement du service autonome

La révision [473d258](https://github.com/Annonnyx/Cantale-MC/commit/473d258fb0feed12cd50142d1de7b619317dfcda) est en service sur le VPS depuis le 30 décembre 2026 à 21 h 54 UTC. Le SHA-256 du JAR installé est `f19b47670b7feb1aa97e60f43d22ef7d8fd347e6d8d02aa43f3e2115946e02ad`. La sauvegarde antérieure, protégée sur le VPS, contient le JAR d’origine, les ressources, l’unité de service et l’export `snapshot.sql.gz` de sept tables existantes. Utiliser uniquement les fichiers du manifeste SHA256SUMS pour la reprise.

- Le service a démarré avec MySQL, Redis, les capacités de contenu et de membres, les 66 fiches et les trois panneaux. Le fichier de configuration Discord a été comparé à la sauvegarde et reste identique. Seules les fiches du fichier FAQ ont changé.
- Quatre commandes en attente ont été synchronisées individuellement avec les déclarations du JAR. Le registre de guilde expose 41 commandes, vérifiées par JDA puis comparées à l’API. Les permissions administrateur de `/rappel-bump` et `/bot-etat` sont présentes. La commande joueur `/faq` est disponible. L’auteur peut demander la fermeture de son ticket. Les autres actions de gestion conservent leurs contrôles de rôle.
- Contrôle des droits de lecture, envoi, intégration, historique et gestion des messages sur les destinations configurées. Le salon de bump est `moderator-only`. Les deux rôles d’abonnement VIP et GOAT ne sont pas renseignés. Aucune permission de guilde n’a été modifiée.
- La passerelle indique Paper hors ligne ou sans signal. Aucun JAR de jeu n’a été installé sur ce VPS. Les tests de la console, les formulaires sérialisés et la comparaison de l’API ne simulent ni un clic de joueur ni une sanction réelle.

## Validation à poursuivre

Observer au moins 48 h en bêta. Mesurer les accusés de réception Discord, les temps de tick, les erreurs de remise, les reformulations et les avis. Refaire les parcours de [recette](RECETTE_BOTS_LOTS_5_8.md) avec deux comptes joueurs, un modérateur, des clients Java et Bedrock et deux nœuds de jeu. Aucun test de sanction, de paiement réel ou d’envoi de masse sur la communauté.
