# Cantale Braise · recette locale de janvier 2027

Le lot utilise Paper 26.3 build 278, Java 25 et Fabric 26.3. Les sources du plugin sont dans `src/`, celles du mod dans `ClientMod/` et les lecteurs du site dans `Site-Cantale/`. Les essais initiaux ont utilisé des mondes et des comptes isolés. Le serveur local Cantale-test a ensuite été mis à jour avec sauvegarde. Aucun déploiement sur le VPS ni changement DNS dans cette opération.

## Installation locale du 2 janvier 2027

Lancer **Cantale Test 26.3** dans Modrinth et rejoindre `127.0.0.1:25565` avec un compte autorisé. Accepter le pack proposé. Le serveur de test utilise sa propre base MySQL. Les stations configurées sont accessibles avec `/crate station list` pour le staff.

| Fichier du dépôt | Destination | SHA-256 |
| --- | --- | --- |
| `target/cantale-plugin-1.0.0-SNAPSHOT.jar` | `plugins/` de Paper | `e367b90b477312055cf349f6022a7ae5af9291d874b714d722af5e2a472102e2` |
| `target/cantale-client-1.0.0.jar` | `mods/` du profil Fabric | `2a06537fa5692c992bbc233d872d1796d6dfd66ba3be0f42aee61f4bc16c8b3c` |

Le fichier Maven préfixé par `original-` est une étape de compilation. Pour Paper, utiliser le JAR complet indiqué dans ce tableau. La sauvegarde locale `sauvegarde-avant-braise-20270102-0020` contient l’état antérieur du serveur et les paramètres du profil de test. La première échéance a déclenché la période de grâce. Pour alimenter la banque avant une échéance, utiliser `/r bank add <montant>`.

## Essayer la version

Le dossier `serveur/` de l’archive contient le plugin à installer dans `plugins/` de Paper. Le dossier `client/` contient le mod à placer dans `mods/` avec Fabric Loader 0.20.1 ou ultérieur et Fabric API 0.170.0+26.3. Le pack visuel joint est le pack existant testé en local. Il est facultatif pour les menus Braise. Ne charge qu’une seule version de chaque JAR à la fois.

| Accès | Comportement attendu |
| --- | --- |
| B ou `/cantale` | Accueil, personnage, soldes personnels, raccourci choisi, quête suivie et journal. **Classique** rend le menu courant au jeu. B réactive Braise après le choix permanent des menus classiques. |
| M et N | Carte avec filtres, repères, zoom et fiche de territoire repliable. N bascule la minicarte. Le HUD s’ajuste à l’espace disponible. |
| Réglages | Déplace la minicarte, les alertes et le territoire. Les préférences Braise sont validées par le serveur et reprises sur un autre ordinateur à la connexion avec le même compte. Les touches Minecraft et repères personnels restent locaux. |
| `/r` et `/r perms` | Vue d’ensemble, banque, membres, territoires et diplomatie. Bascule entre édition par grade et tableau comparatif. Vérifie le grade et la permission dans la confirmation. |
| `/quetes` | Alterne entre activités et rubriques. Ouvre la période d’une quête solo ou de royaume. Les collections sont accessibles depuis le journal. |
| `/profile` et `/top` | La fortune est privée par défaut. Le même consentement s’applique au profil et aux classements individuels. Le propriétaire et le personnel habilité gardent leur accès. |
| `/ah` | Tiens la pile à vendre, choisis sa quantité et son prix unitaire. L’acheteur prend le lot entier. Le récapitulatif indique le total, la taxe et le net du vendeur. Le formulaire et la commande acceptent 0,01 à 999 999 999,99 Cantox par unité. |
| `/shop` et `/sell all` | Achat et vente selon le catalogue et les limites journalières. La vente globale est immédiate. Les clés et objets spéciaux sont exclus. |
| `/boutique` | Apparences, pass, confort et accès aux services. Les armes et outils spéciaux, les clés et les Statio-Lytras se gagnent en jeu. Les anciens gains de roulette déjà attribués restent livrables. Paiement réel désactivé. |
| `/events` | Programme, participation, spectateur et sortie. Le staff dispose de `/events start <type> [tournoi] [kit\|vide\|personnel] [point]`. L’équipement personnel est choisi par défaut. Les gains sont isolés pendant la partie. |
| Journal | Les alertes ordinaires de Braise attendent la fin du combat. Les urgences restent visibles. Le journal garde les 60 derniers messages de la session. |

