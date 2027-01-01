# Cantale S1 · Guide du serveur de test

## Fonder un royaume et agrandir la carte

Utilise `/mondes build`, puis `/rtp` depuis le Build. Choisis un terrain libre à distance des autres royaumes et des zones protégées, puis lance `/r create Aurore`. La création est gratuite. Le premier chunk est revendiqué et la position devient le point de retour du royaume.

L’ancien réglage S1 comptait deux joueurs sans royaume, fondateur compris, à 32 blocs ou moins. Il imposait une présence de groupe à la fondation. Le seuil `factions.min-members-create` vaut désormais 1.

Build et Warzone ont été recréés en terrain normal sur Cantale-test. La carte Build faisait 59 999 968 blocs de côté avant la modification. Cette valeur correspondait à la limite du monde. Seuls les chunks chargés avaient été générés. La nouvelle bordure ne déclenche aucune prégénération.

**Exemple de croissance** — Jusqu’à 5 joueurs simultanés sur le serveur, la carte mesure 2 048 × 2 048 blocs. Au sixième joueur elle passe à 2 560, au onzième à 3 072. Le plafond de 8 192 est atteint à 61 joueurs. La taille acquise reste enregistrée dans le monde, y compris si tout le monde se déconnecte. Avec les 20 places actuelles, une croissance automatique depuis le départ atteint au plus 3 584 blocs.

| Commande | Effet |
| --- | --- |
| `/mondes bordure` | Affiche la longueur d’un côté et le mode de croissance. |
| `/mondes bordure fixe 4096` | Fige la taille à 4 096 blocs de côté. |
| `/mondes bordure regle 2048 512 5 8192` | Définit dans l’ordre le côté initial, le gain en blocs, la taille du groupe de joueurs et le plafond. |
| `/mondes bordure auto` | Rétablit les paramètres de croissance par défaut. Conserve une taille déjà acquise dans la limite du plafond. |

Seuls ADMIN, OWNER et la console peuvent modifier la règle. Les tailles acceptées vont de 512 à 60 000 blocs de côté. Pour réduire, il faut ajouter `confirmer` à la commande. Par exemple, pour revenir au départ, utilise `/mondes bordure fixe 2048 confirmer`, puis `/mondes bordure auto`. Le serveur refuse une réduction qui exclurait un joueur connecté, le spawn, un claim, un home ou un warp enregistré. Vérifie aussi les constructions libres et les anciennes positions des joueurs déconnectés.

## Organiser un événement

`/event` et `/events` sont équivalents. Le point d’arrivée reste disponible entre deux sessions tant qu’il est ouvert. Seuls ADMIN et OWNER peuvent le gérer en jeu.

1. Place-toi à l’arrivée souhaitée, hors de la fosse de combat. Utilise `/event create Colisee 12`. Le point ouvre immédiatement. Le nom accepte 1 à 32 lettres sans accent, chiffres, tirets et caractères de soulignement.
2. Pour préparer le terrain sans arrivées, utilise `/event close Colisee`. La fermeture suspend aussi les protections de ce point.
3. Déplace-toi au nouveau spawn et tape `/event setspawn Colisee`. Utilise `/event pvp Colisee 12` pour interdire les coups dans un rayon horizontal de 12 blocs. Valeurs admises de 0 à 512. Zéro retire seulement cette protection locale. Les règles du monde et de l’arène restent en vigueur.
4. Vérifie `/event info Colisee`, puis `/event open Colisee`. Lance `/event start arena tournoi Colisee` ou, pour une course sans tournoi, `/event start parkour Colisee`. Types disponibles `arena`, `parkour`, `dropper`, `koth`, `manhunt` et `uhc`.
5. **Participants** — `/event join` rejoint la session. Hors session, `/event tp Colisee` et `/event join Colisee` conduisent au point. Quand ce point sert de spawn au mini-jeu actif, y aller inscrit aussi le joueur.
6. **Public** — `/event spectate` permet de regarder. `/event leave` permet de sortir. Pour un duel encadré sans mini-jeu, utilise [le mode combattant et ses équipes](ARENE_COMBATTANT.md).
7. `/event status` affiche la session. `/event stop` la termine et déverrouille le point. `/event close Colisee` suffit pour le garder hors ligne. `/event delete Colisee` retire définitivement la destination sans confirmation supplémentaire.

Pour les warps ordinaires, consulte [le guide des warps](GUIDE_EVENTS_ET_WARPS.md).

## Quêtes, collections et prestige

`/quetes` propose un catalogue de 100 objectifs distincts. Chaque nouveau tirage pioche parmi les récoltes, le minage, la cuisson et les monstres, avec des objectifs de déplacement ou de PvP possibles. Une quête personnelle peut être active dans chaque période simultanément. Les épreuves de royaume sont des courses collectives.

