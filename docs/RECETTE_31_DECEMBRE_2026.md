# Recette Cantale-test du 31 décembre 2026

**Instance locale** — Paper 26.3 build 278, Java 25, `127.0.0.1:25565`. Pack Braise facultatif sur le port local 25566. Rapport de départ et complément du 31 décembre lus ensemble. L’état du compte Anox26 OP a été conservé, achats et récompenses compris. Le serveur Discord réel et la production sont restés hors de cette intervention.

## Parcours en jeu

Commencer avec la fenêtre habituelle de 1022 × 664, le pack accepté et l’échelle d’interface automatique. Noter aussi la résolution en pixels indiquée par F3. Refaire les écrans aux échelles disponibles 1 et 2, puis avec le pack refusé. Pour toute anomalie, relever la langue, l’échelle, le monde, le grade, la taille et la capture complète. Une mesure de police ne valide pas à elle seule une capture sur écran Retina.

| Parcours | Résultat attendu et précaution |
| --- | --- |
| `/cantale` → Boutique Admin → Blocs & Matériaux | Titre « Blocs & Matériaux » et article « Pierres ». Vérifier les prix et les indications de clic au survol. En mode achat, le clic gauche achète une unité et Maj + gauche en achète 64. Contrôler le mode actif avant de cliquer. |
| `/collections` → Cultures | Chercher « Blé » et « Fleur-torche », vérifier aussi les pages des paliers. La casse autorisée d’un blé mûr alimente le compteur dans le code. L’observation 0 → 1 avec ramassage ne permettait pas de séparer les deux actions. Pour isoler la casse, rester loin du butin et rouvrir le menu. |
| `/guide`, puis `/guide next` | Titres lumineux, texte clair et commandes contrastées sur les dix pages. Contrôler de jour et de nuit. Éviter `/guide skip` si la progression initiale doit être conservée. |
| `/quetes` → Solo → Jour | Avec une quête active, survoler une autre quête de la même période. Le nom de la quête en cours et la restriction doivent être visibles. Cliquer sur l’autre montre une barrière et une explication dans le menu, avec un son. Ne pas confirmer l’abandon pour ce test. |
| `/quetes royaume`, puis `/quetes` → Royaume → période | Lire l’objectif, la progression, le leader, la fin de rotation et les récompenses. Utiliser Actualiser pour mettre à jour le délai. `/r prestige` permet de voir les conditions du prochain rang sans les payer. |
| `/ah` → Mes ventes | Si la liste est vide, tenir une pierre ordinaire et faire `/ah sell 1 10` uniquement sur le banc. Dans le marché, sa propre annonce renvoie à Mes ventes. Dans Mes ventes, l’infobulle annonce l’annulation avec confirmation. Vérifier le retour de l’objet et la disparition de l’annonce. L’achat reste proposé aux autres joueurs. |
| `/cantale` → Activer le mode trace | Le menu avertit du passage en créatif, de la mise de côté de l’inventaire et de l’enregistrement des actions. Choisir Annuler doit laisser l’inventaire intact. Le bouton est réservé au staff habilité. Si la trace est activée, choisir Arrêter le mode trace et confirmer pour restaurer inventaire, mode et position et générer un rapport. **Sortir avant toute déconnexion ou coupure**, la sauvegarde de session est en mémoire. La commande directe `/moderation` reste une bascule immédiate. |
| `/mondes` → Hub, `/events`, `/crate station list` | Huit PNJ espacés face au spawn. Tester leurs noms et le clic sur chacun, de jour et de nuit. L’aide de création d’événements est conditionnée aux droits admin dans le code. Refaire avec un compte ordinaire. Le tonneau Cadeau du Roi est en `0 -60 0`, le coffre Trésor Public en `0 -60 1`. |
| `/money`, coffre rare, `/money` | Pour un essai avec consommation, noter la pile de clés et le solde avant et après. Au besoin, `/crate give Anox26 rare 1` donne une nouvelle clé locale. Le sous-titre doit être limité au nom, le détail figure dans le chat. Le tirage peut varier. |

### Ce qui a été reproduit ou mesuré