### Clés et réserve

Maintiens Maj et fais un clic droit avec le **slot sélectionné** sur la station correspondante. Le Cadeau du Roi va à la boîte aux lettres, la clé rare au Trésor public et la Médaille à l’autel. Le serveur fixe la quantité avant le premier tirage. Il ne consomme ni la seconde main, ni les autres piles, ni une clé obtenue pendant les tirages. Le clic simple garde l’ouverture animée. La fontaine mythique et le ticket légendaire gardent leur interaction dédiée. La commande `/cantale pile` utilise le bloc visé pour les clients sans raccourci.

Les objets gagnés vont dans l’inventaire, puis les coffres privés éligibles et disponibles, puis la réserve personnelle. Les gains d’une partie en cours attendent directement dans la réserve. Ouvre `/cantale reserve` et utilise le clic gauche ou **Tout retirer**. L’excédent reste en attente. Aucun dépôt, glisser-déposer ou échange avec la barre rapide. Les lots HDV sont soumis à la place disponible avant achat. Un lot invendu peut être repris dans **Mes ventes**.

### Taxe territoriale

Le premier contrôle a lieu cinq minutes après le démarrage, puis une vérification des échéances a lieu chaque minute. Les dates persistent au redémarrage. Jusqu’à 15 claims inclus, le royaume est exonéré. Au-delà, la base est de 5 Cantox par claim avant réduction. Un premier impayé laisse 24 h de grâce. Si les fonds restent insuffisants à l’échéance, le royaume perd au maximum cinq claims par jour, les ordinaires les plus récents d’abord, puis les renforcés. Le patrimoine est exclu. Le retrait s’arrête dès que le solde couvre la taxe recalculée ou que le seuil de 15 est atteint.

Après le retrait, aucun débit immédiat. L’expansion reste bloquée jusqu’à la prochaine échéance payée ou exonérée. Un versement dans la banque ne déclenche pas d’encaissement anticipé. Le plafond de cinq retraits par jour est le rythme retenu pour la sanction progressive. Le montant unitaire et le seuil d’exonération reprennent la taxe existante. Exemple testé avec 40 claims et 190 Cantox, sans réduction. Après la grâce, deux claims sont retirés et 190 Cantox restent en banque. Le jour suivant, les 190 Cantox sont débités et l’expansion reprend.

## Contrôles effectués

| Environnement isolé | Résultat |
| --- | --- |
| Maven 3.9.6 et JDK 25 | 220 tests réussis, aucune erreur ni exclusion. Compilation et assemblage du plugin. |
| MySQL local | 10 de ces tests rejoués sur MySQL. Cinq scénarios de taxe avec reprise et annulation de transaction, trois d’HDV dont deux acheteurs simultanés, deux de livraison de roulette. |
| Paper avec SQLite | 75 assertions au moyen de deux joueurs simulés sans privilèges. Trois stations, 5 clés en main, 7 dans un autre slot et 2 en seconde main. Mauvais bloc, retrait partiel, tentatives de dépôt, livraison hors ligne, confidentialité, ventes, copie d’aperçu et trois équipements de mini-jeu. |
| Fabric avec Braise | Compilation Gradle réussie. Parcours client sur serveur local avec et sans pack, en 384 × 250 et 734 × 467 unités d’interface. Accueil, quêtes, permissions, réglages, profil, HUD, carte, boutique, événements, HDV avec annulation. Réglage de côté récupéré sur un autre profil local après redémarrage. |
| Compatibilité | Onze menus classiques ouverts avec Fabric sans le mod Cantale puis avec le mod précédent en protocole v1. Le client v1 a reçu sa carte. Les comptes de test hors ligne ne permettent pas de vérifier Realms. |
| Site | TypeScript sans émission, ESLint des fichiers Next.js modifiés et deux tests Node réussis. Requêtes des profils et classements des deux API exercées sur MySQL local, notamment rang hors top et retour en privé. Deux demandes de roulette concurrentes pour un seul droit ont produit un seul tirage. |

