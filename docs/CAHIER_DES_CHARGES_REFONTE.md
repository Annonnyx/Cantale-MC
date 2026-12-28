# Cahier des charges — Refonte Cantale (Saison 1)

| Champ | Valeur |
|---|---|
| **Document** | Cahier des charges fonctionnel et technique — refonte complète |
| **Produit** | Serveur Cantale : plugin Paper + resource pack + mod Fabric optionnel + site `cantale.world` + bot Discord |
| **Version** | 1.2 |
| **Date** | 27 décembre 2026 |
| **Statut** | Figé pour implémentation Saison 1. Les décisions de conversation priment sur `cahier_des_charges_complet_cantale_v2.md` lorsque les deux divergent. |
| **Périmètre** | Gameplay, commandes, économie, guerres, events, clients, site, Discord, traçabilité dépôt |
| **Hors livrable immédiat** | Réécriture Horizon / Rust ; migration PostgreSQL / Supabase ; lots IRL |

Ce document prescrit le comportement attendu. Un développeur doit pouvoir implémenter la Saison 1 à partir de lui, sans relire les conversations.

**Règle dépôt :** aucun fichier ni dossier du dépôt n’est supprimé. Les systèmes retirés du gameplay restent dans le code, marqués dépréciés, et ne sont plus exposés aux joueurs.

**Priorité des sources :**

1. Décisions verrouillées de la refonte (identité, 4 mondes, vies retirées, prestige, Couronnes, guerres déclarées par les joueurs, etc.).
2. Inventaire du dépôt actuel (ce qui existe, ce qui est cassé, ce qui est un stub).
3. Document V2, uniquement pour les idées retenues (kit de siège, `/rshop`, `/sell`, fenêtres 18h–22h).

---

## Table des matières