- **Boutique confirmée.** L’ancien titre occupait environ 179 pixels logiques pour 160 disponibles. Le nouveau en occupe 89. Le budget des noms de catégorie est fixé à 154 avec troncature des noms longs.
- **Récompense signalée, débordement exact à revoir en jeu.** Pour « Bénédiction Rare », la ligne complète occupait environ 428 pixels après doublement, contre 168 avec le nom seul. Le texte initial tient dans le modèle à 1022 × 664 aux échelles 1 et 2. Les facteurs 3 et 4 simulés descendent sous 240 pixels logiques de hauteur. Ils n’établissent pas les réglages réellement utilisés. Le nom est désormais borné à 144 pixels avant doublement.
- **Libellés et contraste confirmés dans le code.** Le plugin exposait des identifiants techniques dans la boutique, les collections et l’hôtel des ventes. Les menus concernés ont des libellés français. Les icônes de menu masquent les attributs vanilla superflus. Les nouveaux générateurs masquent l’avertissement technique et gardent leur identité Cantale, vérifiée sur Paper. Les objets anciens et les textes natifs peuvent suivre la langue du client, ici en anglais. Le client et le pack sont inchangés. Les pictogrammes de quête problématiques ont été remplacés par du texte. Les caractères de l’échantillon sont disponibles dans la police bitmap du client. L’origine exacte des carrés reste à confirmer.
- **Quêtes et vente confirmées.** Le banc a obtenu une première acceptation puis un refus pour période occupée. La seconde tentative conserve la première quête. Le décalage entre l’infobulle d’achat et l’action d’annulation venait du réemploi du texte du marché. Le test vérifie les trois cas, annonce tierce, personnelle publique et personnelle dans Mes ventes.
- **Modération confirmée.** Le bouton lançait directement la commande. Sur Paper isolé avec joueur simulé, aucun appel en l’absence de droits, à la première ouverture, après annulation ou perte de droits. Une confirmation valide déclenche un appel simulé. Le test n’envoie aucun rapport.

### Quêtes de royaume

Les rotations suivent l’heure de Paris. La journée change à minuit, la semaine le lundi à minuit, le mois le premier à minuit et la saison à sa date de fin. Les tests couvrent le changement d’heure. Le premier royaume qui termine remporte **50 points de prestige**. Avec les paramètres locaux, chaque contributeur encore membre du royaume gagnant reçoit **400 Cantox**. Le classement ajoute 2 000, 1 200 et 800 Cantox. Les trois clés sont épique, rare et rare. Le premier de la semaine a en plus 15 % de chance de recevoir un générateur. Le code crédite les Cantox par identifiant, mais les objets bonus nécessitent une présence en ligne à la remise.

La contribution qui termine l’objectif est désormais comptée avant le classement et limitée au reste à faire. La lecture d’un royaume réutilise la connexion SQL pour les membres et les claims, évitant le blocage observé avec une seule connexion SQLite. L’ordre de deux contributions égales n’a pas de départage explicite. Les égalités, déconnexions, remises simultanées et seuils adaptés au nombre de membres restent à tester avec plusieurs comptes. Aucun rééquilibrage n’a été appliqué.

## Cantalame en main principale

Le module distinct `RecetteCantale.jar` est installé sur Cantale-test seulement. Il vérifie le chemin réel du serveur, l’adresse locale et le port 25565. Il exige un joueur OP avec la permission `recette.cantalame`, de grade ADMIN ou OWNER. La console a bien été refusée. Deux Cantalames à zéro étaient déjà présentes dans l’inventaire sauvegardé. Il suffit d’en tenir une, de lancer **`/testlame tout`** puis de survoler « avant » et « après » dans le chat. Seule une vraie Cantalame marquée par le plugin est acceptée.

| Commande | Éliminations | Effets attendus sur la copie |
| --- | --- | --- |
| `/testlame 4` | 4 → 5 | Débutant → Novice, Tranchant I |
| `/testlame 24` | 24 → 25 | Tranchant IV → V, Butin II → III, Aura de feu I |
| `/testlame 74` | 74 → 75 | Tranchant V → X, palier Divin. Les effets des paliers précédents restent. |
| `/testlame 99` | 99 → 100 | Palier maximal. Tranchant X, Butin V, Aura de feu III, affilage X et Solidité VII, avec les autres effets acquis. |
| `/testlame 100` | 100 → 100 | Plafond maintenu, aucun niveau supplémentaire. |

**Simulation uniquement.** L’outil clone l’objet tenu, reconstitue sur la copie les enchantements de progression du seuil choisi et simule un crédit sur une seconde copie. Il n’insère rien en inventaire, ne provoque aucune mort et n’écrit aucun gain. Le gestionnaire réel préserve désormais les enchantements étrangers et les niveaux déjà plus élevés. Vérifier « Original inchangé » et la description de l’arme en main. Une arme ancienne peut encore afficher « kills uniques » jusqu’au prochain crédit réel. Le plafond quotidien est de trois crédits par victime, par épée et par jour.