| Période | Solo | Dont rares | Royaume |
| --- | ---: | ---: | ---: |
| Jour | 16 | 4 | 24 |
| Semaine | 12 | 3 | 16 |
| Mois | 10 | 3 | 12 |
| Saison | 8 | 2 | 10 |

Pour abandonner une quête personnelle, clique sur la quête active puis confirme l’abandon. Elle disparaît pour toi jusqu’au prochain renouvellement de sa période. Le jeu ne la remplace pas et le bonus de série complète devient inaccessible pour cette période. Tu peux aussitôt en accepter une autre. Le royaume et les autres joueurs conservent leurs objectifs.

Une quête rare porte une étoile bleue. L’objectif augmente de 25 % et le bonus de 750 Cantox s’ajoute à la récompense habituelle. Une quête solo terminée rapporte 40 points de prestige. `/daily` en rapporte 25.

Le menu `/prestige` montre les conditions du prochain rang personnel P, les progrès et le prix. Clique sur le passage de rang, vérifie le prix, puis confirme. Le paiement en Cantox, la promotion et les Couronnes sont enregistrés ensemble. Les points supplémentaires restent disponibles pour le prochain rang. Les anciens rangs restent acquis. Le niveau du royaume R continue de progresser séparément.

| Rang | Points cumulés | Coût en Cantox | Rares terminées | Collections requises |
| --- | ---: | ---: | ---: | --- |
| P1 | 500 | 5 000 | 1 | 1 catégorie au palier 1 |
| P2 | 1 500 | 15 000 | 3 | 2 catégories au palier 1 |
| P3 | 3 500 | 40 000 | 6 | 3 catégories au palier 2 |
| P4 | 7 000 | 90 000 | 12 | 4 catégories au palier 2 |
| P5 | 12 000 | 175 000 | 20 | 5 catégories au palier 3 |
| P6 | 20 000 | 350 000 | 32 | 6 catégories au palier 4 |

Ces seuils sont un premier équilibrage pour les essais. Une catégorie visible compte une seule fois dès qu’une de ses entrées atteint le palier demandé. Par exemple, le blé et les carottes comptent ensemble pour une catégorie, les cultures. Ajouter le diamant au même palier valide une deuxième catégorie, le minage. Les paliers atteints comptent même si la récompense reste à récupérer.

`/collections` distingue les clefs de vote, rares, épiques, mythiques et légendaires. Le total est préservé. Les nouvelles ouvertures alimentent le type correspondant et le total. Les anciennes ouvertures enregistrées uniquement dans le total ne peuvent pas être ventilées après coup.

## Warzone et équipement

La Warzone mesure **528 × 528 blocs**, centrés sur 0,0. Le PvP y est ouvert 24 h sur 24, y compris hors des heures de siège. Les règles des espaces protégés et des sessions encadrées s’appliquent toujours. Pour y aller, utilise `/mondes warzone`.

- Une mort PvP ordinaire transfère les objets au tueur. Le jeu essaie son inventaire, son coffre privé puis son coffre de l’Ender. Le surplus tombe au sol avec la protection de la victime. Une déconnexion en combat suit les règles du lieu.
- En cas de mort sans tueur, le butin tombe. La victime peut le reprendre tout de suite et les autres joueurs doivent attendre cinq minutes.
- Le Hub, les participants aux mini-jeux et les combattants enregistrés conservent leur inventaire selon les règles de ces modes.
- La Cantalame conserve ses enchantements. Tranchant I arrive à 5 éliminations, V à 25 et X à 75. Le compteur plafonne à 100 et crédite au plus trois éliminations du même joueur par jour pour cette épée.
- Chaque pièce du Garde apporte un quart du bonus complet. L’ensemble donne six cœurs, 30 % de vitesse et 25 % de saut supplémentaires. Il ne procure aucun multiplicateur direct de dégâts sortants. La compétence Chevalier du royaume agit séparément sur les dégâts infligés et reçus en Warzone.

## Guerre entre royaumes