1. [Contrôle du document](#1-contrôle-du-document)
2. [Contexte, vision, audience, non-objectifs](#2-contexte-vision-audience-non-objectifs)
3. [Stack technique, versions, clients](#3-stack-technique-versions-clients)
4. [Mondes et voyages](#4-mondes-et-voyages)
5. [Onboarding, kit, tutoriel, guide](#5-onboarding-kit-tutoriel-guide)
6. [Royaumes, grades, permissions, claims](#6-royaumes-grades-permissions-claims)
7. [Prestige joueur et prestige royaume](#7-prestige-joueur-et-prestige-royaume)
8. [Économie, shop, HDV, trade, rshop, boutique](#8-économie-shop-hdv-trade-rshop-boutique)
9. [Items custom, spawners, caisses, votes](#9-items-custom-spawners-caisses-votes)
10. [PvP, guerre, siège, loot, wanted](#10-pvp-guerre-siège-loot-wanted)
11. [Classements et saisons](#11-classements-et-saisons)
12. [Events, mini-jeux, tournois, KOTH](#12-events-mini-jeux-tournois-koth)
13. [Quêtes, collections, métiers, villageois](#13-quêtes-collections-métiers-villageois)
14. [Téléportation](#14-téléportation)
15. [Anti-triche, modération, outils staff](#15-anti-triche-modération-outils-staff)
16. [Discord, site, mod client](#16-discord-site-mod-client)
17. [Existant, à adapter, à retirer](#17-existant-à-adapter-à-retirer)
18. [Écarts oubliés dans la discussion](#18-écarts-oubliés-dans-la-discussion)
19. [Notes d’équilibrage](#19-notes-déquilibrage)
20. [Critères d’acceptation](#20-critères-dacceptation)
21. [Points encore ouverts](#21-points-encore-ouverts)
22. [Catalogue des commandes](#22-catalogue-des-commandes)
23. [Interfaces GUI](#23-interfaces-gui)

---

## 1. Contrôle du document

### 1.1 Historique

| Version | Date | Auteur | Nature |
|---|---|---|---|
| 1.2 | 28 décembre 2026 | Refonte Cantale | Boutique : abonnements Aventurier 2,99 €, VIP 5,99 €, GOAT 13,99 € / mois ; roulette hebdo sans Cantox. Paiement euros toujours « bientôt ». |
| 1.1 | 27 décembre 2026 | Refonte Cantale | Raretés boutique Couronnes : Commun 10, Rare 45, Épique 250, Mythique 1 000, Légendaire via ticket d’or. Prix en euros toujours ouverts. |
| 1.0 | 27 décembre 2026 | Refonte Cantale | Première version complète Saison 1 |

### 1.2 Documents liés

| Document | Rôle |
|---|---|
| `COMMANDS.md`, `docs/Commands.md` | Commandes actuelles (à réécrire après implémentation) |
| `docs/Overview.md`, `docs/Installation.md` | Stack actuelle Paper 1.21.11 |
| `ClientMod/CAHIER_DES_CHARGES.md` | Mod Fabric actuel (carte / minimap). Le **mod** reste hors Bedrock ; le **serveur** S1, lui, accepte Bedrock via Geyser. |
| `src/main/resources/plugin.yml`, `config.yml`, `shop.yml`, `events.yml`, `crate.yml`, `faq.yml` | Comportement live actuel |
| Document utilisateur V2 | Idées utiles, **non exhaustif**, plusieurs contradictions avec les décisions figées |

### 1.3 Vocabulaire

| Terme | Sens dans ce document |
|---|---|
| **Royaume** | Groupe de joueurs. Nom officiel partout (jeu, site, Discord). « Faction » reste un alias technique et `/f`. |
| **Cantox** | Monnaie 100 % in-game. Jamais vendue contre de l’argent réel. |
| **Couronnes** | Points boutique achetables et gagnables. Cosmétiques et QoL uniquement. Le joueur a **un seul solde**, affiché en Couronnes. Jamais vendues comme Cantox. Jamais un avantage PvP ou d’event. |
| **Rareté boutique Couronnes** | Palier d’article / de récompense boutique, **valorisé en Couronnes** : Commun, Rare, Épique, Mythique, Légendaire. Ce n’est pas une monnaie parallèle. |
| **Ticket d’or** | Demande staff / Discord pour un article **Légendaire** de la boutique Couronnes. Même esprit que le ticket Discord actuel des caisses Légendaire. |
| **Prestige joueur** | Progression individuelle. |
| **Prestige royaume** | Progression collective. Remplace le pouvoir. |
| **Claim renforcé** | Claim à protection accrue. **Jamais** nommé PASDIC côté joueur. |
| **Patrimoine** | Chunk de build exceptionnel protégé par le staff, indestructible même en guerre. |
| **Casus belli** | Motif de guerre ouvert par un kill en warzone, avec option de restitution. |
| **Fenêtre de siège** | Créneau 18h00–22h00 Europe/Paris où un assaut de claim est possible. |
| **Cœur de royaume** | Nexus posé dans un claim du défenseur. Objectif de siège. |
| **QoL** | Confort (vol en claim, coffres, homes). Jamais un avantage PvP ou d’event. |

---

## 2. Contexte, vision, audience, non-objectifs

### 2.1 Contexte

Cantale existe déjà : plugin Paper, claims, économie Cantox, HDV, caisses, votes, quêtes, collections, pass cosmétique, wanted, spawners, items custom, Discord embarqué, site Next.js, mod Fabric carte/minimap. L’identité publique actuelle est hardcore (« Trois vies », La Liste, deathban). Le dépôt tourne en **Paper 1.21.11 / Fabric 1.21.11 / Java 21**.

La Saison 1 est une **page blanche** : nouveaux mondes, nouvelle identité, joueurs à zéro. Les données de l’ancienne saison ne sont pas migrées vers le gameplay public.

### 2.2 Vision

Cantale est un serveur Minecraft **survie / royaumes**, **accessible**, jouable entre amis, **sans pression tryhard obligatoire**.

Le gameplay combine **trois piliers équivalents** :

- **Build** — bases, villages, claims, patrimoine.
- **PvP** — warzone, guerres, sièges, primes, events.
- **Farm** — ressources, spawners, shop, HDV, collections.

L’objectif saisonnier : former un royaume, progresser ensemble, grimper les **quatre classements** de royaume.

Un bâtisseur, un farmer, un commerçant et un combattant doivent pouvoir contribuer de façon comparable.

### 2.3 Audience

| Profil | Attente |
|---|---|
| Nouveau joueur Java vanilla | Jouable sans mod, tutoriel, kit, guide |
| Joueur Bedrock (Geyser) | Jouable dès la Saison 1, sans minimap Fabric |
| Joueur Fabric + mod Cantale | Minimap, carte, HUD nouvelle identité |
| Royaume casual | Claims protégés hors guerre, fenêtres de siège le soir |
| Royaume compétitif | Classements objectifs, sièges, warzone, events |
| Staff | Arbitrage des litiges, notation build, protection patrimoine, modération |

### 2.4 Identité publique

Le système **doit** :

- utiliser **Royaume** dans les messages, GUI, site, Discord, FAQ, règlement, resource pack ;
- exposer `/r` comme commande principale et `/f` comme alias strict ;
- retirer de l’identité publique : « Trois vies », « La Liste », deathban, « hardcore », « Pas une de plus ».

Le système **ne doit plus** présenter Cantale comme un serveur à vies limitées.

### 2.5 Non-objectifs Saison 1

- Faire tourner le plugin Paper ou le mod Fabric sur `horizon-server`. Horizon **n’exécute pas** les jars Bukkit/Paper ni les jars Fabric.
- Réécrire le gameplay en Rust pour la Saison 1.
- Migrer MySQL vers PostgreSQL / Supabase.
- Promettre des lots IRL au lancement.
- Vendre des Cantox, des vies, des clés P2W, ou tout avantage PvP / event.
- Autoriser JourneyMap, Xaero, VoxelMap ou toute autre minimap tierce.
- Conserver le monde legacy `world` comme monde de claims.
- Conserver raids sans guerre, pouvoir, Serial Killer, runes, Statio-Lytras, empires, mode secret payant.

---

## 3. Stack technique, versions, clients

### 3.1 Runtime Saison 1

| Composant | Cible Saison 1 |
|---|---|
| Serveur de jeu | **Paper 26.3** (canal stable). Au 27 décembre 2026, Paper 26.3 build 278 est le dernier stable. Paper 26.4.1 existe encore en **beta** : il n’est **pas** le runtime S1. |
| Java serveur | **Java 25** (exigence Paper 26.3 / Minecraft 26.3) |
| Plugin | `CantalePlugin` porté de 1.21.11 vers Paper 26.3 |
| Protocole clients plus récents | **ViaVersion** (clients 26.4 et 26.4.1 sur serveur 26.3) |
| Protocole clients plus anciens | **ViaBackwards** |
| Bedrock | **Geyser** + **Floodgate** dès la Saison 1 |
| Anti-triche | **GrimAC** + module natif Cantale |
| Base | **MySQL** partagée plugin + site. Redis conservé. SQLite reste un fallback de développement. |
| Proxy | Velocity déjà prévu dans le dépôt (`network.velocity-secret`). S1 peut tourner Paper seul ou derrière Velocity. |
| Site | Next.js `Site-Cantale/web`, `cantale.world` |
| Discord | Bot JDA actuellement embarqué dans le plugin. S1 le conserve embarqué. Un découplage microservice est hors S1. |
| Resource pack | Pack Cantale unifié, proposé à la connexion |
| Mod client | Fabric **optionnel**, build de référence **26.3**. Un build 26.4.1 est fourni si Fabric le permet ; sinon les clients 26.4.1 jouent vanilla via ViaVersion. |

Horizon (`horizon-rust/horizon`, `horizon-server`) est un **client Java compatible plus tard**, pas le runtime S1. Un client Horizon qui parle le protocole Java supporté pourra rejoindre Paper comme n’importe quel client Java, sous réserve de tests. Le plugin Paper et le mod Fabric **ne s’exécutent pas** sur Horizon.

### 3.2 Plage de clients supportée

Le serveur S1 tourne en **protocole 26.3**. La rétrocompatibilité est assurée aussi loin que raisonnable, avec une plage **garantie** plus étroite que le maximum théorique de Via.

| Client | Statut S1 | Notes |
|---|---|---|
| Java **26.3** | Natif, référence | Resource pack 26.3 |
| Java **26.4** et **26.4.1** | Supporté via ViaVersion | Dernière Java Mojang au 27 décembre 2026 : 26.4.1 |
| Java **26.0 à 26.2** | Supporté via ViaBackwards | Gameplay complet visé |
| Java **1.21.11** | Supporté via ViaBackwards | Ancienne version du dépôt ; tests de non-régression GUI / items |
| Java **1.21.0 à 1.21.10** | Best-effort | Connexion possible ; bugs d’affichage d’items custom acceptés |
| Java **< 1.21** | Non supporté | Kick avec message clair |
| Bedrock **26.40 à 26.71** | Supporté via Geyser + Floodgate | Plage Geyser au 27 décembre 2026 |
| Bedrock plus ancien | Non supporté | Bedrock se met à jour tout seul |
| Horizon | Client compatible plus tard | Pas de runtime serveur S1 |

Geyser émule un client Java **26.4.1**. Sur un serveur Paper 26.3, **ViaVersion est obligatoire** pour Bedrock.

Quand Paper 26.4.1 passera en **stable**, une montée de version serveur pourra être planifiée. Elle n’est pas un prérequis d’ouverture S1.

### 3.3 Bedrock

Dès la Saison 1 :

- Geyser-Spigot (ou Geyser derrière Velocity) + Floodgate.
- Auth Floodgate : les comptes Bedrock ont un UUID Floodgate distinct ; liaison Discord / site via `/link` comme Java.
- Toutes les commandes, GUI coffres, shop, HDV, trade, claims, guerres, events doivent être utilisables au tactile / manette, avec des fallbacks si un clic shift n’existe pas.
- **Pas de minimap Fabric** sur Bedrock. Les claims restent visibles via `/r map` (GUI) et messages d’entrée / sortie de claim.
- Resource pack : Geyser convertit le pack Java autant que possible. Les items custom **doivent** rester identifiables même si le modèle 3D Bedrock est dégradé (nom, lore, matériau de base).
- Le règlement, la FAQ et le site indiquent : Bedrock supporté, minimap officielle Java uniquement.

Le dépôt actuel n’a **aucun** fichier Geyser / Floodgate. La FAQ dit encore « Bedrock non supporté ». Le CDC du mod client exclut Bedrock. Ces textes **doivent** être mis à jour.

### 3.4 Resource pack

Le resource pack Cantale est **fortement encouragé**, pas bloquant.

| Règle | Détail |
|---|---|
| Envoi à la connexion | Oui (`resource-pack.send-on-join: true` en S1, URL + SHA1 renseignés) |
| Refus du pack | Le joueur **reste** connecté. Items custom en fallback vanilla (matériau + nom + lore). |
| Obligation | Non. Un pack obligatoire casserait Bedrock, les clients Via, et le « jouable sans mod ». |
| Contenu | Items custom, GUI, sons, identité visuelle **sans** cœurs de vie ni branding hardcore |
| Unicité | Un seul pack versionné. Les zip dupliqués du dépôt restent sur disque (interdiction de supprimer) mais ne sont plus distribués. |

### 3.5 Mod client Fabric (optionnel)

Le jeu **doit** être entièrement jouable sans mod.

Le mod officiel Cantale fournit :

- minimap (touche N) et carte plein écran (touche M) ;
- claims colorés par relation (OWN / ALLY / WAR / OTHER / claim renforcé / patrimoine) ;
- warps, homes, homes de royaume, `/rw` ;
- HUD adapté à la nouvelle identité : **aucun HUD de vies**.

Les minimaps tierces restent **interdites** : JourneyMap, Xaero’s Minimap, VoxelMap. Le plugin continue d’envoyer les plugin messages de désactivation déjà déclarés dans `plugin.yml`.

Le CDC actuel du mod (1.21.11, Bedrock hors scope, PASDIC, `/f spawn`) **doit** être révisé après le portage 26.3 : claims renforcés, homes de royaume, plus de PASDIC, Bedrock hors produit mod mais plus hors produit serveur.

### 3.6 Portage 1.21.11 → 26.3

Le saut 1.21.11 → 26.3 est un **portage majeur** : API Paper, mappings, items, GUI, Grim, Fabric, resource pack. Il fait partie du socle S1, avant l’ouverture publique.

### 3.7 Données

- MySQL unique pour plugin, site, Discord.
- Redis pour cache, chat inter-serveurs, actions admin.
- Secrets uniquement en variables d’environnement (`CANTALE_DB_*`, `CANTALE_REDIS_*`, `CANTALE_DISCORD_TOKEN`, etc.).
- Nouvelle saison = nouveaux mondes + reset économie / prestige / claims. Les tables vies, pouvoir, PASDIC, secret, serial killer restent en base, inutilisées, documentées dépréciées.

---

## 4. Mondes et voyages

### 4.1 Quatre mondes persistants

Le code actuel connaît déjà `world_hub`, `world_factions`, `world_resources`, `world_warzone`, plus le legacy `world`. La Saison 1 **conserve les quatre mondes gérés** et **retire le legacy du gameplay**.

| Monde Bukkit | Nom joueur | Rôle | PvP | Claims | Faim | Reset |
|---|---|---|---|---|---|---|
| `world_hub` | Hub | Sanctuaire, spawn, shops, PNJ, tutoriel, warps publics, caisses | Interdit | Aucun | Désactivée | Non |
| `world_factions` | Monde Build | Bases, fermes, villages, commerces de royaume | Interdit hors guerre / event PvP global | Oui, royaumes uniquement | Activée | Non (soft reset saisonnier : archive) |
| `world_resources` | Monde Ressources | Mine, récolte, exploration | **Interdit** | Aucun | Activée | Périodique (minerais / structures farm) |
| `world_warzone` | Warzone | PvP forcé, minerais rares, casus belli | **Forcé** | Aucun | Activée | Gisements rares périodiques |

Nether et End : accessibles depuis le monde Build et le monde Ressources selon les règles vanilla, **sans claims**. Le hub n’ouvre pas de portail.

Les instances de mini-jeux / tournois (arènes, parkour, droppers, manhunt, LG UHC) sont des **mondes temporaires ou copiés**, pas un cinquième monde persistant de claims.

### 4.2 Règles par monde

**Hub**

- Pas de PvP, pas de dégâts de chute volontaires punitifs, pas de faim.
- Spawn principal, `/spawn` ramène ici.
- PNJ : shop, quêtes, collections, guide, HDV, events, primes, caisses.
- Construction joueur interdite hors zones staff.

**Monde Build**

- Claims par chunk.
- Protection par défaut : un étranger ne pose pas, ne casse pas, n’ouvre pas les conteneurs.
- PvP désactivé, sauf guerre active **pendant une fenêtre de siège**, ou event PvP global annoncé.
- `/rtp` autorisé hors claims.

**Monde Ressources**

- Pas de claims, pas de homes personnels.
- Farm et mine. Reset périodique annoncé (timer dans `/mondes`).
- Pas de Cœur, pas de siège.

**Warzone**

- PvP forcé dès l’entrée.
- Pas de claims.
- Minerais plus rares / plus denses que le monde Ressources.
- Un kill peut ouvrir un casus belli (§10).
- KOTH **uniquement** pendant un event annoncé (§12), plus en farm permanente.

### 4.3 Monde legacy

Le monde `world` actuel (claims historiques) est **retiré du gameplay S1**. Il n’est plus listé dans `/mondes`, plus claimable, plus une destination `/rtp`. Le dossier peut rester sur le disque serveur ; il n’est pas un monde joueur.

### 4.4 Voyage `/mondes`

`/mondes` (alias `/worlds`) ouvre un GUI 27 slots :

- Hub
- Monde Build
- Monde Ressources
- Warzone
- Retour spawn

Chaque icône affiche le nombre de joueurs et les règles PvP. Un argument (`/mondes build`) téléporte directement. Délai, warmup, combat-tag : §14.

`/rtp` : monde Build ou monde Ressources, jamais hub, jamais warzone (la warzone a un warp dédié).

---

## 5. Onboarding, kit, tutoriel, guide

### 5.1 Première connexion

À la première connexion S1, le joueur :

1. Arrive au spawn du hub.
2. Reçoit le **kit de départ**.
3. Voit proposer le resource pack.
4. Est invité à lancer le tutoriel (`/guide`).
5. Peut choisir la langue `/lang fr|en`.

Solde de départ : **10 000 Cantox** (valeur actuelle `economy.start-balance`, à recalibrer en bêta si besoin, §19).

### 5.2 Kit de départ

Contenu minimal, identique Java / Bedrock, sans item custom haut tier :

- outils pierre (pioche, hache, pelle, épée) ;
- 16 pains ;
- 1 lit ;
- 16 torches ;
- 1 bateau ;
- livre guide (ouvre `/guide`).

Pas de Pickantaxe, pas de spawner, pas de Cantalame dans le kit.

### 5.3 Tutoriel

`TutorialManager` existe dans le dépôt mais n’est **pas branché** et décrit encore l’ancien gameplay. Il **doit** être réécrit et activé.

Parcours obligatoire proposé (skippable après le premier écran, relançable) :

1. Hub, PNJ, `/cantale`.
2. `/mondes` et les quatre mondes.
3. Créer ou rejoindre un royaume (`/r create`, 2 joueurs).
4. Claim, claim renforcé, `/r sethome`.
5. Shop, `/sell`, HDV, trade.
6. Warzone : PvP, loot, casus belli (explication, pas un kill forcé).
7. Prestige joueur / prestige royaume.
8. Events du soir, `/vote`, caisses.

Récompense de fin de tutoriel : petite somme Cantox + clé Vote. Une seule fois par UUID.

### 5.4 Guide et FAQ

- `/guide` (alias `/tuto`, `/aide`) : livre ou GUI, relance le tutoriel.
- `/faq` : joueur, lecture. Staff : `/faq reload|add|remove`.
- Le bot FAQ chat / Discord est mis à jour : royaume, plus de vies, Bedrock supporté, plus de PASDIC.

### 5.5 Parrainage

`/parrain <joueur>` reste, **sans +1 vie**. Récompense : Cantox + progression prestige pour les deux, une seule fois par filleul.

---

## 6. Royaumes, grades, permissions, claims

### 6.1 Création

- Minimum **2 joueurs** sans royaume dans un rayon de 32 blocs (`factions.min-members-create: 2`).
- Nom : 3–16 caractères, lettres, chiffres, `_`, `-`.
- Coût : 0 Cantox à la création (accessible). Le premier claim du chunk courant est posé si le chunk est libre, dans le monde Build uniquement.
- Commande : `/r create <nom>`.
- Plus de « 3 jours de secret gratuit » : le mode secret payant est retiré du gameplay.

### 6.2 Grades internes

| Grade | Niveau | Rôle |
|---|---|---|
| Recrue | 1 | Nouveau membre |
| Membre | 2 | Membre confirmé |
| Vétéran | 3 | Membre de confiance |
| Officier | 4 | Gestion quotidienne |
| Chef | 5 | Propriétaire, toutes permissions |

**Trou actuel à corriger :** `FactionRank` contient `VETERAN`, mais `FactionPermissions.BY_RANK` n’a **aucune entrée** pour Vétéran. Un vétéran n’a donc aujourd’hui **aucune** permission de grade. En S1, Vétéran **doit** avoir une ligne dans la matrice, configurable comme les autres.

### 6.3 Permissions configurables (`/r perms`)

Aujourd’hui les permissions sont **fixes** (`FactionPermissions` : « non configurables »). `/r perms` affiche seulement la matrice. En S1, `/r perms` **doit** ouvrir un GUI d’interrupteurs par grade.

Permissions S1 :

| Clé | Effet | Défaut Recrue | Membre | Vétéran | Officier | Chef |
|---|---|---|---|---|---|---|
| `BUILD` | Poser / casser dans les claims | non | oui | oui | oui | oui |
| `CONTAINERS` | Ouvrir coffres / fours du royaume | non | oui | oui | oui | oui |
| `SPAWNERS` | Poser / casser spawners | non | non | oui | oui | oui |
| `CLAIM` | Claim / unclaim | non | oui | oui | oui | oui |
| `INVITE` | Inviter | non | non | non | oui | oui |
| `KICK` | Expulser un grade inférieur | non | non | non | oui | oui |
| `BANK_ADD` | Déposer en banque | oui | oui | oui | oui | oui |
| `BANK_TAKE` | Retirer de la banque | non | non | non | oui | oui |
| `BANK_INFO` | Voir le solde | non | oui | oui | oui | oui |
| `HOME_TP` | Utiliser les homes de royaume | oui | oui | oui | oui | oui |
| `HOME_SET` | Poser / supprimer un home de royaume | non | non | non | oui | oui |
| `WARP` | Créer / supprimer un `/rw` | non | non | non | oui | oui |
| `SHOP` | Créer / prix / item d’un `/rshop` | non | non | non | oui | oui |
| `REINFORCE` | Convertir un claim en claim renforcé | non | non | non | oui | oui |
| `WAR` | Déclarer guerre, paix, capitulation, diplomatie | non | non | non | oui | oui |
| `PERMS` | Modifier la matrice | non | non | non | non | oui |
| `CULTURES` | Étrangers autorisés à récolter | politique publique, défaut non | — | — | — | oui (toggle) |

Règles :

- Le Chef a toujours toutes les permissions, non retirables.
- Un grade ne peut pas s’accorder une permission que le Chef lui a retirée, sauf le Chef.
- `RAID`, `PASDIC`, `SECRET` disparaissent de la matrice.
- Alliés : permissions séparées, défaut = entrer, pas ouvrir les coffres, pas casser.

### 6.4 Membres

Commandes : invite, join/accept, leave, kick, promote, demote, leader (double confirmation), members, info, list, desc, rename (coût Cantox), disband (confirmation).

Chat : `/rc` (alias `/fc`).

### 6.5 Claims

- Uniquement dans le monde Build.
- Protection par défaut : pas de vol, pas de grief, pas d’ouverture de conteneurs par un étranger.
- PvP dans un claim : interdit hors fenêtre de siège en guerre, ou event PvP global.
- Nombre max de claims = f(**prestige royaume**). Le pouvoir n’intervient plus.
- `/r claim`, `/r unclaim`, `/r autoclaim`, `/r map`.
- Taxe de territoire : sink économique prélevé sur la banque, réduit par les Négociants (§13.3). Plus de taxe liée au pouvoir.

Hors claim, dans le monde Build, le PvP reste désactivé. Un joueur n’est pas une cible libre dans le monde Build.

### 6.6 Claims renforcés

Remplacent le PASDIC. Nom joueur : **claim renforcé**. Les commandes `/f pasdic`, `/pasdic`, le lore PASDIC et la couleur carte « PASDIC » sont retirés du gameplay. Le code `PasdicManager` peut rester, déprécié, derrière le nouveau nom.

Règles :

- Conversion : `/r reinforce` (alias `/r renforcer`) dans un claim du royaume, confirmation, paiement **banque de royaume**. Coût de départ : **50 000 Cantox** (ancien coût PASDIC), recalibrable.
- Seuls les membres avec `BUILD` posent / cassent.
- Conteneurs de stockage interdits à la pose (coffres, trapped chest, barrels, ender chest, shulkers). Fours, fumoirs, hauts fourneaux, hoppers, droppers, dispensers autorisés.
- Spawners Cantale autorisés.
- En guerre, un claim renforcé **reste protégé** contre la casse à la main. Il ne cède qu’au **kit de siège** (§10.6), et seulement pendant une fenêtre.
- Un claim renforcé n’est pas un Patrimoine : le staff ne le rend pas indestructible.

### 6.7 Patrimoine (builds exceptionnels)

- Staff uniquement : `/chunkprotect add|remove|list`.
- Chunk de claim, build jugé exceptionnel.
- **Aucun** bloc de stockage dans le chunk (coffres, tonneaux, shulkers, hoppers). Le système refuse la protection si un stockage est présent.
- Indestructible **même en guerre**, y compris kit de siège.
- Pas un coffre-fort : le stockage est interdit précisément pour empêcher d’y cacher le butin.

### 6.8 Homes de royaume

Aujourd’hui `/f home` répond que les homes de faction n’existent plus. La table `faction_homes` existe encore. En S1 :

- `/r sethome <nom>`, `/r delhome <nom>`, `/r home [nom]` (alias `/fhome`, `/rhome`).
- **Tous les membres** avec `HOME_TP` (défaut : tout le monde) peuvent se téléporter.
- Pose uniquement dans un claim du royaume, monde Build.
- Nombre max = f(prestige royaume).
- `/r spawn` / `/r setspawn` restent un home spécial « spawn de royaume », distinct des homes nommés.

### 6.9 Warps publics de royaume

- `/rw` (alias `/fw`) : GUI ou TP.
- Création dans un claim, permission `WARP`.
- Tout le serveur peut s’y téléporter si le warp est public.
- Quota = f(prestige royaume).

### 6.10 Banque

- `/r bank` : dépôt, retrait selon permission, historique.
- Sert aux claims renforcés, taxes, réparations de capitulation, `/rshop` (stock), prestige.

### 6.11 Diplomatie

Aujourd’hui `/f ally` crée une alliance **unilatérale** (`proposeAlliance` diffuse déjà « s’allie ») et il n’existe **pas** de commande pour rompre. En S1 :

- `/r ally <royaume>` : proposition. L’alliance n’existe que si l’autre accepte (`/r ally <royaume>` en retour, ou bouton GUI). Expiration 15 min.
- `/r unally <royaume>` (alias `/r neutral`) : rupture unilatérale, annonce aux deux royaumes.
- `/r enemy` n’est plus un alias de guerre. La guerre a son propre flux (§10).
- Une guerre rompt l’alliance.
- Alliés : claims bleus, pas de tir allié dans les claims alliés hors event.

### 6.12 Ce qui disparaît côté royaume

- Pouvoir, `/r power`, achat de pouvoir, perte de pouvoir à la mort.
- Raids `/r raid` sans guerre.
- Mode secret payant.
- Nom PASDIC.
- Homes de faction « n’existent plus ».

---

## 7. Prestige joueur et prestige royaume

Deux pistes **séparées**. Aucune n’est le pouvoir.

### 7.1 Prestige joueur

**Sources :** temps de jeu, quêtes solo, collections, votes (faible), events, succès.

**Ne donne jamais :** dégâts, armure, reach, vitesse de minage PvP, bonus d’event.

**Déblocages QoL (échelle S1, recalibrable en bêta) :**

| Palier | Prestige joueur (indicatif) | Déblocage |
|---|---|---|
| P0 | 0 | PC 27 slots, `/ec` 27 slots, 3 annonces HDV, homes perso 3, quota shop de base |
| P1 | 500 | Quota shop +25 %, 5 annonces HDV, homes 5 |
| P2 | 1 500 | PC 36 slots, 8 annonces HDV |
| P3 | 3 500 | EC 54 slots, `/feed` (cooldown 10 min, hors combat) |
| P4 | 7 000 | PC 54 slots, 2e PC 27 slots, homes 8 |
| P5 | 12 000 | 2e PC 54, 12 annonces HDV, homes 10 |
| P6 | 20 000 | **Vol dans les claims de son propre royaume**, 3e PC, 22 types HDV, mêmes QoL que l’abonnement haut de gamme |

Le palier P6 est volontairement **long et cher en temps**. Un joueur F2P tryhard peut atteindre le même confort que l’abonnement payant. Un joueur payant n’obtient **aucun** avantage PvP.

Les quotas de **vente quotidienne au shop** scalent avec le prestige joueur (§8.3).

### 7.2 Prestige royaume

**Sources :** quêtes de royaume, paliers de banque (plafonnés, anti-injection), events de royaume, contribution des membres (plafonnée par membre pour éviter le compte mule).

**Déblocages :**

| Palier | Effet |
|---|---|
| R0 | 40 claims, 1 home de royaume, 1 `/rw`, 1 `/rshop`, 0 claim renforcé, coffre de royaume 27 (toujours protégé) |
| R1 | 60 claims, 2 homes, 2 `/rw`, 2 `/rshop`, 1 claim renforcé, coffre 27 |
| R2 | 80 claims, 3 homes, 3 `/rw`, 3 `/rshop`, 2 claims renforcés, coffre 36 |
| R3 | 100 claims, 4 homes, 4 `/rw`, 4 `/rshop`, 3 claims renforcés, coffre 45 |
| R4 | 130 claims, 5 homes, 5 `/rw`, 6 `/rshop`, 4 claims renforcés, coffre 54 |
| R5 | 160 claims, 6 homes, 6 `/rw`, 8 `/rshop`, 6 claims renforcés, coffre 54 |

Le **coffre de royaume** est un inventaire virtuel, distinct des coffres posés. Il ne drop jamais, n’est jamais lootable en guerre. Taille = prestige royaume.

Les claims de départ actuels (`start-chunks: 60`) sont recalés sur R0 = 40 pour que le prestige ait un sens. Recalibrage bêta autorisé.

### 7.3 Commandes

- `/prestige` : GUI joueur.
- `/r prestige` : GUI royaume.
- `/top` : classements, pas le prestige brut comme unique score.

---

## 8. Économie, shop, HDV, trade, rshop, boutique

### 8.1 Double monnaie

| Monnaie | Obtention | Usage | Argent réel |
|---|---|---|---|
| **Cantox** | Jeu uniquement | Shop, HDV, trade, pay, spawners, siège, banque, taxes | **Jamais** |
| **Couronnes** | Achat boutique web, votes, caisses, events (faible) | Cosmétiques, pass piste premium, abonnements QoL | Oui, pour les Couronnes seulement |

Vendre des Cantox contre de l’argent réel est **interdit** (EULA Minecraft). Vendre des vies ou des clés dont le contenu donne un avantage PvP est interdit.

Les Couronnes **ne sont jamais** converties en Cantox, ni vendues comme Cantox. Un achat en argent réel crédite des Couronnes, pas des Cantox. Les montants en euros des packs de Couronnes restent un point ouvert (§21).

### 8.2 Cible 100 millions

En milieu / fin de saison, un **gros royaume** (banque + soldes des membres, hors doubles comptes) tourne autour de **100 000 000 Cantox cumulés**.

Conséquences :

- prix d’**achat** shop élevés ;
- spawners chers ;
- kit de siège cher ;
- claims renforcés chers ;
- HDV = vrai marché entre joueurs ;
- shop admin = plancher de vente + sink, pas un marché équitable.

### 8.3 Shop admin `/shop` et `/sell`

Conserver `/shop` (alias actuels `adminshop` ; l’alias `boutique` **doit** être retiré de `/shop` pour ne plus confondre avec les Couronnes).

- Achat : le joueur paie le prix `buy`, toujours ≫ `sell`.
- Vente : plafonds **quotidiens par matériau**, déjà présents (`daily-sell-cap`). En S1 le plafond de base est multiplié par le prestige joueur :

| Prestige | Multiplicateur de plafond |
|---|---|
| P0 | ×1,0 |
| P1 | ×1,25 |
| P2 | ×1,5 |
| P3 | ×1,75 |
| P4 | ×2,0 |
| P5 | ×2,5 |
| P6 | ×3,0 |

`/sell hand` et `/sell all` vendent au shop dans la limite du plafond restant. C’est un confort, pas un meilleur prix que `/shop`.

Reset des plafonds : 00h00 Europe/Paris.

### 8.4 HDV `/ah` `/hdv`

- Conservé.
- Taxe de vente : **5 %** (sink).
- Plafond HDV = **types d’items distincts** en vente, pas le nombre d’annonces. Prestige P0 3 → P5 12 → P6 22. Abonnements : +2 / +5 / +10 types.
- Items custom et spawners vendables.
- Anti-arnaque : confirmation, pas d’achat de sa propre annonce.

### 8.5 Trade et pay

- `/trade <joueur>` : flux actuel (demande 60 s, GUI, Cantox, double confirmation, compte à rebours, restitution hors ligne).
- `/pay`, `/balance` (`/bal`, `/money`).

### 8.6 `/rshop`

À construire (absent du gameplay actuel).

- `/rshop create` en regardant un coffre dans un claim du royaume.
- **Un seul type d’item** par coffre-shop.
- Clic : GUI d’achat (x1, x16, x64), pas l’inventaire vanilla du coffre.
- Permission `SHOP` pour créer, changer l’item, changer le prix, retirer.
- Quota = prestige royaume.
- Mode vente (le client achète au royaume). Le mode rachat (le royaume achète aux joueurs) est S1.1, hors ouverture si le temps manque.
- Le stock est le contenu du coffre. Retirer le shop ne détruit pas le contenu.
- `/fshop` = alias.

### 8.7 Coffre privé et enderchest

- `/pc` : coffre privé virtuel, ne drop jamais.
- `/ec` : enderchest à distance, 27 slots dès P0, 54 slots dès P3 ou abonnement Couronnes.
- Tailles : prestige joueur **ou** abonnement Couronnes, le plus élevé des deux.
- `/pc2`, `/pc3` selon paliers.
- Staff : `/adminpc`, `/adminec`.

### 8.8 Sources (faucets) et puits (sinks)

**Sources principales :** shop sell (plafonné), HDV, votes, quêtes, events, daily, KOTH d’event, primes, collections.

**Puits principaux :** shop buy, spawners, items custom, kit de siège, claims renforcés, taxes de territoire, taxe HDV, rename royaume, changement de métier, réparations de capitulation, rerolls de quêtes.

`/daily` : base 1 000 Cantox. Les bonus de grades payants actuels (Aventurier / VIP / Chèvre) **ne doivent plus** augmenter le daily. Le confort payant passe par les Couronnes / prestige, pas par un robinet Cantox plus gros.

### 8.9 Boutique Couronnes

Commande `/boutique` (alias `/store`). Distincte de `/shop`.

Vendable :

- cosmétiques (titres, auras, capes, tags) ;
- piste premium du pass de saison (cosmétique uniquement) ;
- abonnement QoL Couronnes (250 / 30 j) : stockage Aventurier (EC/PC 45) et vol dans **ses** claims, sans grade chat ni Couronnes hebdo ;
- abonnements euros Aventurier 2,99 €, VIP 5,99 €, GOAT 13,99 € / mois : confort, roulette, priorité file. Paiement **bientôt** ;
- roulette hebdomadaire : 1 lancer gratuit si compte site lié, chances identiques, lots Couronnes / cosmétiques / Cadeau du Roi / grades temporaires.

Jamais vendable :

- Cantox, spawners, Cantalame, kit de siège, clés dont le loot est un avantage PvP, vies, claims, prestige.

L’abonnement QoL est **résiliable**. À l’expiration, le joueur retombe sur ses paliers de prestige. Le contenu des PC au-delà de la taille F2P est inaccessible mais **non détruit** pendant 14 jours, puis déplacé vers le PC restant / mail interne.

#### 8.9.1 Interprétation S1 des raretés

Deux lectures du message utilisateur étaient possibles :

- **(A) Paliers boutique / récompense**, valorisés en Couronnes. « Un commun = 10 Couronnes » se lit comme un **prix / une valeur**.
- **(B) Jetons Couronne physiques** de raretés différentes (un jeton Commun, un jeton Rare, etc.).

**Règle S1 retenue : (A).** Les raretés sont des **paliers d’articles et de récompenses boutique**, pas des monnaies séparées. Le solde joueur reste **un seul montant de Couronnes** (`/balance`, GUI boutique, site). L’utilisateur peut corriger cette lecture ; tant qu’il ne le fait pas, l’implémentation suit (A).

#### 8.9.2 Grille de raretés (décidée)

| Rareté boutique | Valeur / prix S1 | Achat direct en Couronnes |
|---|---|---|
| **Commun** | **10 Couronnes** | Oui |
| **Rare** | **45 Couronnes** | Oui |
| **Épique** | **250 Couronnes** | Oui |
| **Mythique** | **1 000 Couronnes** | Oui |
| **Légendaire** | Hors grille d’achat normal | **Non**. Demande de **ticket d’or** (staff / Discord) |

Ces montants sont les **valeurs de référence** des paliers. Un article Commun de la boutique coûte 10 Couronnes, un Rare 45, un Épique 250, un Mythique 1 000, sauf recalibrage ultérieur documenté ici. Aucun de ces paliers ne donne d’avantage PvP ou d’event.

Le rattachement de l’**abonnement QoL** et de la **piste premium du pass** à un palier de rareté n’est pas décidé. Leurs prix en Couronnes restent à caler.

Les **prix en euros** des packs de Couronnes restent ouverts (§21). Les trois abonnements affichent 2,99 / 5,99 / 13,99 € par mois ; le checkout reste fermé. Aucune conversion euro ↔ Couronne n’est inventée.

#### 8.9.3 Légendaire et ticket d’or

- Un article Légendaire **ne s’achète pas** dans `/boutique` contre un solde de Couronnes.
- Le joueur ouvre une **demande de ticket d’or** (staff / Discord), même esprit que le ticket Discord actuel des caisses Légendaire.
- Le staff n’accorde, via ce ticket, qu’un cosmétique ou un QoL déjà autorisé par la boutique. **Aucun** avantage PvP, event, Cantox, clé P2W, vie, claim ou prestige.
- Le ticket d’or boutique et le ticket Légendaire des **caisses** (§9.4) partagent le même principe (staff, Discord, rareté extrême). Ils restent deux flux distincts tant qu’une fusion n’est pas décidée.

#### 8.9.4 Affichage et paiement

- `/balance` et la boutique affichent **un** solde de Couronnes.
- La rareté apparaît sur la fiche de l’article (Commun / Rare / Épique / Mythique / Légendaire), pas comme cinq soldes.
- Un achat Commun / Rare / Épique / Mythique débite le solde unique du montant du palier.
- Un article Légendaire affiche « ticket d’or », sans bouton d’achat en Couronnes.

### 8.10 Grades payants historiques

`AVENTURIER`, `VIP`, `CHEVRE` accordent encore PC, homes, HDV, `/feed`, Statio-Lytras mensuel, vies mensuelles. En S1 :

- plus de vies, plus de Statio-Lytras ;
- les avantages QoL restants sont ceux de l’abonnement Couronnes, aussi atteignables en prestige P6 ;
- les modos n’ont **aucun** avantage QoL de grade payant (règle déjà vraie pour PC/homes).

---

## 9. Items custom, spawners, caisses, votes

### 9.1 Items conservés

| Item | Règle S1 |
|---|---|
| **Cantaxe** Fer / Diamant / Netherite | Coupe un arbre entier, bois, melons, pastèques |
| **Pickantaxe** 1x1 / 3x3 / 5x5 / 7x7, trois matériaux | `Shift + clic droit` change le mode. One-shot pierre et blocs de pioche **hors minerais** |
| **Multi-Cantool** | Outil polyvalent, bascule visuelle |
| **Armure du Garde** | Set 4 pièces, effets de **confort / lisibilité**. Bonus de combat éventuels **désactivés en warzone, guerre et events** s’ils donnent un avantage PvP. À auditer à l’implémentation : si le set actuel augmente les dégâts, le bonus PvP est retiré. |
| **Cantalame** | Voir §9.2 |

Items retirés du gameplay : **Vie**, **Rune de Fortification**, **Statio-Lytras**.

Les items custom restent non désenchantables et non modifiables à l’enclume.

### 9.2 Cantalame

- Kills de **joueurs uniques** : chaque UUID victime compte **une seule fois** sur toute la durée de vie de la lame. Récidive sur la même victime : aucun incrément.
- Monte jusqu’à 100 kills uniques, paliers d’enchants.
- Si le porteur meurt avec la Cantalame dans l’inventaire : **−1 kill**.
- **Interdite dans tous les events** (mini-jeux, tournois, events PvP, KOTH d’event). Confiscation temporaire à l’entrée, rendue à la sortie.
- Autorisée en warzone et en guerre, hors events.

### 9.3 Spawners

Spawners Cantale, chers, mobs custom listés, stack jusqu’au palier 8.

**État actuel (code / config) :** `base-interval-seconds: 12`. Palier N spawn N mobs toutes les `12/N` secondes. T1 = 1 mob / 12 s. T8 = 8 mobs / 1,5 s (320/min). Silk Touch récupère le spawner **au palier actuel**. Sans Silk Touch : rien. Explosion : destruction sans drop.

**Cible S1 (demande design + anti-inflation 100 M) :**

Formule : palier N spawn **N mobs** toutes les **8 secondes**.

| Palier | Mobs / cycle | Intervalle | Débit |
|---|---|---|---|
| T1 | 1 | 8 s | 7,5 / min |
| T2 | 2 | 8 s | 15 / min |
| T3 | 3 | 8 s | 22,5 / min |
| T4 | 4 | 8 s | 30 / min |
| T5 | 5 | 8 s | 37,5 / min |
| T6 | 6 | 8 s | 45 / min |
| T7 | 7 | 8 s | 52,5 / min |
| T8 | 8 | 8 s | 60 / min = **1 mob / s** |

T8 atteint **1 mob par seconde**. Chaque palier ajoute l’équivalent de +1 mob par cycle de 8 s. Le T8 actuel (5,3 mobs/s) est trop fort pour la cible 100 M et n’est pas reconduit.

Autres règles :

- Prix shop / HDV élevés, sink majeur.
- Silk Touch : récupère le stack au palier actuel.
- `Shift + casser` avec Silk Touch : même récupération (confort).
- Sans Silk Touch : aucun drop.
- Explosion (y compris TNT de siège) : destruction sans drop.
- Golem de fer : intervalle ×2.
- Gouverneur de perf : ralentissement déjà présent, conservé.
- Pose dans claims du royaume, y compris claims renforcés.

### 9.4 Caisses et clés

Cinq raretés actuelles : Vote, Rare, Épique, Mythique, Légendaire. Conservées.

Ces raretés de **caisses / clés** sont distinctes des raretés **boutique Couronnes** (§8.9). La caisse Vote n’est pas un palier Commun. Les noms Rare / Épique / Mythique / Légendaire peuvent coexister, sans fusionner les deux échelles.

**Clés obtenues par :** votes, quêtes, classement PvP (récompense de saison / paliers), events, collections.

**Jamais** : achat de clé contre argent réel si le contenu peut donner un avantage de jeu. Les Couronnes n’achètent pas de clés S1.

Tables : Cantox, items vanilla, spawners (faibles chances actuelles conservées comme base), cosmétiques. **Plus de runes, plus de vies, plus de Statio-Lytras.**

**Couronnes dans les caisses :** une caisse peut créditer des Couronnes (source déjà listée en §8.1, faible quantité). Le crédit va sur le **solde unique** de Couronnes. La caisse ne donne **pas** de jetons de rareté Couronne. Les quantités exactes par type de caisse restent à calibrer ; elles ne se déduisent pas automatiquement de la grille 10 / 45 / 250 / 1 000.

**Caisse Légendaire :** conserve le **ticket Discord** actuel (item ticket, salon staff). Ce ticket n’est pas un achat boutique. S’il aboutit à une récompense, celle-ci suit les tables de caisses S1 déjà autorisées (Cantox, vanilla, spawners, cosmétiques), **jamais** un avantage PvP ou d’event. Un article boutique Légendaire passe par le **ticket d’or** (§8.9.3), pas par un débit de Couronnes.

Stations physiques au hub, `/crate preview`.

### 9.5 Votes

- `/vote` : sites, VoteParty, paliers.
- Sites actuels : Top-Serveurs (NuVotifier), Serveur-Prive et ServeurListe (polling API). Conservés.
- Récompense : Cantox modéré + clé Vote + éventuellement Couronnes en très faible quantité.
- Les votes **ne** déterminent **pas** les classements PvP / Économie / Events. Pour le Build, les votes sont un bonus d’ambiance seulement (§11).

---

## 10. PvP, guerre, siège, loot, wanted

### 10.1 Combat tag

Conservé : **20 s**. Pendant le tag : pas de TP commande, pas de fuite hub, déconnexion = mort (le loot suit les règles du lieu). Plus de perte de vie à la déco.

### 10.2 Règles de loot à la mort

PC et EC ne droppent **jamais**.

| Lieu / contexte | Inventaire + armure + offhand |
|---|---|
| Event PvP (mini-jeu, tournoi, event global annoncé) | **Keep inventory** |
| Hub | Keep inventory |
| Warzone, **kill PvP** | Transfert au tueur |
| Guerre, kill PvP dans un claim d’un belligérant, pendant une fenêtre de siège | Transfert au tueur |
| Monde Build hors guerre | Drop au sol. Propriétaire ramasse tout de suite ; les autres après **5 min** (`DeathLootProtection`) |
| Monde Ressources | Drop au sol, même protection 5 min |
| Mort PvE (mob, chute, lave), y compris en warzone, hors events | Drop au sol, protection 5 min |

**Transfert au tueur :** le stuff de la victime va dans l’inventaire du tueur → PC du tueur → EC du tueur → surplus au sol. Si le tueur est un mob / l’environnement, drop au sol.

Le keep inventory des events s’applique même si l’event a lieu en warzone.

### 10.3 Respawn

Respawn **infini**. Plus de deathban, plus d’item Vie, plus de `/listemorts`. Saturation courte au respawn conservée comme confort (valeur actuelle 150 s), sans lien avec les vies.

### 10.4 Déclaration de guerre

Les joueurs déclarent. Le staff **ne valide pas** chaque guerre. Le staff **arbitre les litiges** (`/waradmin`).

Flux standard (hors casus belli) :

1. Officier+ de A : `/r war <B>`.
2. La déclaration est **en attente** 15 min.
3. Officier+ de B : `/r war <A>` pour accepter.
4. Sans acceptation : expiration, pas de guerre.
5. Annonce serveur + Discord.

Une guerre **mutuelle** est requise, comme aujourd’hui. Un royaume ne peut pas forcer une guerre sans casus belli.

Coût de déclaration : **25 000 Cantox** banque, sink, prélevé à l’acceptation des deux côtés. Recalibrable.

### 10.5 Casus belli (kill warzone)

Règle S1, pour trancher novice / grade :

**Définitions**

- **Nouveau :** moins de **7 jours** depuis la première connexion S1, **ou** prestige joueur P0.
- **Établi :** ni l’un ni l’autre.
- Les grades internes de royaume (recrue, officier…) **ne comptent pas**.
- Les grades payants / Couronnes **ne comptent pas**.

**Ouverture**

Un casus belli s’ouvre pour le royaume de la victime si, en warzone, hors event :

1. un joueur Établi tue un joueur Nouveau d’un autre royaume ; **ou**
2. le même royaume tueur totalise **5 kills** sur le même royaume victime en **24 h**, victimes Établies comprises.

Un kill Nouveau contre Nouveau, ou Établi contre Établi isolé, n’ouvre **pas** de casus belli.

**Réponse, 24 h**

Le royaume victime peut :

- `/r war restitute` : le tueur / son royaume rend le stuff looté (ou équivalent validé staff si le stuff a été vendu). Casus belli annulé.
- `/r war accept-casus` : la guerre démarre **sans** acceptation de l’agresseur.
- Ne rien faire : le casus expire.

L’agresseur peut aussi proposer la restitution de lui-même.

Le staff peut annuler un casus belli abusif (kill concerté d’un alt Nouveau, etc.).

### 10.6 Pendant la guerre

- Les claims des deux belligérants deviennent vulnérables **uniquement pendant la fenêtre 18h00–22h00 Europe/Paris**.
- Hors fenêtre : claims de nouveau protégés, PvP de claim coupé. Justification : protéger les joueurs casual et le jeu hors ligne. La warzone reste PvP 24h/24.
- **Casse à la main interdite** sur les blocs de claim ennemi. Pose de TNT vanilla, cristaux, wither, seaux pour grief : **interdite**.
- Destruction uniquement par le **kit de siège**.
- Claims renforcés : même règle, plus résistants.
- Patrimoine : indestructible.
- Coffre de royaume virtuel : intouchable.
- Les coffres **posés** deviennent lootables seulement quand la défense du claim est **percée** (voir Cœur).

### 10.7 Kit de siège

Repris du document V2, adapté aux claims renforcés et à l’interdiction de casse à la main.

| Item | Coût indicatif | Effet | Contre |
|---|---|---|---|
| **TNT sismique** | 15 000 Cantox | Explosion efficace contre pierre, obsidienne, eau. N’ouvre pas les coffres. | Claim renforcé : 2 TNT sismiques pour le même volume qu’1 TNT sur claim normal |
| **TNT thermique** | 25 000 Cantox | Affaiblit armures / résistance dans la zone 8 s. Pas un one-shot. | S’éloigner, claim renforcé réduit la durée à 4 s |
| **Bélier de siège** | 80 000 Cantox, réutilisable, 3 charges | Canalisation 30 s sur un mur. Crée une brèche 3×3. Destructible par les défenseurs pendant la canalisation. | Tuer le porteur, claim renforcé : 45 s |
| **Cœur de royaume** | 100 000 Cantox à poser | Bloc unique dans un claim du défenseur. 200 PV. Visible. | Le défendre. Un seul Cœur actif par royaume. |

Achat : `/shop` catégorie Siège, ou craft staff-defined. Pas en boutique Couronnes.

**Architectes** : chaque Architecte (max 5) ajoute des PV au Cœur et des points de structure aux blocs de claim (+1, max +3), formules §13.3.

### 10.8 Déroulement d’un siège

1. Guerre active + fenêtre ouverte.
2. L’attaquant entre dans un claim ennemi.
3. Il endommage le Cœur avec le kit (le Cœur n’est pas cassable à la main).
4. Cœur à 0 : **brèche**. Pendant **15 min**, les coffres posés de **ce claim et des claims adjacents du même royaume** deviennent lootables par les attaquants. Les blocs restent soumis au kit (pas de casse à la main généralisée).
5. Un Cœur détruit se **repose** après 30 min, hors fenêtre ou après, pour 50 000 Cantox banque.
6. Un siège actif par couple attaquant / défenseur (règle `SiegeRules` actuelle).

Victoire de guerre (classement PvP) : Cœurs détruits, capitulation adverse, ou paix. Le staff peut forcer la fin.

### 10.9 Fin de guerre

- `/r peace <royaume>` : mutuelle, 15 min.
- `/r surrender <royaume>` : unilatérale, réparations banque → banque, **50 000 Cantox** par défaut (l’ancien 10 000 est trop bas pour la cible 100 M).
- `/r warend <A> <B>` : staff, log d’audit.

**Après la guerre :** les builds non protégés restent détruits. Le défenseur reconstruit. Les chunks Patrimoine ne sont pas détruits. Pas de rollback automatique des claims ordinaires. L’ancien regen de siège à 30 min (`SiegeRules`) est **abandonné** pour les blocs joueurs : il contredisait « les builds non protégés doivent être reconstruits ».

### 10.10 Mécaniques de bataille (S1)

- HUD / bossbar : guerre, fenêtre, PV du Cœur, brèche.
- Pas de friendly fire dans son claim.
- Perles, chorus, elytra : autorisés en warzone ; en siège, elytra autorisée, pas de fly QoL.
- Le fly QoL se **coupe** dès l’entrée en combat ou dès qu’une guerre est active dans le claim.
- Mode combattant staff : §15.

### 10.11 Wanted / primes

Système actuel (`/wanted add|list`) trop mince. S1 le complète.

- Un joueur ou un officier pose une prime en Cantox (séquestre).
- Staff peut poser une prime système.
- Rôle **Chasseur de primes** : `/wanted join|leave`, rôle Discord optionnel.
- Alertes connexion / déconnexion de la cible aux chasseurs inscrits.
- Si la cible n’est **pas** dans un claim de son royaume : ping de position périodique aux chasseurs.
- Intervalle du ping selon le montant :

| Prime | Intervalle |
|---|---|
| < 10 000 | 10 min |
| 10 000 – 49 999 | 5 min |
| 50 000 – 199 999 | 2 min |
| ≥ 200 000 | 1 min |

- Pas de ping dans le hub ni dans un claim du royaume de la cible.
- Tuer la cible hors event verse la prime. En event keep-inventory, pas de prime.
- Serial Killer automatique : **retiré**. Une série de kills peut toujours motiver une prime manuelle.

---

## 11. Classements et saisons

### 11.1 Quatre classements de royaume

| Classement | Score | Votes |
|---|---|---|
| **PvP** | Kills warzone, victoires de siège, primes, victoires tournois PvP | Bonus d’ambiance seulement, plafonné à 5 % du score |
| **Build** | Grille staff : originalité, technique, taille, finition (chacun /25, total /100) | Bonus d’ambiance, plafonné à 5 % |
| **Économie** | Cantox cumulés banque + membres, anti-transferts fictifs (logs, seuils, staff) | Bonus d’ambiance, plafonné à 5 % |
| **Events** | Mini-jeux du soir, events aléatoires, tournois week-end | Bonus d’ambiance, plafonné à 5 % |

Le document V2 interdisait tout vote externe sur le Build. **Décision figée :** grille staff + votes d’ambiance.

`/top` et le site affichent ces quatre tableaux de **royaumes**, plus un profil joueur secondaire. Les classements actuels kills / morts / argent joueur ne sont plus la vitrine.

### 11.2 Saison

- Durée : **3 mois**.
- `/day` en S1 affiche le jour de saison **et** peut garder l’heure Minecraft en lore.
- `/saison` : infos. Staff : `status|snapshot|close|reset`.

### 11.3 Soft reset

À la clôture :

- claims et builds du monde Build **archivés** (copie monde + base) ;
- économie Cantox **reset** (soldes, banques, HDV) ;
- prestiges joueur et royaume **reset** ;
- **cosmétiques conservés** (pass, titres, capes) ;
- Couronnes **conservées** ;
- nouveaux mondes pour la saison suivante ;
- quêtes / collections de saison reset ; collections permanentes éventuelles : hors S1, tout reset sauf cosmétiques.

### 11.4 Récompenses de fin de saison

- En jeu : Cantox de départ saison suivante (léger), cosmétiques exclusifs, titres.
- Lots IRL (cartes cadeaux) : **optionnels**, **non promis** au lancement. S’ils arrivent plus tard : concours d’adresse, conditions d’âge, anti-fraude, règlement dédié.

---

## 12. Events, mini-jeux, tournois, KOTH

### 12.1 État actuel

Il existe des events faction (récolte, etc.), des réactions chat (`events.yml`), un KOTH permanent en warzone, Cantalame. Il n’existe **pas** de moteur de mini-jeux.

### 12.2 Moteur de mini-jeux (à construire)

Le système doit fournir :

- planning, join, spectate, leave ;
- instances / arènes ;
- keep inventory ;
- interdiction Cantalame ;
- récompenses Cantox + points Events + clés ;
- anti-AFK.

### 12.3 Mini-jeux du soir

Créneau cible : 20h30–22h30 Europe/Paris, 3 soirs par semaine minimum en S1, tous les soirs si le staff suit.

Types : arène PvP, parkour, dropper, et KOTH d’event.

### 12.4 Tournois du week-end

Inscription `/events`. Types : PvP, parkour, manhunt, LG UHC. Bracket ou points. Récompense classement Events.

### 12.5 Events aléatoires

Adapter l’existant :

- récolte (`/recolte`) ;
- minage ;
- PvP global (keep inventory, Cantalame interdite) — la Cantalame actuelle n’est pas un event, c’est une arme ;
- réactions chat (scramble, premier à casser). Vocabulaire mis à jour : plus de « pouvoir », « empire », « faction » en texte joueur.

Fenêtre actuelle 10h–22h, max 9/jour : conservée comme base.

### 12.6 KOTH

Le KOTH actuel tourne en permanence au spawn warzone : rayon 12, 180 s, 400 Cantox banque, 4 prises / jour, 45 min de cooldown, **sans HUD**.

S1 :

- KOTH = **event / mini-jeu du soir**, pas une farm permanente.
- Annonce, `/events join`, bossbar de progression, majorité stricte (égalité = contesté, règle actuelle `KothRules.leading`).
- Durée d’event : 15–20 min, plusieurs captures possibles.
- Récompense : Cantox banque + points Events. Plus de 400 Cantox en farm libre.
- Cantalame interdite.

### 12.7 Cantalame en events

Toujours interdite. Le moteur retire l’item à l’entrée.

---

## 13. Quêtes, collections, métiers, villageois

### 13.1 Quêtes

Aujourd’hui : journalières, hebdomadaires, **saisonnières**. S1 :

- journalières, hebdomadaires, **mensuelles** ;
- saisonnières conservées en plus, optionnelles ;
- solo et royaume ;
- `/quetes`, `/quetes fac` ;
- récompenses : Cantox, clés, prestige. Pas d’item PvP exclusif.

### 13.2 Collections

Conservées. Catégories : agriculture, minage, mobs, distance, temps de jeu, commerce. Paliers réclamables. Prestige joueur + clés.

### 13.3 Métiers

Exactement **trois**. L’Artisan est retiré du gameplay.

Premier choix gratuit. Changement : **2 500 Cantox** + **6 h**, interdit en combat (valeurs actuelles). Plafond : **5 membres** comptent pour le bonus de royaume. Un 6e Architecte n’ajoute rien.

| Métier | Effet S1 |
|---|---|
| **Architecte** | Siège : le Cœur gagne +20 PV par Architecte (max +100). Blocs de claim : +1 coup de kit requis par Architecte, max +3. Hors siège : aucun bonus. |
| **Négociant** | Plus de réduction d’achat de pouvoir. −4 % par Négociant, max −20 %, sur : taxe de territoire, coût de claim renforcé, taxe HDV des membres. Aucune création de monnaie. |
| **Chevalier** | Uniquement **warzone** et **events PvP** : +3 % dégâts / −2 % dégâts reçus par Chevalier, max +15 % / −10 %. **Jamais** en monde Build, jamais vendu, jamais lié aux Couronnes. |

Commande : `/r metier` (alias `/f metier`).

### 13.4 Villageois custom

`NPCManager` actuel est un stub (achat d’un NPC à 2 000 000). S1 construit de vrais PNJ de hub :

- Marchand (`/shop`)
- Maître des quêtes
- Archiviste (collections)
- Guide
- Commissaire HDV
- Maître des events
- Chasseur de primes
- Changeur / info Couronnes (pas d’achat Cantox)

`/npc create|remove|move|action` staff.

### 13.5 Pass cosmétique

`/pass` conservé. Piste gratuite + piste Couronnes. **Aucun** avantage de jeu. Cosmétiques conservés au soft reset.

---

## 14. Téléportation

Règles actuelles conservées sauf mention :

- Warmup **3 s** immobile, annulé si mouvement ou dégâts.
- Cooldown global **30 s**.
- `/rtp` : 5 min + cooldown global.
- Combat-tag bloque.
- Exemptés : `cantale.admin` et mode trace modération. Pas les abonnements QoL.

Commandes : `/spawn`, `/warp`, `/home`, `/sethome`, `/delhome`, `/rtp`, `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny`, `/r home`, `/rw`, `/mondes`, `/events`.

Homes perso : 3 de base, plus selon prestige (§7.1).

`/tpa` : interdit vers un joueur en warzone si le demandeur n’y est pas déjà (anti-extraction). Interdit pendant un siège si l’un des deux est dans un claim belligérant.

---

## 15. Anti-triche, modération, outils staff

### 15.1 Anti-triche

- GrimAC principal + module natif (FastBreak avec exemption outils custom, AutoClicker, etc.).
- Fallback natif si Grim absent.
- Trust, sanctions progressives, **jamais de ban auto** sauf option récidive déjà présente.
- `/ac` : alerts, info, logs, reload.
- Le fly QoL en claim est une exemption **déclarée** : Grim ne doit pas kick un joueur autorisé à voler dans son claim. Hors claim, le fly est un cheat.

### 15.2 Modération

Conserver : kick, mute, warn, ban, tempban, banip, unban, vanish, lock/freeze, `/moderation`, `/admininv`, `/adminec`, `/adminpc`, `/adminhome`, `/lastdeath`.

`/lastdeath` : inventaire de la dernière mort, restitution staff.

### 15.3 Mode combattant

**Conservé** pour staff et events : `/combattant <joueur>`. Sert à tester le PvP / animer un event. Pas un grade joueur.

### 15.4 Staff guerre et patrimoine

- `/waradmin approve|deny|start|stop|window` : arbitrage, pas validation systématique. `approve` sert aux litiges et casus belli contestés.
- `/chunkprotect`
- `/jury build <royaume>`
- `/saison`
- `/customitem`, `/spawner give`
- `/r bypass` : session, claims, déjà existant
- `/optimize`, `/db` (MySQL, plus de mention Supabase)

### 15.5 Serial Killer

Retiré du gameplay. Le manager peut rester déprécié.

---

## 16. Discord, site, mod client

### 16.1 Discord

Bot embarqué conservé en S1.

Doit relayer : chat, guerres, casus belli, wanted, events, sanctions, VoteParty.

Vocabulaire Royaume. Plus de La Liste, plus de morts définitives.

Liaison `/link` `/unlink`.

### 16.2 Site `cantale.world`

À refondre côté identité et classements :

- plus de « Trois vies », « La Liste », hardcore, boutique de vies ;
- classements des 4 tableaux de royaumes ;
- fiches royaume : prestige, claims, diplomatie ;
- boutique Couronnes (cosmétiques / QoL, raretés Commun à Mythique, Légendaire via ticket d’or) ;
- votes, wiki, règlement.

MySQL partagée, pas Supabase.

Les HTML legacy (`boutique.html`, `MàJ/`) restent sur disque, hors ligne, non liés.

### 16.3 Mod client

Voir §3.5. Portage 26.3. HUD sans vies. Marqueurs homes de royaume. Claims renforcés en violet à la place de PASDIC. Confirmation TP encore à finir si non livrée. Bedrock : pas de mod, serveur quand même jouable.

---

## 17. Existant, à adapter, à retirer

Légende : **Garder** = gameplay S1 proche de l’actuel. **Adapter** = existe, règles à changer. **Construire** = absent ou stub. **Retirer** = hors gameplay, code déprécié, fichiers conservés.

| Système | État dépôt | S1 |
|---|---|---|
| Plugin Paper 1.21.11 | Actuel | **Adapter** → Paper 26.3 |
| Mondes hub / factions / resources / warzone | `WorldTopology` | **Adapter** (règles, plus de legacy) |
| Monde `world` claims | Legacy encore claimable | **Retirer** du gameplay |
| Vies, deathban, `/dropvie`, `/givevie`, `/addlife`, `/removelife`, `/listemorts`, `LifeUI` | Actifs | **Retirer** |
| Respawn | Lié aux vies | **Adapter** : infini |
| Combat tag | 20 s, déco = −1 vie | **Adapter** : déco = mort, plus de vie |
| Factions `/f` | Complet | **Adapter** → Royaume `/r`, `/f` alias |
| Permissions fixes, Vétéran sans droits | Bug / limite | **Adapter** : matrice configurable + Vétéran |
| PASDIC | Actif | **Adapter** → claim renforcé, plus de nom PASDIC |
| Pouvoir, `/f power`, perte à la mort | Actif | **Retirer** → prestige |
| Raids sans guerre | Actif | **Retirer** |
| Guerre mutuelle, paix, surrender, warend | Actif | **Adapter** : plus de pouvoir, kit de siège, fenêtres, plus de casse à la main |
| Siège + fenêtres 18–22h | `SiegeRules`, `ClaimPvpRules` | **Adapter** : kit V2, Cœur, plus de regen auto des builds |
| Mode secret payant | Actif | **Retirer** |
| Homes de faction | Désactivés, table restante | **Adapter** : restaurer en homes de royaume |
| `/f spawn` | Actif | **Garder** comme spawn de royaume |
| `/fw` | Actif | **Garder**, alias `/rw` |
| Alliance unilatérale, pas de rupture | Actif | **Adapter** : mutuelle + unally |
| `/r perms` lecture seule | Actif | **Adapter** |
| Shop, plafonds journaliers | Actif | **Adapter** : prestige, `/sell` |
| HDV, trade, pay, banque | Actifs | **Garder** / taxe HDV |
| `/rshop` | Absent | **Construire** |
| PC / EC | Actifs, liés aux grades | **Adapter** : prestige + Couronnes |
| Daily, parrain +1 vie | Actifs | **Adapter** : plus de vies, plus de bonus Cantox payant |
| Items Cantaxe, Pickantaxe, Multi-Cantool, Garde, Cantalame | Actifs | **Garder** / auditer Garde PvP |
| Item Vie, Rune, Statio-Lytras | Actifs | **Retirer** |
| Spawners T1–T8, silk, explosions | Actifs, base 12 s | **Adapter** : formule 8 s, T8 = 1/s |
| Caisses, votes | Actifs | **Adapter** : plus de runes / vies |
| Quêtes daily/weekly/seasonal | Actifs | **Adapter** : + mensuelles |
| Collections | Actives | **Garder** |
| Métiers 4 dont Artisan | Actifs | **Adapter** : 3 métiers, Négociant hors pouvoir |
| KOTH permanent | Actif, sans HUD | **Adapter** : event seulement + bossbar |
| Events faction + chat | Actifs | **Adapter** |
| Moteur mini-jeux / tournois | Absent | **Construire** |
| Wanted add/list | Minimal | **Adapter** : chasseurs, pings |
| Serial Killer | Présent | **Retirer** |
| Combattant | Présent | **Garder** staff/events |
| TutorialManager | Non branché, obsolète | **Construire** (réécriture) |
| NPCManager | Stub | **Construire** |
| Pass cosmétique | Actif | **Garder** |
| Prestige double | Absent | **Construire** |
| Couronnes | Absent (boutique site fermée / vies) | **Construire** |
| Classements joueur kills/argent | Actifs | **Adapter** : 4 boards royaume |
| Saisons | `/saison` basique | **Adapter** : 3 mois, soft reset |
| Grim + natif | Actif | **Garder** / exemption fly claim |
| Discord JDA | Embarqué | **Garder** |
| Site Next.js | Identité hardcore | **Adapter** |
| Mod Fabric 1.21.11 | Carte / minimap | **Adapter** 26.3, HUD sans vies |
| Geyser / Floodgate | Absents | **Construire** |
| ViaVersion / ViaBackwards | Absents du dépôt plugin | **Construire** (jars serveur) |
| Resource pack | `send-on-join: false` | **Adapter** : envoi, non obligatoire |
| Country / Empire | Code restant | **Retirer** |
| Runes listener | Présent | **Retirer** |
| MySQL + Redis | Actifs | **Garder** |
| Velocity forwarding | Présent | **Garder** |
| Carte plugin `/carte` | Dormante | **Retirer** du gameplay (mod ou GUI) |
| Minimap tierce | Déjà bloquée | **Garder** l’interdiction |
| FAQ Bedrock non supporté | Texte actuel | **Adapter** |
| `docs/Installation.md` Java 17 / Paper 1.20 | Obsolète | **Adapter** docs après portage |

---

## 18. Écarts oubliés dans la discussion

Points trouvés dans le dépôt, non tranchés explicitement en conversation, **tranchés ici** pour que le CDC soit implémentable :

1. **Vétéran sans permissions** — corrigé §6.2–6.3.
2. **Alliance unilatérale sans rupture** — corrigé §6.11.
3. **Homes de faction désactivés alors que la table existe** — restaurés §6.8.
4. **`/shop` alias `boutique`** — alias retiré pour séparer Cantox et Couronnes.
5. **Bonus daily des grades payants** — retirés §8.8.
6. **Statio-Lytras mensuel des grades** — retiré.
7. **KOTH farm permanente** — devient event.
8. **Regen automatique des blocs de siège** — abandonné après guerre.
9. **Casse à la main encore possible en guerre dans le code actuel** — interdite.
10. **`ClaimPvpRules` : une guerre seule ne suffit pas, il faut raid ou siège** — aligné sur fenêtres + siège, raids supprimés.
11. **Taxe de territoire / hoppers liés au pouvoir** — recaler sur prestige royaume.
12. **Limite de hoppers** — conserver comme anti-lag, plafond selon prestige royaume.
13. **Nether / End** — précisés §4.1.
14. **Mode secret** — retiré (vestige payant / confort de masquage).
15. **Artisan** — retiré, 3 métiers seulement.
16. **`/r enemy` alias de guerre** — guerre a son flux ; enemy n’est plus un raccourci.
17. **Protection loot 5 min** — conservée hors warzone / guerre.
18. **AFK kick selon grade** — conserver les timeouts, sans lier au hardcore.
19. **Clear-lag 180 s** — conserver, items de mort protégés 5 min.
20. **Gouverneur TPS** — conserver.
21. **Langues FR/EN** — conserver `/lang`.
22. **Giveaway Discord** — hors classement, cosmétique / Cantox faible seulement.
23. **Carte plugin dormante** — ne pas réactiver en S1.
24. **SQLite fallback** — dev seulement, prod MySQL.
25. **Identité site / règlement / FAQ / pom.xml « Hardcore Faction »** — à réécrire, fichiers non supprimés.

---

## 19. Notes d’équilibrage

Valeurs de départ, à mesurer en bêta fermée. Ne pas ouvrir la S1 sans une passe d’éco.

| Levier | Départ S1 | Intention |
|---|---|---|
| Solde départ | 10 000 | Onboarding |
| Daily | 1 000, sans bonus payant | Faible faucet |
| Cible gros royaume | ~100 M cumulés mi/fin de saison | Plafond psychologique |
| Achat shop | Cher, déjà ×2 historique hors minerais | Sink |
| Vente shop | Basse + plafond × prestige | Empêche le farm infini Pickantaxe |
| Spawner T1 | Prix élevé (ordre 250 000+) | Sink |
| Spawner T8 | 1 mob/s, pas 5,3/s | Lisibilité + éco |
| TNT sismique | 15 000 | Guerre coûteuse |
| Claim renforcé | 50 000 | Sink royaume |
| Déclaration de guerre | 25 000 × 2 | Évite le spam |
| Surrender | 50 000 | Sanction réelle |
| HDV | 5 % | Sink + anti-wash |
| Couronnes | Paliers boutique 10 / 45 / 250 / 1 000 ; Légendaire hors achat | F2P prestige reste viable ; prix euros encore ouverts |
| Prestige P6 | ~20 000 points | Tryhard long |
| KOTH | Event, plus 400 × 4 / jour | Plus de farm passive |
| Chevalier | Warzone / events seulement | Pas de P2W, pas de bonus claim |

Anti-triche éco : logs `/pay`, trade, HDV, banque. Un même couple qui se transfère en boucle ne gonfle pas le classement Économie (score = richesse, mais staff peut geler un royaume du board).

Pickantaxe 7x7 : le shop ne doit pas permettre de convertir tout le monde Ressources en 100 M en une semaine. Les plafonds journaliers sont le garde-fou principal.

---

## 20. Critères d’acceptation

La Saison 1 est **terminée** lorsque tous les points suivants sont vrais en recette.

### 20.1 Identité et accès

- [ ] Aucun texte joueur / site / Discord / pack ne parle de trois vies, La Liste, deathban, hardcore, PASDIC, faction comme nom principal.
- [ ] `/r` et `/f` sont équivalents.
- [ ] Un client Java 26.3 vanilla sans mod joue tout le parcours tutoriel → royaume → shop.
- [ ] Un client Java 26.4.1 rejoint via ViaVersion.
- [ ] Un client Java 1.21.11 rejoint via ViaBackwards.
- [ ] Un client Bedrock de la plage Geyser rejoint, ouvre `/shop`, claim, trade, sans minimap.
- [ ] Refuser le resource pack ne kick pas.
- [ ] JourneyMap / Xaero / VoxelMap restent inopérants.

### 20.2 Mondes et mort

- [ ] Quatre mondes, legacy inaccessible.
- [ ] Hub sans PvP ni faim.
- [ ] Respawn infini, commandes de vies inactives.
- [ ] Loot tueur uniquement sur kill PvP en warzone et en guerre ; PvE drop au sol ; events keep inventory ; PC/EC jamais droppés ; overflow inv → PC → EC → sol.

### 20.3 Royaumes

- [ ] Création à 2 joueurs.
- [ ] `/r perms` modifie réellement la matrice ; un Vétéran a des droits.
- [ ] Claims protégés hors guerre.
- [ ] Claim renforcé sans le nom PASDIC.
- [ ] Homes de royaume utilisables par tous les membres.
- [ ] Alliance mutuelle et `/r unally`.
- [ ] Aucun `/raid`. Aucun pouvoir.

### 20.4 Économie

- [ ] Impossible d’acheter des Cantox.
- [ ] Couronnes : cosmétiques + QoL seulement ; solde unique ; paliers Commun 10 / Rare 45 / Épique 250 / Mythique 1 000 ; Légendaire uniquement via ticket d’or.
- [ ] F2P P6 obtient fly claim + PC/EC 54.
- [ ] `/rshop` mono-item fonctionnel.
- [ ] `/sell` respecte les plafonds prestige.
- [ ] MySQL partagée site + plugin.

### 20.5 Guerre

- [ ] Guerre mutuelle sans staff.
- [ ] Casus belli Nouveau / 5 kills, restitution ou guerre.
- [ ] Fenêtre 18h–22h.
- [ ] Casse à la main impossible en claim ennemi.
- [ ] Kit de siège + Cœur + brèche 15 min.
- [ ] Patrimoine indestructible.
- [ ] Après guerre, builds non protégés non restaurés automatiquement.

### 20.6 Progression et events

- [ ] 4 classements royaume sur `/top` et le site.
- [ ] Build = grille staff + votes ≤ 5 %.
- [ ] Soft reset : cosmétiques et Couronnes restent.
- [ ] Mini-jeu du soir jouable de bout en bout.
- [ ] KOTH uniquement en event, avec bossbar.
- [ ] Cantalame refusée en event.
- [ ] 3 métiers, plus d’Artisan.
- [ ] Quêtes mensuelles.
- [ ] Wanted : ping hors claim, alertes co/deco.
- [ ] Serial Killer inactif.
- [ ] Combattant staff fonctionnel.

### 20.7 Staff et docs

- [ ] Grim + natif actifs sur Paper 26.3.
- [ ] Tutoriel branché.
- [ ] PNJ hub fonctionnels.
- [ ] FAQ Bedrock à jour.
- [ ] Aucun fichier du dépôt supprimé pour « faire le ménage ».

---

## 21. Points encore ouverts

Courts, non bloquants pour commencer le socle. À trancher avant l’ouverture publique, pas avant le développement.

1. **Prix en euros** des packs de Couronnes, et **durée d’abonnement QoL**. Les **valeurs de rareté en Couronnes** sont décidées (§8.9.2) : Commun 10, Rare 45, Épique 250, Mythique 1 000, Légendaire via ticket d’or. Aucun taux euro ↔ Couronne n’est fixé ici. Le palier de l’abonnement QoL et de la piste premium du pass n’est pas encore assigné.
2. **Quantités de Couronnes gagnées** (votes, caisses, events) par rapport aux Couronnes **achetées**. Les sources existent (§8.1, §9.4, §9.5) ; les montants de drop / vote restent à calibrer.
3. **Lecture des raretés** : S1 retient les paliers boutique (interprétation A, §8.9.1). Si l’utilisateur voulait des jetons Couronne physiques (interprétation B), corriger ce document avant le code.
4. **Ticket d’or boutique** et **ticket Légendaire des caisses** : même esprit staff / Discord ; fusion éventuelle des deux flux non décidée.
5. **Calendrier exact** des mini-jeux (jours de semaine) selon la disponibilité staff.
6. **Liste fermée des mobs de spawners** S1 (reprendre la liste actuelle, retirer ceux trop rentables après mesure).
7. **Montée Paper 26.4.1** : seulement quand Paper la marque stable.
8. **Lots IRL** : décision ultérieure, hors promesse S1.

---

## 22. Catalogue des commandes

Convention : toute commande `r` a le même effet en `f`. `/rw` = `/fw`, `/rshop` = `/fshop`, `/rc` = `/fc`.

### 22.1 Joueur — navigation

| Commande | Alias | Description |
|---|---|---|
| `/cantale` | `/menu` | Menu principal |
| `/mondes` | `/worlds` | GUI / TP mondes |
| `/spawn` | | Hub |
| `/warp` | `/warps` | Warps publics |
| `/rtp` | `/wild` | TP aléatoire Build ou Ressources |
| `/home` | `/homes` | Homes perso |
| `/sethome` | | Pose home perso |
| `/delhome` | | Supprime home perso |
| `/tpa` | | Demande TP |
| `/tpahere` | | Demande TP vers soi |
| `/tpaccept` | `/tpyes` | Accepte |
| `/tpdeny` | `/tpno` | Refuse |
| `/guide` | `/tuto`, `/aide` | Guide / tutoriel |
| `/faq` | | FAQ joueur |
| `/lang` | | fr / en |
| `/list` | | Joueurs en ligne |
| `/day` | | Jour de saison |
| `/bvn` | `/welcome` | Bienvenue |
| `/map` | | Lien carte site ; Java+mod : rappel touche M |

### 22.2 Royaume

| Commande | Description |
|---|---|
| `/r` | GUI royaume |
| `/r create <nom>` | Créer |
| `/r disband` | Dissoudre |
| `/r rename <nom>` | Renommer |
| `/r desc <texte>` | Description |
| `/r info [royaume]` | Fiche |
| `/r list` | Liste |
| `/r invite <joueur>` | Inviter |
| `/r join <royaume>` | Rejoindre |
| `/r leave` | Quitter |
| `/r kick <joueur>` | Expulser |
| `/r promote` / `/r demote` | Grades |
| `/r leader <joueur>` | Transfert |
| `/r perms` | Matrice GUI |
| `/r claim` / `unclaim` / `autoclaim` | Territoire |
| `/r map` | Carte claims |
| `/r reinforce` | Claim renforcé |
| `/r sethome` / `delhome` / `home` | Homes de royaume |
| `/r spawn` / `setspawn` | Spawn de royaume |
| `/r setwarp` / `delwarp` | `/rw` |
| `/rw` | Warps de royaume |
| `/r bank` | Banque |
| `/r prestige` | Prestige royaume |
| `/r metier` | Métier |
| `/rc` | Chat |
| `/r war <royaume>` | Déclarer / accepter |
| `/r war restitute` | Restituer (casus belli) |
| `/r war accept-casus` | Accepter la guerre de casus belli |
| `/r peace` / `/r surrender` | Fin de guerre |
| `/r ally` / `/r unally` | Diplomatie |
| `/rshop` | Coffres-shops |

### 22.3 Économie

| Commande | Alias | Description |
|---|---|---|
| `/balance` | `/bal`, `/money` | Soldes Cantox + Couronnes |
| `/pay` | | Payer |
| `/shop` | `/adminshop` | Shop Cantox |
| `/sell` | | `hand` / `all` |
| `/ah` | `/hdv`, `/auction` | HDV |
| `/trade` | | Échange |
| `/daily` | `/journalier` | Daily |
| `/parrain` | | Parrainage sans vie |
| `/boutique` | `/store` | Couronnes, raretés boutique, ticket d’or pour le Légendaire |
| `/ec` | | Enderchest |
| `/pc` `/pc2` `/pc3` | | Coffres privés |
| `/fly` | | Vol claims propres si débloqué |
| `/feed` | | Faim si débloqué |

### 22.4 Progression, PvP, events

| Commande | Description |
|---|---|
| `/prestige` | Prestige joueur |
| `/quetes` | Quêtes |
| `/collections` | Collections |
| `/top` | 4 classements |
| `/profile` | Profil |
| `/wanted` | Primes / chasseur |
| `/events` | Events |
| `/recolte` | Dépôt event récolte |
| `/vote` | Votes |
| `/crate` | Caisses (joueur : preview ; give = admin) |
| `/pass` | Pass cosmétique |
| `/tag` | Tag cosmétique |
| `/saison` | Infos saison |

### 22.5 Staff

| Commande | Description |
|---|---|
| `/admin` | Aide admin |
| `/moderation` `/vanish` `/lock` `/modhelp` | Modération |
| `/ban` `/tempban` `/mute` `/kick` `/warn` | Sanctions (si non déjà dans moderation) |
| `/admininv` `/adminec` `/adminpc` `/adminhome` | Inspection |
| `/lastdeath` | Dernière mort |
| `/ac` | Anti-triche |
| `/combattant` | Mode combattant |
| `/r bypass` | Bypass claims session |
| `/r warend` | Fin de guerre forcée |
| `/waradmin` | Arbitrage |
| `/chunkprotect` | Patrimoine |
| `/jury` | Notation build |
| `/customitem` `/spawner give` | Give |
| `/npc` | PNJ |
| `/warp set/delete` | Warps publics |
| `/saison snapshot/close/reset` | Saison |
| `/optimize` `/db` | Technique |
| `/rank` `/perm` | Grades staff / joueur |
| `/linkforce` `/forceunlink` | Liaisons |
| `/faq reload` | FAQ |
| `/crate give/reload` | Caisses |
| `/quete reroll/give` | Quêtes |

### 22.6 Commandes retirées du gameplay

`/dropvie`, `/givevie`, `/addlife`, `/removelife`, `/listemorts`, `/f revive`, `/f power`, `/f raid`, `/raid`, `/f pasdic`, `/pasdic`, `/f secret`. Elles répondent « commande retirée » ou ne sont plus enregistrées. Les classes restent dans le dépôt.

`/r home` et `/f home` **ne sont pas retirés** : ils redeviennent les homes de royaume (§6.8). Seul l’ancien message « les homes de faction n’existent plus » disparaît.

---

## 23. Interfaces GUI

Toutes les GUI coffres doivent être utilisables **sans mod** et **sur Bedrock** (clic simple ; le shift est un raccourci, jamais le seul moyen).

Boutons communs : Retour, Fermer.

| GUI | Commande | Contenu minimal |
|---|---|---|
| Menu principal | `/cantale` | Royaume, mondes, classements, quêtes, collections, prestige, shop, HDV, events, wanted, votes, boutique, profil, guide |
| Mondes | `/mondes` | Hub, Build, Ressources, Warzone |
| Royaume | `/r` | Membres, perms, claims, prestige, banque, homes, `/rw`, `/rshop`, quêtes, diplomatie |
| Permissions | `/r perms` | Interrupteurs par grade, y compris Vétéran |
| Claims | `/r map` | Grille, claim/unclaim, claims renforcés, patrimoine |
| Shop | `/shop` | Catégories, plafond quotidien, `/sell` |
| RShop | clic coffre | Achat x1/x16/x64 ; config officier |
| HDV | `/ah` | Pages, filtres, confirmation |
| Trade | `/trade` | Deux offres, Cantox, double validation |
| Prestige | `/prestige` | Paliers joueur / royaume |
| Classements | `/top` | 4 boards royaume |
| Events | `/events` | Aléatoire, soir, week-end, KOTH d’event |
| Wanted | `/wanted` | Cibles, rôle chasseur |
| Votes / caisses | `/vote` `/crate` | Liens, preview, raretés |
| Boutique | `/boutique` | Couronnes (solde unique), raretés Commun / Rare / Épique / Mythique, Légendaire = ticket d’or, jamais Cantox |
| Guerre | GUI diplomatie | Fenêtre, PV Cœur, restitution |

Scoreboard : Cantox, royaume, prestige, event actif. **Pas de vies.** Désactivable.

Bossbar : combat-tag, event, guerre, KOTH, VoteParty.

Actionbar : entrée / sortie de claim, claim renforcé, warzone.

---

## Annexe A — Écarts assumés vis-à-vis du document V2

| Sujet | V2 | Ce CDC |
|---|---|---|
| Runtime | Horizon / Rust | Paper 26.3 |
| Mondes | 3 (warzone dans ressources, monde events) | 4 + instances d’events |
| Guerres | Validation staff | Joueurs déclarent, staff arbitre |
| Build | Staff seul, aucun vote | Staff + votes ≤ 5 % |
| IRL | Présenté comme acquis | Optionnel, non promis |
| BDD | Supabase / PostgreSQL | MySQL |
| Ménage | « Supprimer » des fichiers | Retrait gameplay, fichiers conservés |
| Runes / Statio-Lytras | Présents | Retirés |
| Métiers | Non cadrés | 3 métiers |
| KOTH | Mini-jeu du soir | Event, plus farm permanente |
| Spawners | 1/8 s → 1/s | Même cible, remplace la base 12 s actuelle |
| Bedrock | Peu traité | Oui dès S1 via Geyser |

## Annexe B — Horizon

Horizon réécrit Minecraft Java en Rust. `horizon-server` n’exécute **ni** le plugin Paper Cantale, **ni** GrimAC Paper, **ni** le mod Fabric. Porter Cantale vers Horizon serait une réécriture. Ce n’est pas le travail de la Saison 1. Un client Horizon pourra être retesté plus tard comme client Java compatible, sans changer le runtime.

---

*Fin du cahier des charges Saison 1. Toute implémentation s’y conforme. En cas d’écart volontaire, mettre à jour ce document avant le code.*