Sur Paper isolé, les cinq transitions ont donné les valeurs attendues de Tranchant. Une malédiction supplémentaire a survécu au passage de niveau et à la sérialisation des copies. L’original est resté identique. Quatre essais avec la même victime le même jour ont donné trois crédits. Les dégâts effectifs, l’attribution d’une élimination en combat, le feu, les zones sans PvP et la conservation après mort nécessitent deux joueurs dans une zone autorisée avec du matériel de test. Pour désactiver l’outil ultérieurement, déplacer son seul JAR hors de `plugins` serveur arrêté. Le JAR principal ne le contient pas.

## Pickantaxe, minerai et Multi-Cantool

**Défaut reproduit sur la configuration du mur.** À partir des pieds en `100.5 -60 100.5` et du centre `100 -57 103`, l’ancien carré allait de Y −60 à −56. Il touchait 20 des 25 pierres et laissait la rangée haute. Le témoin du banc a enregistré la face nord du bloc quand le joueur regardait vers le sud. Les deux faces opposées sélectionnent le même plan. Ce cas ne prouve pas une défaillance de toutes les orientations.

Le carré prend maintenant le bloc ciblé comme centre. La face de frappe choisit le plan, avec repli sur le rayon visé puis l’orientation. Le bloc central reste au traitement initial et ne peut plus être recassé via un autre objet Java représentant les mêmes coordonnées. Les voisins passent chacun par `Player.breakBlock` et les protections du serveur. Sont notamment exclus les blocs indestructibles, conteneurs et autres blocs à données, cœurs et chunks non chargés. Un coup consomme un usage.

- **Paper isolé.** Les six faces ont donné 25/25 et 4 000 → 3 999 sur six essais indépendants. Un voisin protégé par annulation et la bedrock sont restés intacts. Le centre refusé au Hub pour un joueur simulé sans droits a coûté zéro usage. Le banc utilise de vrais blocs et les écouteurs Paper avec un joueur simulé qui transmet les événements de casse. Les paquets d’un client, les drops complets et toutes les combinaisons de protections restent à vérifier.
- **Fer naturel en Ressources.** Sur l’ancien code, pioche ordinaire 2 → 3 puis outil custom 3 → 3. Le centre était déjà remplacé par de l’air au passage du suivi. Après correction, la quête mensuelle de test a fait 14 → 15 puis 15 → 16, puis 16 → 16 avec Toucher de soie. Une seconde passe finale a donné 16 → 17 → 18 → 18. Le suivi exclut Toucher de soie, sans filtre de monde ou d’origine du minerai dans cet écouteur. Plusieurs minerais dans le carré peuvent compter. Aucun ajustement du 0/2026 de tesyt. Le bloc artificiel du Hub seul ne suffisait pas à établir la cause.
- **À refaire côté client.** Utiliser une zone de test libre dont tout le carré est sacrifiable. En survie avec la Pickantaxe, viser le centre marqué du mur X 98 à 102, Y −59 à −55 et Z 103, puis tester mur perpendiculaire, sol et plafond. Contrôler 25 blocs éligibles et un seul usage par coup. Refaire en limite de claim avec un joueur non privilégié et avec un bloc central interdit. Pour le fer, choisir une quête correspondante active, noter le compteur et tester des minerais naturels isolés en Ressources sans puis avec Toucher de soie. En cas de besoin, `/customitem PICKANTAXE_NETHERITE_5X5 Anox26` crée un exemplaire neuf.
- **Multi-Cantool non retrouvé.** Dans les données du joueur avant et après intervention figurent une Pickantaxe Netherite 5×5 à 3 997 et un Multi-Cantool **diamant** 1×1 à 1 999. Le Netherite 1×1 à 3 999 n’apparaît pas dans ces cases. Son origine reste indéterminée. Le changement d’apparence envoyé au client pour cet outil est maintenant suspendu en créatif afin d’éviter les interactions avec les échanges de cases. Aucun objet ajouté automatiquement. Pour recréer un exemplaire local, libérer une case, faire `/customitem MULTI_CANTOOL_NETHERITE_1X1 Anox26`, puis casser un bloc ordinaire autorisé en survie pour passer de 4 000 à 3 999. C’est un remplacement. Vérifier les échanges de cases, la reconnexion et les usages avant d’en créer un autre.

## Hub