1. Un chef ou un membre autorisé à déclarer la guerre lance `/r war Boreal`. Le royaume adverse répond par `/r war Aurore` dans les 15 minutes. À l’acceptation, chaque banque paie 25 000 Cantox.
2. En Warzone, un joueur établi qui tue un nouveau d’un autre royaume peut ouvrir un **casus belli**. Un joueur est considéré nouveau pendant ses sept premiers jours ou tant qu’il reste P0. Cinq éliminations d’un royaume par un autre en 24 h peuvent aussi déclencher ce droit. Le royaume victime dispose de 24 h pour demander une restitution avec `/r war restitute` ou choisir la guerre avec `/r war accept-casus`.
3. Sur les territoires du Build, la fenêtre de vulnérabilité va de **18 h à 22 h, heure de Paris**. La commande staff `/waradmin window` indique l’état effectif. Les options `open`, `close` et `auto` permettent de la forcer ou de rétablir les horaires. La guerre ouvre les combats entre adversaires sur les territoires concernés pendant ce créneau. Les claims renforcés disposent de protections supplémentaires.
4. Un officier ou un chef obtient une bannière avec `/r banniere` et la place dans un claim ennemi non renforcé pendant la fenêtre. La pose exige une guerre active. Le siège dure 20 minutes. La restauration progressive des blocs enregistrés commence 30 minutes après la fin. Les attaques de kit exigent une guerre et un territoire ennemi pendant la fenêtre. Seuls les impacts enregistrés pendant un siège actif entrent dans sa file de restauration.
5. Le cœur se pose sur un claim du royaume. Il possède 200 PV et gagne 20 PV par architecte, jusqu’à cinq. Sa destruction ouvre le pillage aux royaumes ennemis pendant 15 minutes dans le chunk du cœur et les huit chunks voisins appartenant au défenseur, sous réserve de la fenêtre de guerre. Après 30 minutes, il faut un nouveau cœur et 50 000 Cantox en banque pour le reposer.
6. La paix se demande par `/r peace Boreal` et doit être acceptée en retour. `/r surrender Boreal` met fin à la guerre unilatéralement, avec jusqu’à 50 000 Cantox de réparations prélevées sur le solde disponible du royaume.

### Acheter du matériel de siège

Ouvre `/shop guerre`, `/shop siege` ou le bouton **Arsenal de siège** dans le rayon Guerre. Sélectionne le kit puis confirme. Il faut une place libre dans l’inventaire et le solde personnel est débité. La commande directe `/shop siege <identifiant>` achète immédiatement.

| Identifiant | Prix personnel en Cantox | Usage |
| --- | ---: | --- |
| `coeur` | 200 000 | Défendre le royaume. Un seul cœur actif par royaume. |
| `tnt-sismique` | 250 000 | Dégâts aux blocs et 40 PV au cœur proche. |
| `tnt-thermique` | 300 000 | Faiblesse et lenteur dans un rayon de six blocs et 15 PV au cœur proche. |
| `belier` | 750 000 | Trois charges. Clic droit contre un mur puis rester immobile, bélier en main, pendant 30 s ou 45 s sur terrain renforcé. Brèche et 25 PV au cœur proche. |

Le rayon Guerre vend également bouclier, arc, arbalète, flèches spectrales, briquet et toiles d’araignée. Ces six articles sont proposés à l’achat uniquement. La TNT ordinaire n’a pas les propriétés d’un kit de siège.

## Prestige de royaume

Ouvre `/r prestige` ou clique sur le bouclier de `/prestige`. Chaque quête de royaume remportée rapporte 50 points. Les points et les victoires sont cumulés. Seules les quêtes de royaume hebdomadaires, mensuelles ou saisonnières comptent aussi comme victoires longues. Le nombre de chunks correspond aux claims détenus au moment du paiement.

| Rang visé | Points | Chunks | Victoires longues | Prix du passage en Cantox |
| --- | ---: | ---: | ---: | ---: |
| R1 | 200 | 2 | 0 | 25 000 |
| R2 | 600 | 4 | 1 | 75 000 |
| R3 | 1 400 | 8 | 2 | 175 000 |
| R4 | 2 800 | 12 | 4 | 350 000 |
| R5 | 5 000 | 16 | 8 | 750 000 |

Tous les membres peuvent consulter la progression et les nouveaux quotas. Seul le chef peut cliquer sur le passage de rang, puis confirmer le débit de la banque du royaume. Chaque paiement figure au journal bancaire. Les rangs acquis restent en place et les points en trop sont conservés pour la suite. Les rangs s’achètent dans l’ordre.

## Statio-Lytras, échanges et cuisson

- **Vol**. En survie, fais un clic droit avec une Statio-Lytras dans un claim de ton royaume, hors combat et hors événement. Chaque objet ajoute 15 minutes. Un essai hors territoire conserve l’objet. La barre en haut de l’écran affiche le temps restant et devient rouge pendant la dernière minute. Consulte aussi `/fly temps`.
- **Limites**. Passer en terrain libre ou dans un claim étranger, y compris par téléportation, coupe le vol. Reviens chez toi et tape `/fly` pour repartir. Le compte à rebours continue même si tu coupes le vol ou te déconnectes. Le vol natif des modes créatif et spectateur reste indépendant.
- **Échanges**. Tape `/trade Pseudo`. Le destinataire a 60 secondes pour cliquer dans le chat ou répondre par `/trade accept` ou `/trade decline`. L’interface s’ouvre pour les deux joueurs après acceptation. Dépose tes objets et fixe ta contribution en Cantox avec `/trade money 250`. Vérifie les deux offres avant de confirmer. `/trade` seul rouvre une session existante ou propose de saisir un pseudo.
- **Cuisson**. Les VIP, GOAT et administrateurs peuvent utiliser `/cook` sur la pile ordinaire tenue en main principale. Le four doit avoir une recette Minecraft compatible. Les objets personnalisés sont refusés. Cette cuisson ne donne ni expérience ni progression de quête. Elle est bloquée en combat, en événement et pendant un échange.