Les contrôles sur Paper et Fabric ont utilisé des pilotes de test distincts des JAR de jeu. Ils ne sont pas inclus dans le déploiement. Les captures montrent des données fictives.

Pour reconstruire depuis la racine du dépôt avec Java 25

```sh
./apache-maven-3.9.6/bin/mvn package
(cd ClientMod && sh gradlew build)
(cd Site-Cantale/web && node_modules/.bin/tsc --noEmit --incremental false && node --test tests/*.test.mjs)
```

La commande Maven écrit dans `target/`, versionné ici. Pour rejouer le sous-ensemble SQL, utiliser uniquement un schéma local neuf sans données, un utilisateur `braise` autorisé uniquement sur ce schéma et un pilote Connector/J sur le classpath des tests. Les tests refusent les adresses hors du format `jdbc:mysql://127.0.0.1:PORT/braise_test_SUFFIXE`. Fournir `CANTALE_LEDGER_TEST_URL` et `CANTALE_LEDGER_TEST_PASSWORD` dans l’environnement de cette seule exécution. Le scénario à deux connexions crée de vraies tables dans ce schéma.

```sh
./apache-maven-3.9.6/bin/mvn -Dtest=TerritoryLedgerTest,AuctionSaleTest,RouletteDeliveryTest -Dmaven.test.additionalClasspath="$MYSQL_CONNECTOR_JAR" test
```

## Mise en service et retour arrière

1. **Avant tout essai sur les données du serveur**, fermer les accès de jeu et suspendre les écritures du site. Sauvegarder ensemble les mondes, les fichiers de joueurs, le dossier du plugin, les JAR, la version web et la base. Vérifier la restauration sur une copie. Les préférences, la réserve et la sauvegarde d’équipement des mini-jeux sont dans les données persistantes des joueurs. Une sauvegarde SQL seule ne les couvre pas.
2. Sur une copie isolée, **démarrer d’abord le nouveau plugin**. Vérifier les tables `territory_dues`, `cantale_public_wealth` et `cantale_deliveries`, les droits SQL et les soldes. Contrôler les royaumes avant le premier passage des taxes. Aucune sanction n’a été exécutée sur les royaumes historiques pendant cette recette.
3. Déployer ensuite les lecteurs web correspondants. Vérifier la confidentialité depuis deux comptes, le lien Minecraft, la file de roulette et la publication Discord. Conserver les paiements désactivés. Vérifier les stations avec `/crate station list` et les permissions du staff.
4. Valider à plusieurs sur le futur hébergement. Contrôler Bedrock via Geyser et Floodgate, les versions Java via Via, les anti-triches, les alertes de siège, les pertes de connexion et la reprise après interruption brutale. Vérifier les stocks, les soldes et les gains après redémarrage. Les essais locaux ne garantissent pas la reprise après une coupure entre un commit SQL et l’écriture du fichier joueur.
5. Pour revenir en arrière, refermer les accès, conserver une copie de l’état en échec et restaurer le jeu, les données joueur, la base et la version web du même instant. Rapprocher les mouvements intervenus depuis cette sauvegarde avant de rouvrir. Une ancienne version du plugin ignore la réserve et les échéances.