Les huit PNJ d’origine ont été déplacés en demi-cercle vers le sud du spawn, sur des blocs avec deux cases d’air. Le déplacement en base a été limité aux huit enregistrements initiaux vérifiés, sans migration automatique de placements personnalisés. Après sauvegarde, huit identifiants distincts dans le monde, avec au moins cinq blocs entre les positions. Aucun nettoyage de mobs.

Le slime et sept animaux du Hub avaient déjà les mêmes identifiants dans deux sauvegardes antérieures. L’hypothèse de nouvelles apparitions n’est donc pas établie. Les règles `spawn_mobs` et `spawner_blocks_work` sont désactivées au Hub. `spawn_mobs` reste activée en Build. Sur un Hub isolé sans créatures hors PNJ au départ, 20 tentatives dirigées (slime et mouton, jour et nuit, raisons naturelle, générateur, œuf, commande et plugin) et un slime de contrôle ont été refusés. Un événement de dégât direct de slime simulé a été annulé. La protection du joueur couvre aussi les projectiles de mobs. Les essais dirigés ne remplacent pas une observation passive prolongée de nuit ni un tir réel.

Pour contrôler les règles sans modifier le monde, utiliser ces commandes en OP.

```text
/execute in minecraft:world_hub run gamerule minecraft:spawn_mobs
/execute in minecraft:world_hub run gamerule minecraft:spawner_blocks_work
/execute in minecraft:world_factions run gamerule minecraft:spawn_mobs
```

## Discord et liaison

**Tests hors ligne réalisés.** Le banc Paper en boucle locale et SQLite a produit un code de six caractères et enregistré une demande légendaire en attente, sans connexion Discord. Les tests de service utilisent un hébergeur simulé, une base SQLite en mémoire et des comptes fictifs. Ils vérifient le pseudo incorrect, l’expiration, le rejeu, la liaison, le conflit, la déliaison et la mise en attente du retrait de rôles. Pour les tickets, ils contrôlent la notification de secours, la reprise après liaison, la réservation exclusive, les critères d’accès privé et le passage unique de `PENDING` à `OPEN`. Une déliaison avant la réponse de création du salon empêche désormais la validation SQL. La vérification d’accès simulée ne calcule pas les permissions effectives d’une guilde. Aucun jeton Discord utilisé, aucun message ni salon créé sur Discord.

**Intégration réelle à prévoir séparément**, uniquement avec une application et une guilde de recette privées, des comptes joueur et staff, des rôles et catégories dédiés, une base partagée de test et les droits de gestion requis. Aucun secret à coller dans le rapport. Ne pas utiliser les codes locaux sur le bot public.

1. Tester `/aide`, `/faq royaume`, `/status` puis `/bot-etat` en administrateur. Les réponses déjà vues par le joueur sur le bot public de révision `9c93d4a0` ne valident pas la liaison au serveur local.
2. Sur le banc relié uniquement, générer `/link` dans Minecraft, puis faire `/link code:<code> pseudo:<pseudo>` sur le Discord de test dans les dix minutes. Contrôler le refus du rejeu, les rôles, la déliaison, la reprise après panne et le pont de chat. Ne pas diffuser le code.
3. Distinguer ticket support et ticket légendaire. En guilde isolée, `/ticket setup` publie un panneau. Vérifier ouverture, visibilité depuis un tiers, `/ticket prendre`, `/ticket attente`, `/ticket suivi` et `/ticket close` avec les rôles adaptés. Dans un essai séparé, donner une clé légendaire au compte de recette avec `/crate give Anox26 legendary 1` et tester son clic droit uniquement si l’environnement est isolé de bout en bout. Vérifier le numéro, l’unicité du salon, le masquage au public et l’accès joueur/staff, y compris si la liaison change pendant la création.

**Dépendances locales.** Redis est inaccessible pour les relais web. Votifier/NuVotifier est absent pour Top-Serveurs. Les contrôles natifs prennent le relais en l’absence de GrimAC. Le banc local tourne sans bot Discord connecté. Aucun changement de production ou de configuration du client.

## Conservation des données et limites