## Installer les caisses au spawn

Un ADMIN ou un OWNER peut désigner les blocs du décor comme points d’ouverture. Aucune caisse spéciale à distribuer. Dans le Hub, place un bloc compatible, vise-le à six blocs maximum puis lance la commande. Utilise des conteneurs vides.

| Récompense | Bloc et geste du joueur | Commande de placement | Animation | Premier et dernier paliers |
| --- | --- | --- | --- | ---: |
| Cadeau du Roi | Clic droit sur un tonneau ou un métier à tisser | `/crate station vote` | Verte | 10 à 3 000 |
| Trésor Public | Clic droit avec la clef rare sur un coffre simple, normal ou piégé | `/crate station rare` | Bleue | 5 à 1 000 |
| Médaille du Tournoi | Clic droit sur une balise ou une table d’enchantement | `/crate station epic` | Violette | 3 à 250 |
| Pièce Mythique | Jeter une pièce à la fois dans l’eau ou un chaudron d’eau, à trois blocs au plus du point choisi | `/crate station mythic` | Rose | 2 à 80 |
| Ticket Légendaire | Clic droit avec le ticket pour enregistrer la demande et poursuivre avec le staff sur Discord | Aucun bloc | Dorée | 1 à 15 |

Les cinq collections comportent chacune 12 paliers. Le total de toutes les ouvertures garde sa progression distincte. La fermeture de l’animation n’annule pas le tirage.

`/crate station list` affiche les emplacements. Chaque nouvelle sélection remplace le point de cette rareté et reste enregistrée dans le Hub. Pour revenir aux règles de `crate.yml`, utilise par exemple `/crate station rare reset`. Un joueur peut vérifier la règle et le lieu avec `/crate preview rare`.

Au déploiement sur Cantale-test, aucun point n’est imposé en attendant la construction du spawn. Le clic droit avec la clef rare fonctionne donc partout, et les autres objets acceptent tout bloc compatible. Le ticket légendaire requiert la liaison du compte et le service Discord pour le suivi automatique.

## Personnaliser les PNJ du Hub

`/npc list` affiche les identifiants. Sur Cantale-test, le marchand est le 1, le maître des quêtes le 2, l’archiviste le 3, le guide le 4, le commissaire HDV le 5, le maître des événements le 6, le chasseur de primes le 7 et le changeur le 8.

1. En ADMIN ou OWNER, place-toi au futur emplacement du marchand dans le Hub, oriente-toi comme lui et tape `/npc move 1`.
2. Pour lui donner l’apparence d’un joueur, utilise `/npc skin 1 Anox26`. Le mannequin conserve la fonction du marchand. Le rendu dépend de la résolution du profil Java par le client.
3. Pour retrouver le villageois en tenue de métier, utilise `/npc skin 1 reset`.

Les nouvelles apparitions de créatures et les générateurs sont désactivés dans le Hub. Les PNJ Cantale restent autorisés. Les animaux qui étaient déjà là ont été conservés.

## Contrôles visuels sur Cantale-test

Accepte le pack serveur Braise en te reconnectant. Si tu conserves une ancienne copie personnelle de Cantale, désactive cette copie pendant l’essai. Consulte `/shop custom` et compare le Multi-Cantool avec l’objet de ton inventaire. Dans `/collections`, vérifie notamment le vindicateur, la fleur-torche, le quartz et la monnaie. Équipe les quatre pièces du Garde puis vérifie la silhouette dans l’inventaire et en F5. Les anciennes pièces équipées reçoivent le modèle porté à la connexion ou à l’équipement.

Le script `python3 scripts/build_braise.py "/chemin/vers/26.3.jar" --output target/recette-services/Cantale-Braise-26.3-services.zip` reconstruit le pack à partir de l’archive originale `Cantale-S1-26.3.zip` placée à la racine du projet. Le JAR demandé est celui du client Java 26.3. Les nouvelles icônes du Cantox et de la Statio-Lytras sont dans `assets/braise/`. L’archive proposée à la connexion porte l’empreinte SHA-1 `53c1edfe1ae26649847a11fe2035123a9fcda879`.