- Les deux redémarrages ont été annoncés puis réalisés sans joueur connecté. Les sauvegardes se trouvent dans `~/Documents/Skydive/Cantale-test/sauvegarde-avant-recette-rapport-20261231-1609` et `sauvegarde-avant-confirmation-trace-20261231-1616`. La première conserve l’état d’origine des PNJ. Les archives couvrent les mondes, les joueurs, les extensions et les 83 tables SQL. Ne pas importer toute la base pour revenir sur un libellé. Avant un éventuel retour arrière, sauvegarder la progression récente et privilégier le seul JAR concerné, serveur arrêté.
- Les données du joueur avant et après démarrage sont identiques, avec 21 entrées d’inventaire. Les totaux vérifiés restent à 175 879 Cantox pour le joueur, zéro en banque de royaume, 40 claims, 707 de progression cumulée des quêtes, 175 904 pour les collections, aucune liaison ni demande légendaire sur Cantale-test. Les réglages du serveur, les YAML du plugin et le pack sont conservés.
- **Incident distinct de taxe.** À 16 h 15, tesyt avait 0 sur 200 Cantox exigés. La version locale de MySQL rejette `LIMIT` dans la sous-requête `IN` de `removeOldestClaims`. L’ancien journal annonçait 40 retraits malgré l’erreur. Le résultat réel est maintenant affiché et un échec SQL du paiement ne déclenche pas la sanction. L’échec de retrait est confirmé dans le journal corrigé, avec 40 claims toujours présents en base. La requête de retrait reste incompatible. L’activer ici exposerait les 40 claims à une suppression automatique. Valider cette sanction séparément sur des données jetables.
- **Retours du joueur uniquement.** Vol Statio-Lytras cumulé jusqu’à environ 29 min 43 s, coupure en Wilderness et au Hub, réactivation en claim, refus de `/fly` hors claim. Revoir combat, expiration et reconnexion avec `/fly temps`. Les contrôles rapportés de banque, permission de claim, home, warp, coffre privé, vente de diamant, caisses, cuisson et HDV portent sur un seul compte privilégié. Wanted, grades, votes et classement vide restent des observations. La réouverture d’un menu ne démontre pas à elle seule une persistance complète.
- **Recette à deux comptes.** Tester `/trade <pseudo>` avec acceptation, annulation puis déconnexion, achat HDV par un tiers, protections et claims, courses de quêtes, `/pc`, événements et combat consenti. Rejouer l’économie avec fonds insuffisants, inventaire plein, double clic et déconnexion en cours d’animation. Relever solde, inventaire et historique avant et après. Les permissions ordinaires et le comportement sous concurrence restent ouverts.

## Reconstruction et contrôles reproductibles

Le JAR installé correspond aux sources vérifiées dans une copie de compilation, afin de préserver les sorties préexistantes de `target`. Les deux livrables sont dans `target/recette-rapport/`.

| Fichier | SHA-256 |
| --- | --- |
| `cantale-plugin-1.0.0-SNAPSHOT.jar` | `43aecfb53dbe1cb84efe6a5745323cd740f48276e026e3809b55fa735a28a72c` |
| `RecetteCantale.jar` | `6bd2a95b87e859369b6db5474ea82ef6378d4e13678227f826bd675420b4889a` |

La vérification Maven compte **199 tests réussis**, aucun échec, aucune erreur et aucun test ignoré. Parmi eux, 22 sont dans le paquet Discord. Dix tests de progression, promotion et siège ont été rejoués sur des tables temporaires MySQL avec le pilote Connector/J 9.2.0 de Paper ajouté au classpath de test. Ce sous-ensemble fait déjà partie des 199. Le banc Paper séparé sur `127.0.0.1:25579` est arrêté.

Depuis la racine du dépôt, avec Java 25 et les dépendances Maven déjà en cache, cette procédure utilise un répertoire neuf et ne déploie rien.

```sh
set -eu
export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
bench=$(mktemp -d)
cp -R src pom.xml "$bench/"
./apache-maven-3.9.6/bin/mvn -B -o -f "$bench/pom.xml" verify
server="$HOME/Documents/Skydive/Cantale-test"
client="$HOME/Library/Application Support/ModrinthApp/meta/versions/26.3/26.3.jar"
main="$bench/target/cantale-plugin-1.0.0-SNAPSHOT.jar"
sh tools/recette-locale/build.sh "$server" "$main" "$bench"
java -Djava.awt.headless=true -cp "$main" tools/recette-locale/VerifPolice.java "$client" "$server/cantale-resourcepack.zip"
```

Pour rejouer uniquement les 18 tests des six classes ciblées après cette procédure, utiliser la même copie de travail.

```sh
./apache-maven-3.9.6/bin/mvn -B -o -f "$bench/pom.xml" -Dtest=RecetteMenuTest,MiningPlaneTest,GuideContrastTest,QuestDisplayTest,OfflineLinkTicketTest,TerritoryTaxNoticeTest test
```

Les deux commandes Maven ont été rejouées avec succès. La mesure de police lit le client et le pack local sans changer les réglages. Le module de simulation est construit séparément. Ne pas le transférer sur un autre serveur.
