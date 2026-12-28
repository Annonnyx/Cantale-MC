# Cantale — Inventaire exhaustif des interfaces, GUI, HUD et assets

> Document maître. Inventaire du **code réel** (plugin Paper 26.3, pack S1, mod Fabric).  
> Vocabulaire joueur : **Royaume**, **claim renforcé**. Les clés techniques `faction.*` et les commandes `/f` restent inchangées.  
> Saison 1 : respawn libre. Les **vies**, l’item **Vie**, `LifeUI` et les **runes de fortification** ne sont plus des interfaces ni des items de gameplay. Reliquats code / pack : [§10](#10-reliquats-hors-s1--dépréciés).  
> Les guides historiques [`UI_GUIDE.md`](../UI_GUIDE.md), [`docs/UI_GUIDE.md`](UI_GUIDE.md), [`RESOURCE_PACK_GUIDE.md`](../RESOURCE_PACK_GUIDE.md) et [`docs/RESOURCE_PACK_GUIDE.md`](RESOURCE_PACK_GUIDE.md) décrivent d’anciennes spécifications : **ce fichier fait foi**.

Prévisualisation hors jeu : `docs/gui-preview/index.html` (aperçu HTML Minecraft, chantier parallèle).

---

## 1. Comment lire ce document

### 1.1 Chemins racine

| Rôle | Chemin |
|------|--------|
| Plugin Java | `src/main/java/fr/cantale/plugin/` |
| UIs inventaire | `src/main/java/fr/cantale/plugin/ui/inventory/` |
| Commandes | `src/main/java/fr/cantale/plugin/commands/` |
| Config plugin (lecture) | `src/main/resources/plugin.yml`, `config.yml`, `shop.yml`, `crate.yml`, `collections.yml`, `events.yml`, `quests.yml` |
| Pack sources | `Cantale-ResourcePack-full/` |
| Zip pack | `cantale-resourcepack.zip` et `resourcepack.zip` (même contenu fichier que les sources au moment de l’inventaire) |
| Mod client | `ClientMod/src/main/` |
| Site (skins joueurs, pas textures d’items Cantale) | `Site-Cantale/web/src/server/minecraft-textures.ts` |

### 1.2 Conventions GUI inventaire

Classe mère : `ui/inventory/BaseUI.java`.

- Taille = `rows * 9` (27 / 36 / 45 / 54).
- Navigation standard si `addNavigationBar` : slot `size-9` = Retour (`ARROW`), `size-5` = Fermer (`BARRIER`), `size-1` = Actualiser (`COMPASS`).
- Vitres vides : `BLACK_STAINED_GLASS_PANE` nommé `" "`.
- Clics et drag annulés sur le menu. Matching par identité d’inventaire, pas par titre.
- Navigation : `UIManager` + `NavigationManager`.

Grille 54 :

```
 0  1  2  3  4  5  6  7  8
 9 10 11 12 13 14 15 16 17
18 19 20 21 22 23 24 25 26
27 28 29 30 31 32 33 34 35
36 37 38 39 40 41 42 43 44
45 46 47 48 49 50 51 52 53
```

### 1.3 Conditions transverses

| Condition | Effet |
|-----------|--------|
| Joueur uniquement | Toutes les GUI refusent la console. |
| Mode combattant (`/combattant`) | `/pc`, `/pc2`, `/pc3`, `/ec` et TP bloqués (`CombattantManager.onCommand`). |
| Combat tag | TP commandes bloqués (`CombatTagListener`). Pas de blocage PC/EC dans ce listener. |
| Respawn S1 | Libre. Reliquat flag `lives.gameplay-enabled` : [§10](#10-reliquats-hors-s1--dépréciés). |
| `map.enabled` | Défaut `false`. `/carte` retiré de `plugin.yml`. Carte GUI serveur dormante. |
| Prestige joueur P / royaume R | Quotas PC, EC, claims, warps. |
| Abonnement Aventurier / VIP / GOAT (`CHEVRE`) | Max avec prestige pour coffres et QoL. |
| Staff | `cantale.admin` / `cantale.moderator` (`StaffAccess` pour certains outils). |

---

## 2. Index de toutes les interfaces

### 2.1 GUI inventaire actives (ouvertes en S1)

| # | Interface | Classe | Ouverture principale |
|---|-----------|--------|----------------------|
| 1 | Menu principal | `MainMenuUI` | `/cantale` |
| 2 | Royaume | `FactionMainUI` | `/r` `/f` sans args |
| 3 | Membres | `FactionMembersUI` | Menu royaume slot 11 / 21 |
| 4 | Actions membre | `MemberActionUI` | Clic membre |
| 5 | Claims | `FactionClaimsUI` | Menu royaume slot 12 |
| 6 | Actions claim | `ClaimActionUI` | Clic claim / carte |
| 7 | Banque | `FactionBankUI` | `/r bank` sans args, menu slot 13 |
| 8 | Historique banque | `FactionBankHistoryUI` | Banque slot 31 |
| 9 | Permissions royaume | `FactionPermsUI` | `/r perms` sans filtre, menu slot 15 |
| 10 | Carte claims | `FactionMapUI` | `/r map`, menu slot 17 |
| 11 | Warps publics | `FactionWarpsUI` | Menu slot 18 |
| 12 | Actions warp | `WarpActionUI` | Clic warp |
| 13 | Économie | `EconomyUI` | Menu slot 12, profil slot 15 |
| 14 | Hôtel des ventes | `AuctionUI` | `/ah` `/ah list` `/ah browse` |
| 15 | Mes ventes | `MyAuctionListingsUI` | `/ah my`, HDV slot 32 |
| 16 | Session d’échange | `TradeSessionUI` | `/trade` accepté |
| 17 | Sélecteur de joueur | `PlayerSelectorUI` | `/trade` sans args, invite, pay, trade menu |
| 18 | Confirmation | `ConfirmDialogUI` | Achats, leave, disband, claim renforcé, etc. |
| 19 | Profil | `ProfileUI` | `/profile [joueur]` |
| 20 | Statistiques | `StatisticsUI` | Profil slot 11 |
| 21 | Mondes | `MondesUI` | `/mondes` sans args, menu slot 16 |
| 22 | Tags | `TagCustomizationUI` | Profil slot 35 |
| 23 | Primes | `WantedUI` | `/wanted` `/wanted list` |
| 24 | Boutique admin | `ShopMainUI` | `/shop` sans args, PNJ shop |
| 25 | Catégorie shop | `ShopCategoryUI` | Clic catégorie |
| 26 | Ouverture Trésor Public | `CrateOpenUI` | Clef RARE + coffre |
| 27 | Dépôt récolte | `HarvestDepositUI` | `/recolte` pendant event HARVEST |
| 28 | Collections | `CollectionMainUI` | `/collections` |
| 29 | Catégorie collection | `CollectionCategoryUI` | Clic catégorie |
| 30 | Paliers collection | `CollectionTiersUI` | Clic clé |
| 31 | Quêtes | `QuestMainUI` | `/quetes` |
| 32 | Périodes de quêtes | `QuestCategorySelectUI` | Solo / Royaume |
| 33 | Quêtes solo | `QuestSoloUI` | Période solo |
| 34 | Quêtes de royaume | `QuestFactionUI` | `/quetes royaume`, menu slot 24 |
| 35 | Shop de royaume (achat) | `KingdomShopBuyUI` | Clic coffre `/rshop` |
| 36 | Shop de royaume (config) | `KingdomShopConfigUI` | `/rshop config`, bouton Configurer |
| 37 | Inventaire à la mort | `LastDeathInventoryUI` | `/lastdeath` staff |
| 38 | Coffre privé #1 | `PrivateChestService` | `/pc` |
| 39 | Coffre privé #2 | idem | `/pc2` |
| 40 | Coffre privé #3 | idem | `/pc3` ou `/pc2 3` |
| 41 | Ender chest 27 | vanilla | `/ec` si < 54 slots |
| 42 | Ender chest 54 virtuel | `PrivateChestHolder` EC | `/ec` dès P3 / QoL / staff |
| 43 | Coffre stock rshop | coffre vanilla | Shift + clic si `CONTAINERS` / manage |
| 44 | Établi portable | vanilla workbench | `/workbench` VIP/GOAT/admin |
| 45 | Inventaire staff live | `AdminInvCommand` | `/admininv` |
| 46 | PC staff | `PrivateChestService.openForeignChest` | `/adminpc` |
| 47 | EC staff | `openForeignEnderChest` | `/adminec` |

### 2.2 GUI présentes dans le code, non ouvertes en S1 par défaut

| # | Interface | Classe | Statut |
|---|-----------|--------|--------|
| 48 | Menu trade | `TradeUI` | `UIManager.openTradeMenu` jamais appelé ; `/trade` ouvre le sélecteur |
| 49 | Pouvoir | `FactionPowerShopUI` | `@Deprecated` ; `/r power` et `/r bank power` refusent |
| 50 | Homes de royaume (stub) | `FactionHomesUI` | Jamais instanciée ; `/r home` est du chat |
| 51 | Classements GUI | `LeaderboardUI` + `LeaderboardCategoryUI` | Jamais instanciées ; `/top` est du chat |
| 52 | Carte monde GUI | `WorldMapUI` + `WorldMapTileActionUI` | `map.enabled: false`, `/carte` absent de `plugin.yml` |
| 53 | Minimap item | `MapUI.giveMinimap` | Même garde `map.enabled` |

`LifeUI` : classe conservée hors index S1. Voir [§10](#10-reliquats-hors-s1--dépréciés).

### 2.3 Chat, livres, tutoriel, HUD serveur

| # | Interface | Classe / source |
|---|-----------|-----------------|
| 54 | Demande TPA (boutons chat) | `TpaManager` + `ChatMenu` |
| 55 | Menu chat royaume | `FactionChatUI` — **non appelé** |
| 56 | Menu chat profil | `ProfileChatUI` — **non appelé** |
| 57 | Livre guide kit | `StarterKit.guideBook` |
| 58 | Tutoriel `/guide` | `TutorialManager` (chat) |
| 59 | BossBar infos | `RotatingBossBarManager` |
| 60 | Sidebar event royaume | `FactionEventScoreboard` |
| 61 | ActionBar / titres caisses | `CrateManager`, `CrateOpenUI` |
| 62 | Listes chat | `/home`, `/warp`, `/vote`, `/pass`, `/prestige`, `/boutique`, `/top`, `/faq` |

### 2.4 HUD / écrans client Fabric

| # | Interface | Classe |
|---|-----------|--------|
| 63 | HUD combat + territoire | `StatusHud` |
| 64 | Minimap | `MinimapHud` (touche N) |
| 65 | Carte plein écran | `MapScreen` (touche M) |
| 66 | Waypoints in-world + HUD | `WaypointWorldRenderer` |
| 67 | Cosmétiques pass | `CosmeticRenderer` |

### 2.5 PNJ hub (ouvrent des interfaces ci-dessus)

`NPCManager.HUB_TYPES` : `shop`, `quetes`, `collections`, `guide`, `hdv`, `events`, `wanted`, `couronnes` → `performCommand` correspondant. Clic droit : `HubNpcListener`.

**Total inventorié S1 : 67 interfaces** (47 actives inventaire + 6 dormantes/orphelines + 9 chat/HUD serveur + 5 client). Reliquats vies / runes hors total : [§10](#10-reliquats-hors-s1--dépréciés).

---

## 3. Fiches par interface

Pour chaque GUI : nom affiché, commandes, classe, taille, conditions, slots.

### 3.1 Menu principal — `MainMenuUI`

- **Titre :** `§8[§6Cantale§8] §7Menu Principal`
- **Commande :** `/cantale` → `CantaleCommand` → `UIManager.openMainMenu`
- **Taille :** 54
- **Conditions :** joueur
- **Permission :** aucune pour ouvrir ; slots 30/31 vérifient le staff
- **Navigation :** `addNavigationBar(false, false)` — seul le slot 49 Fermer (pas de Retour ni Actualiser)

| Slot | Item | Nom | Action |
|------|------|-----|--------|
| 4 | NETHER_STAR | CANTALE / Saison 1 / Paper 26.3 | décoratif |
| 10 | EMERALD | Boutique Admin | `ShopMainUI` |
| 11 | SHIELD | Royaumes | `FactionMainUI` |
| 12 | GOLD_NUGGET | Économie + solde | `EconomyUI` |
| 13 | EMERALD | Auction House | `/ah` |
| 14 | RED_BED | Homes | `/home` (liste chat) |
| 15 | ENDER_PEARL | Warps | `/warp` (liste chat) |
| 16 | COMPASS | Mondes | `MondesUI` |
| 20 | PLAYER_HEAD | Profil | `ProfileUI` |
| 21 | BOOK | Leaderboards | `/leaderboard kills` (chat S1 `/top`) |
| 22 | PAPER | Vote | `/vote` |
| 23 | SKELETON_SKULL | Wanted | `/wanted list` → `WantedUI` |
| 24 | BOOK | Trade | `PlayerSelectorUI` puis `/trade <nom>` |
| 25 | DIAMOND_PICKAXE | Items Custom | `/customitem` (aide admin) |
| 29 | CHEST | Coffres Privés | `/pc` |
| 30 | DIAMOND_SWORD | Modération | `/moderation` si modo/admin |
| 31 | COMMAND_BLOCK | Admin | `/admin` si admin |
| 32 | NETHER_STAR | Ranks | message grade + boutique web |
| 33 | REPEATER | Permissions | `/perm list` |
| 34 | COMPASS | Web / Link | `/link` |
| 38 | WRITABLE_BOOK | Quêtes | `QuestMainUI` |
| 40 | ITEM_FRAME | Collections | sync puis `CollectionMainUI` |
| 49 | BARRIER | Fermer | ferme |

Vide : `/cantale` console → message joueur uniquement.

### 3.2 Royaume — `FactionMainUI`

- **Titre :** `§8[§6Cantale§8] §7Royaume`
- **Commandes :** `/r` `/f` `/faction` `/royaume` sans args
- **Taille :** 54
- **Sans royaume :** slot 4 bouclier « Pas de Royaume » ; 20 créer (message `/r create <nom>`) ; 24 rejoindre (message `/r accept`)
- **Navigation :** Retour 45, Fermer 49
- **Avec royaume :**

| Slot | Item | Nom | Action |
|------|------|-----|--------|
| 4 | SHIELD | nom + membres, claims, banque, prestige | info |
| 11 | PLAYER_HEAD | Membres | `FactionMembersUI` |
| 12 | GRASS_BLOCK | Claims | `FactionClaimsUI` |
| 13 | GOLD_INGOT | Banque | `FactionBankUI` |
| 14 | NETHER_STAR | Prestige | `/r prestige` |
| 15 | BOOK | Permissions | `/f perms` → GUI si pas de filtre |
| 16 | ENDER_PEARL | Spawn | `/f spawn` |
| 17 | MAP | Carte | `FactionMapUI` |
| 18 | COMPASS | Warps publics | `FactionWarpsUI` |
| 19 | CHEST | Shops de royaume | `/rshop list` |
| 20 | LIME_WOOL | Inviter | `PlayerSelectorUI` → `/f invite` |
| 21 | ANVIL | Promouvoir / Rétrograder | `FactionMembersUI` |
| 22 | RED_WOOL | Quitter | `ConfirmDialogUI` → `/f leave` |
| 23 | TNT | Supprimer | `ConfirmDialogUI` → `/f disband` (chef) |
| 24 | WRITABLE_BOOK | Quêtes de royaume | `QuestFactionUI` daily |
| 45 / 49 | Retour / Fermer | | |

### 3.3 Membres — `FactionMembersUI`

- **Titre :** `§8[§6Cantale§8] §7Membres — {nom}`
- **Ouverture :** menu uniquement (`/r members` = liste chat)
- **Taille :** 54
- Slot 4 : tête / prestige
- Slots 9–44 : têtes, max 36 membres (remplissage séquentiel, bords inclus)
- Clic : `MemberActionUI` (pas soi-même). Le lore affiche encore « clic gauche / droit / shift » ; le code ouvre le menu d’actions.
- Lore chef : promote / demote / kick ; officier : kick
- Navigation : 45 / 49 / 53

### 3.4 Actions membre — `MemberActionUI`

- **Titre :** `§8[§6Cantale§8] §7Actions — {pseudo}`
- **Taille :** 27
- Slot 4 tête
- Chef : 11 promouvoir (`/f promote`), 13 rétrograder (`/f demote`), 15 expulser (`/f kick`)
- Officier : 13 expulser
- Autre : 13 papier « Aucune action disponible »
- Permissions réelles revérifiées par `/f`

### 3.5 Claims — `FactionClaimsUI`

- **Titre :** `§8[§6Cantale§8] §7Claims — {nom}`
- **Taille :** 54
- Slot 4 : compteur claims / max + prestige
- Slots 9–44 : `GRASS_BLOCK` ou `OBSIDIAN` si claim renforcé
- Vide : slot 22 papier « Aucun claim »
- 48 : Claim ici → `/f claim`
- 50 : Voir la carte → `FactionMapUI`
- Clic claim → `ClaimActionUI`

### 3.6 Actions claim — `ClaimActionUI`

- **Titre :** `§8[§6Cantale§8] §7Claim §e(x, z)`
- **Taille :** 27
- 4 : herbe ou obsidienne
- 11 : Téléporter (centre chunk, warmup TP)
- 13 : Unclaim — permission `REMOVE_CLAIMS` ou chef
- 15 : Claim renforcé (activer ou retirer) — permission claim renforcé (clé technique `PASDIC`) ou chef ; confirmation ; coût banque à l’activation (`getPasdicCost`). Conversion S1 par banque de royaume.
- Claims S1 : monde Build `world_factions` (`WorldTopology.LEGACY` overworld historique hors gameplay)

### 3.7 Banque — `FactionBankUI`

- **Titre :** `§8[§6Cantale§8] §7Banque — {nom}`
- **Commande :** `/r bank` sans montant → `FactionBankCommand.openBankUI`
- **Conditions d’ouverture :** chef, `INFO_BANK` ou `BANK_ADD` ; sinon message refus
- **Taille :** 45
- Slot 4 : `GOLD_BLOCK` « Banque de Royaume » ; solde masqué `***` sans `INFO_BANK` / chef
- Dépôt si chef ou `BANK_ADD` : 10 vitre lime « DÉPOSER » ; 11 +100 ; 12 +1 000 ; 13 +10 000 ; 14 +100 000 ; 15 tout → `/f bank deposit`
- Retrait si chef ou `BANK_TAKE` : 19 vitre orange « RETIRER » ; 20 −100 ; 21 −1 000 ; 22 −10 000 ; 23 −100 000 ; 24 tout → `/f bank withdraw`
- Ni dépôt ni retrait : slot 22 barrière « Aucune action disponible »
- 29 : Prestige → `/r prestige`
- 31 : Historique → `FactionBankHistoryUI`
- Navigation : 36 Retour, 40 Fermer, 44 Actualiser

### 3.8 Historique banque — `FactionBankHistoryUI`

- **Titre :** `§8[§6Cantale§8] §7Historique — {nom}`
- **Taille :** 54, 28 entrées/page (slots 9–36, y compris les bords)
- Slot 4 : livre, solde, nombre d’entrées, page
- Vide : slot 22 barrière « Aucune transaction »
- Pagination : 48 page précédente, 50 page suivante ; 45 Retour banque ; 49 Fermer ; 53 Actualiser
- Types : `DEPOSIT`, `WITHDRAW`, `POWER_BUY` (historique), `ADMIN_ADD`, `ADMIN_REMOVE`

### 3.9 Permissions — `FactionPermsUI`

- **Titre :** `&8[&6Royaume&8] &7Permissions`
- **Commande :** `/r perms` sans argument de grade
- **Taille :** 54
- Slots 1–4 : grades Recrue / Membre / Vétéran / Officier (casques)
- Slot 5 : Chef, non modifiable
- Slots 9+ : teinture lime/gris par permission visible (`visibleInMatrix`)
- Toggle : chef ou `SET_PERMS` ; sinon « Seul le chef modifie la matrice »
- Labels : Claim, Unclaim, Modifier les permissions, Inviter, Expulser, Bannir, Débannir, Déposer/Retirer banque, Fermes publiques, Warps publics, Voir la banque, Secret, Raid, Claim renforcé, Guerre, Poser/casser, Coffres, Spawners, Homes TP/set, Rshop

### 3.10 Carte des claims — `FactionMapUI`

- **Titre :** `§8[§6Cantale§8] §7Carte des claims`
- **Commande :** `/r map` ( `/r map chat` = ASCII, pas GUI)
- **Taille :** 54, grille 9×5 chunks, nord en haut, centré joueur
- Vitres : lime = position ; vert = ton claim ; gris = claimable ; rouge = interdit/ennemi ; bleu clair = allié ; orange = autre ; violet = claim renforcé
- Clic gauche gris = claim (`ADD_CLAIMS`, quota prestige, adjacence, distance, zone spawn)
- Clic droit ton claim = unclaim ; Bedrock clic simple sur ton claim → `ClaimActionUI`
- Slot 46 légende, 47 infos, nav 45/49/53
- Sans royaume : lecture seule

### 3.11 Warps publics — `FactionWarpsUI` / `WarpActionUI`

- **Titre liste :** `§8[§6Cantale§8] §7Warps — {nom}` — 54 slots
- Quota : prestige (`getMaxWarps`), plus le pouvoir
- Slots 9–44 : `COMPASS` par warp → `WarpActionUI`
- Vide : slot 22
- 47 : `/rw` liste serveur
- 48 : créer si `FactionWarpManager.canManage` (officiers+)
- 50 : aide suppression
- **WarpActionUI** titre `§8[§6Cantale§8] §7Warp §e{nom}` — 27 : 4 boussole ; 11 TP `/rw <nom>` ; 15 `BARRIER` supprimer si manage → confirm, sinon papier « Officiers et chef uniquement »

### 3.12 Économie — `EconomyUI`

- **Titre :** `§8[§6Cantale§8] §7Économie` — 36 slots
- `/balance` n’ouvre **pas** cette GUI (message solde + Couronnes)
- 4 `GOLD_BLOCK` nom + solde ; 11 `GOLD_NUGGET` payer → sélecteur puis message « Tapez le montant » + `/pay <nom>` sans montant ; 13 `EMERALD` HDV ; 15 `BOOK` « Historique des transactions — à implémenter »
- Navigation : 27 Retour, 31 Fermer

### 3.13 Hôtel des ventes — `AuctionUI` / `MyAuctionListingsUI`

- **Titre HDV :** `§8[§6Cantale§8] §7Hôtel des Ventes` — 36
- Commandes : `/ah` `/auction` `/hdv` ; PNJ `hdv`
- Slot 4 : `CHEST` nombre de types en vente
- Annonces slots `{10-15, 19-24, 28, 29, 31, 33}` (16 max affichées)
- Vide : slot 22 barrière
- 30 : `HOPPER` vendre → message `/ah sell <qté|all> <prix>` (item en main)
- 32 : `BOOK` `MyAuctionListingsUI`
- Clic annonce : refuse auto-achat ; `ConfirmDialogUI` puis `buyItem`
- Navigation : 27 Retour, 31 Fermer, 35 Actualiser
- **Mes ventes :** titre `§8[§6Cantale§8] §7Mes Ventes` — 36 ; slot 4 ender chest ; slots 10–15, 19–24, 28–33 (18 max) ; vide = 22 barrière ; clic = `ConfirmDialogUI` d’annulation ; nav 27/31/35

### 3.14 Trade — `TradeSessionUI` (+ `TradeUI` dormant)

- `/trade` sans args : reprend la session ou `PlayerSelectorUI`
- `/trade <joueur>` : demande 60 s, boutons chat / accept
- **TradeSessionUI** titre `§8Échange : §e{autre}` — 54
  - Colonnes 0–3 offre locale (24 slots) ; 5–8 miroir adverse lecture seule
  - 4 : or local (saisie chat) ; 13 : or adverse ; 22 : statut / countdown 5 s ; 31 : confirmation adverse ; 40 : confirmer ; 49 : annuler
  - Dépôt : curseur, shift depuis inventaire ; reprise par clic
- **TradeUI** titre `§8[§6Cantale§8] §7Trade` 27 slots : 11 nouvel échange, 13 système, 15 argent, 22 reprendre / accepter / aucun. `UIManager.openTradeMenu` n’est appelé nulle part.

### 3.15 Sélecteur / confirmation

- **PlayerSelectorUI** : titre variable (`§7Échanger avec`, `§7Inviter un joueur`, `§7Payer un joueur`…), 45 slots ; slot 4 boussole ; têtes dès slot 10 en sautant les bords (`slot % 9 == 8` → +2) ; exclut le viewer ; `slot < 35` donc max 21 têtes ; nav 36/40
- **ConfirmDialogUI** : titre variable, 27 ; 4 papier message ; 11 `LIME_WOOL` confirmer ; 15 `RED_WOOL` annuler. Pas de barre nav (fermeture au clic)

### 3.16 Profil — `ProfileUI` / `StatisticsUI` / `TagCustomizationUI`

- **Titre :** `§8[§6Cantale§8] §7Profil de {nom}` — 45
- Navigation : 36 Retour, 40 Fermer
- `/profile` soi ; `/profile <joueur>` lecture (clics ignorés)
- Soi S1 : 11 stats, 13 Mondes (`COMPASS`), 15 éco, 17 royaume, 27 toggle BossBar, 29 `/home`, 31 `/warp`, 33 `/wanted`, 35 tags
- Slot 13 S1 : Mondes (`COMPASS`).
- **StatisticsUI** titre `§8[§6Cantale§8] §7Statistiques de {nom}` — 45 : 4 tête ; 19 kills ; 21 morts ; 23 streak ; 25 K/D ; 31 playtime ; clics passifs
- **TagCustomizationUI** titre `§8[§6Cantale§8] §7Gestion des Tags` — 36 : 4 livre ; 10 affichage grade ; 16 désactiver tag custom ; 19–25 tags débloqués (papier / livre enchanté si actif) ; vide = 22 papier

### 3.17 Mondes — `MondesUI`

- **Titre :** `&8[&6Cantale&8] &7Mondes` — 27
- `/mondes` `/worlds` `/monde` sans args
- 10 Hub `world_hub` (`COMPASS`) ; 12 Build `world_factions` (`GRASS_BLOCK`) ; 14 Ressources `world_resources` (`IRON_PICKAXE`) ; 16 Warzone `world_warzone` (`DIAMOND_SWORD`) ; 18 `RED_BED` retour spawn hub
- Ressources et Warzone : lore joueurs, règles PvP, prochain reset (`world_cycles` + période 6 h / 12 h)
- Monde absent : lore « Monde indisponible », clic message
- TP : warmup + règles warzone
- Navigation : Retour spawn en 18 ; `addNavigationBar(false, true)` pose Fermer en 22 et Actualiser en 26.

### 3.18 Wanted — `WantedUI`

- **Titre :** `§8[§6Cantale§8] §cPrimes Actives (Wanted)` — 45
- `/wanted` ou `/wanted list` ; PNJ wanted
- Slot 4 crâne ; têtes dès 10 en sautant les bords (`slot % 9 == 8` → +2), max slot 35
- Vide : papier 22 ; manager null → barrière 22
- Clics passifs ; nav 36 Retour, 40 Fermer
- `/wanted join|leave|add|staff` : chat, pas GUI

### 3.19 Shop admin — `ShopMainUI` / `ShopCategoryUI`

- **Titre :** `§8[§6Cantale§8] §7Boutique Admin` — 36
- `/shop` `/adminshop` ; PNJ shop
- Slot 4 : `SUNFLOWER` solde + plancher de prix
- Catégories `shop.yml` : BLOCS (`COBBLESTONE`), BOIS (`OAK_LOG`), MINERAIS (`DIAMOND`), NETHER_END (`BLAZE_ROD`), AGRICULTURE (`WHEAT`), MOB_DROPS (`BONE`), REDSTONE (`REDSTONE`), GUERRE (`TNT`)
- Placement : `slot = 9*(row+1)+1+col`, 7 par ligne → 10–16 puis 19
- Navigation : Fermer 31, Actualiser 35 (pas de Retour)
- **Catégorie** titre `§8[§6Cantale§8] §7Shop — {display-name}` — 54 ; 36 items/page slots 9–44
- Slot 4 solde ; slot 6 : `CHEST` Mode achat / `HOPPER` Mode vente (Bedrock)
- Clic gauche achat 1, shift 64 ; droit vente 1, shift tout ; mode vente : clic simple = vendre 1
- Pagination : 48 précédente, 50 suivante ; 45 Retour catégories ; 49 Fermer ; 53 Actualiser
- SAND / GUNPOWDER blacklist code
- `/shop buy|sell` et `/sell` : commandes, pas GUI

### 3.20 Caisse RARE — `CrateOpenUI`

- **Titre :** `&8⚔ &9Trésor Public &8⚔` — 27
- Condition : item CMD 101 en main, clic coffre/trapped (stations `crate.yml`)
- Centre 13 : animation 28 ticks ; révélation ; fermeture auto 60 ticks
- Fermer le menu n’annule pas le tirage (anti-spam)
- Autres caisses : **pas de GUI coffre**
  - VOTE : boîte BARREL/LOOM, ouverture instantanée + actionbar
  - EPIC : balise / table d’enchant, titre `RITUEL ÉPIQUE`
  - MYTHIC : jet eau/fontaine, titre `OFFRANDE MYTHIQUE`
  - LEGENDARY : clic droit → ticket Discord
- Déjà en cours : « Tu ouvres déjà une caisse... »

### 3.21 Récolte — `HarvestDepositUI`

- **Titre :** `&8[&6Récolte&8] &e{matériau}` — 36
- `/recolte` `/harvest` `/depositrecolte` seulement si `FactionEventManager.isHarvestActive`
- Slots 0–26 dépôt libre ; 27–35 vitres grises ; 30 `LIME_CONCRETE` Déposer ; 31 icône matériau ; 32 `RED_CONCRETE` Annuler
- Matching par titre (pas identité d’inventaire)
- Fermeture sans dépôt : rend les items
- Pas un `BaseUI`

### 3.22 Collections — `CollectionMainUI` → `Category` → `Tiers`

- **Titre :** `§8[§6Cantale§8] §7Collections` — 36
- `/collections` `/collection` ; sync stats dérivées avant ouverture
- Catégories visibles `collections.yml` : Cultures, Minage, Mobs, Réactions chat, Clefs ouvertes, Votes, Quêtes, Argent, Temps de jeu. `events` est `hidden: true`
- Placement : slot 10 puis +1 ; à 17 on saute à 19
- **CollectionCategoryUI** titre `§8[§6Cantale§8] §7{label}` — 54 : papier par clé, slots 0–44
- **CollectionTiersUI** titre `§8[§6Cantale§8] §7{key}` — 36 : slots `10+i` (max 21 paliers) teinture gris / jaune / lime ; clic = `claim`

### 3.23 Quêtes — `QuestMainUI` → périodes → listes

- **Titre :** `§8[§6Cantale§8] §7Quêtes` — 27 ; 11 solo (`DIAMOND_SWORD`), 15 royaume (`SHIELD`)
- `/quetes` `/quests` ; `/quetes royaume` ouvre directement `QuestFactionUI` daily
- **QuestCategorySelectUI** titre `§8[§6Cantale§8] §7Quêtes Solo|Royaume` — 36 : 10 daily `SUNFLOWER`, 12 weekly `CLOCK`, 14 monthly `MAP`, 16 seasonal `NETHER_STAR`
- **QuestSoloUI** titre `§8[§6Cantale§8] §7{période}` — 36 : jusqu’à 14 quêtes slots 10–16 et 19–25 ; `BOOK` / `YELLOW_CONCRETE` / `LIME_CONCRETE` ; clic = accepter
- **QuestFactionUI** titre `§8[§6Cantale§8] §7Quêtes de royaume ({période})` — 54 : slots 0–44, `WRITABLE_BOOK` ou `GOLD_BLOCK` si gagnée ; lecture seule

### 3.24 Shop de royaume — `KingdomShopBuyUI` / `ConfigUI`

- Achat titre `§8[§6Cantale§8] §7Shop de royaume` — 27
- Clic droit coffre enregistré `/rshop create` ; `/rshop open|buy`
- Non configuré : slot 13 barrière
- Configuré : 4 item ; 11/13/15 `LIME_CONCRETE` / `GRAY_CONCRETE` acheter x1/x16/x64
- 18 réapprovisionner si `canRestock` (`CONTAINERS` ou manage)
- 22 configurer si `canManage` (permission `SHOP`)
- Config titre `§8[§6Cantale§8] §7Configurer le shop` — 27 : 4 item actuel ; 11 item en main ; 13 prix (chat) ; 15 retirer (confirm, coffre conservé)
- Shift+clic : ouvre le coffre vanilla stock (`KingdomShopManager.openStock`)

### 3.25 Last death — `LastDeathInventoryUI`

- **Titre :** `§8[§6Cantale§8] §7Mort — {nom}` — 54, lecture seule
- `/lastdeath [joueur]` : coords toujours ; GUI si admin, ou modo **en mode trace** `/moderation`
- Slot 4 crâne ; 0–3 armure (bottes→casque, vitre grise si vide) ; 8 offhand ; 9–44 stockage (inv 0–35) ; 49 fermer

### 3.26 Coffres privés et EC

**PC** titres `ChestType` : `§6Coffre Privé §7#1|#2|#3`

| Coffre | Commande | Accès S1 |
|--------|----------|----------|
| PC1 | `/pc` | tout joueur (1 coffre min) |
| PC2 | `/pc2` | prestige P4+ **ou** abo VIP/GOAT ; admin/owner toujours |
| PC3 | `/pc3` | prestige P6+ **ou** abo GOAT ; admin/owner toujours |

Tailles PC1 : prestige P0–1 = 27, P2–3 = 36, P4+ = 54 ; abo payant = 45 ; max prestige/abo ; admin/owner 54.  
PC2 : P4 = 27, P5+ = 54 ; abo VIP+ = 45.  
PC3 : P6 = 45 ; abo GOAT = 45.  
Staff `cantale.admin` bypasse le compte à l’ouverture perso.

Navigation : si plusieurs coffres, flèche `§eSuivant` dernier slot de la dernière ligne (PDC `pc_nav`).

**EC :** `/ec` — 27 vanilla par défaut. Taille = max(prestige, abo, QoL) :
- Prestige P3+ → 54 (`PrestigeRules.ecSlots`)
- Abonnement payant (Aventurier / VIP / GOAT) → 45 (`SubscriptionRules.CHEST_SLOTS`)
- QoL Couronnes → 45
Dès que la taille dépasse 27, ouverture virtuelle `PrivateChestHolder`. Titre 54 : `§5Ender Chest §7(54)`. Staff : `§c[Staff] §5Ender Chest §8— §e{nom}`.

`plugin.yml` décrit encore `/pc2` « grade VIP » et `/pc3` « grade Chèvre » : le code S1 utilise prestige + abonnement.

Mode combattant bloque ces commandes.

### 3.27 Staff inventaires

- `/admininv` `/ainv` `/seeinv` : modo/admin, cible **en ligne**, GUI 54 `§c[Staff] Inventaire — §e{nom}` ; 0–35 inv, 36–39 armure (casque…bottes), 40 offhand, 41–53 vitres ; édition live
- `/adminpc` `/apc` : modo/admin (`StaffAccess`), hors ligne OK, titre `§c[Staff] Coffre Privé #n §8— §e{nom}`
- `/adminec` `/aec` : EC live si en ligne ; hors ligne vanilla inaccessible

### 3.28 Workbench

- `/workbench` `/wb` `/craft` : `openWorkbench` vanilla
- Condition : `cantale.admin` **ou** abo VIP/GOAT (`SubscriptionRules.workbench`)

### 3.29 GUI dormantes (détail)

**FactionPowerShopUI** — `§8[§6Cantale§8] §7Pouvoir — {nom}` 54 : info slot 4 ; achat slots 29–32 (1/2/3/5) et 33 max. Plus ouvert (`handlePowerBuy` refuse ; `handlePowerBuyLegacy` inutilisé).

**FactionHomesUI** — stub 27 titre `§8[§6Cantale§8] §7Homes — {nom}` ; slot 13 barrière « Homes de royaume retirés ». Jamais instanciée. Homes S1 : `/r home` chat + `/rhome`.

**LeaderboardUI** — `§8[§6Cantale§8] §7Classements` 27 : 10 kills, 12 morts, 14 richesse, 16 royaumes, 22 réactions chat. **LeaderboardCategoryUI** — `§8[§6Cantale§8] §7Classement: {cat}` 45. Jamais instanciées. `/leaderboard` alias `/top` affiche PvP / Build / Eco / Events en chat.

**WorldMapUI** — `§8[§6Cantale§8] §7Carte du monde` 54 : 7×4 tuiles `FILLED_MAP` ; contrôles 36 zoom−, 37 zoom+, 38 position, 39 info, 40 claims, 41 markers, 42 terrain, 43 légende, 44 minimap. Bedrock → `WorldMapTileActionUI` titre `§8[§6Carte§8] §7Chunk §e{x}§7, §e{z}`. `MapCommand` non enregistré (`/carte` absent de `plugin.yml`). `MinimapHotkeyListener` ouvre aussi `WorldMapUI` si la map serveur est active.

### 3.30 Chat / HUD serveur (pas d’inventaire)

- **TPA :** boutons `[Accepter]` `/tpyes` `[Refuser]` `/tpno`, 60 s
- **BossBar** (`events.yml` `player-info-bossbar`, 5 s) : Cantox → Royaume+prestige → Wanted → Event → Réaction chat → Combat. Toggle profil slot 27.
- **Scoreboard** `cantale_fevt` pendant event faction
- **CrateOpenUI** actionbar spinner ; EPIC/MYTHIC titles
- **Guide** : messages d’étapes, `/guide next|skip`
- **Livre kit** : 3 pages, `WRITTEN_BOOK` « Guide de Cantale »
- `/pass` `/prestige` `/boutique` `/vote` : chat + liens, pas de GUI

### 3.31 Client Fabric

Handshake canal `cantale:map` (`ClientMapBridge`). Sans serveur Cantale : carte terrain seul.

- **StatusHud** : panneau haut-gauche ; combat (secondes + adversaire + barre) ; boussole N–NW ; territoire Wilderness / Royaume / Claim + relation. Masqué si écran ouvert, F3, ou handshake absent
- **MinimapHud** : 120 px haut-droite, touche N, zoom 4 blocs/px, cadre or
- **MapScreen** : plein écran, drag, molette, panneau 220 px, filtres claims/warps/homes/FW/waypoints, TP avec confirmation
- **Waypoints** : beams + icônes HUD
- **Cosmetics** : titre / aura / cape du pass (`cosmetics` packet)

Lang client : `ClientMod/src/main/resources/assets/cantale/lang/fr_fr.json` et `en_us.json`. Aucune texture PNG dans le mod (rendu canvas / couleurs).

---

## 4. Catalogue des items custom

Identité : PDC `cantale:custom_item` + hash `cantale_auth` + `CustomModelData`.  
Obtention typique : `/customitem <type> [joueur]` (`cantale.admin` ou console), caisses, quêtes.

### 4.1 Types `CustomItemType` S1 (26)

L’enum Java compte encore 28 valeurs. `VIE` et `RUNE_FORTIFICATION` restent dans le code (`@Deprecated`) : [§10](#10-reliquats-hors-s1--dépréciés). `/customitem` ne les liste plus et refuse le give.

| Id enum | Nom | Material | CMD | Modèle pack | Texture | S1 |
|---------|-----|----------|-----|-------------|---------|----|
| PICKANTAXE_IRON_1X1 | Pickantaxe Fer 1x1 | IRON_PICKAXE | 1001 | pickantaxe_iron_1x1 | pickantaxe_iron.png | actif |
| PICKANTAXE_IRON_3X3 | … 3x3 | IRON_PICKAXE | 1002 | pickantaxe_iron_3x3 | idem | actif |
| PICKANTAXE_IRON_5X5 | … 5x5 | IRON_PICKAXE | 1003 | pickantaxe_iron_5x5 | idem | actif |
| PICKANTAXE_IRON_7X7 | … 7x7 | IRON_PICKAXE | 1004 | pickantaxe_iron_7x7 | idem | actif |
| PICKANTAXE_DIAMOND_1X1…7X7 | Pickantaxe Diamant | DIAMOND_PICKAXE | 1011–1014 | pickantaxe_diamond_* | pickantaxe_diamond.png | actif |
| PICKANTAXE_NETHERITE_1X1…7X7 | Pickantaxe Netherite | NETHERITE_PICKAXE | 1021–1024 | pickantaxe_netherite_* | pickantaxe_netherite.png | actif |
| CANTAXE_IRON | Cantaxe Fer | IRON_AXE | 2001 | cantaxe_iron | cantaxe_iron.png | actif |
| CANTAXE_DIAMOND | Cantaxe Diamant | DIAMOND_AXE | 2002 | cantaxe_diamond | cantaxe_diamond.png | actif |
| CANTAXE_NETHERITE | Cantaxe Netherite | NETHERITE_AXE | 2003 | cantaxe_netherite | cantaxe_netherite.png | actif |
| MULTI_CANTOOL_IRON_1X1 | Multi-Cantool Fer 1x1 | IRON_PICKAXE | 3001 | multicantool_iron_1x1 | multicantool_iron.png | actif |
| MULTI_CANTOOL_IRON | Multi-Cantool Fer | IRON_PICKAXE | 3002 | multicantool_iron | idem | actif |
| MULTI_CANTOOL_DIAMOND_1X1 / DIAMOND | | DIAMOND_PICKAXE | 3011 / 3012 | multicantool_diamond* | multicantool_diamond.png | actif |
| MULTI_CANTOOL_NETHERITE_1X1 / NETHERITE | | NETHERITE_PICKAXE | 3021 / 3022 | multicantool_netherite* | multicantool_netherite.png | actif |
| CANTALAME | Cantalame | NETHERITE_SWORD | 5001 | cantalame | cantalame.png | actif (caisses) |
| GARDE_HELMET | Casque du Garde | NETHERITE_HELMET | 9001 | garde_helmet | fallback vanilla | actif |
| GARDE_CHESTPLATE | Plastron | NETHERITE_CHESTPLATE | 9002 | garde_chestplate | fallback | actif |
| GARDE_LEGGINGS | Jambières | NETHERITE_LEGGINGS | 9003 | garde_leggings | fallback | actif |
| GARDE_BOOTS | Bottes | NETHERITE_BOOTS | 9004 | garde_boots | fallback | actif |

Multi-Cantool : `MultiCantoolVisualAdapter` n’applique le CMD visuel que sur la forme pioche ; les JSON hache/pelle/cisailles dispatchent quand même 3001–3022.

Affichage GUI : items custom peuvent apparaître dans HDV, trade, PC, admininv, last death, rshop, récompenses caisse — avec leur CMD si le pack est chargé.

### 4.2 Clefs de caisse (5) — `CrateManager.createCrateItem`

| Type | Nom item | Material | CMD | Modèle | Texture actuelle |
|------|----------|----------|-----|--------|------------------|
| VOTE | Cadeau du Roi | PAPER | 100 | crate_vote | fallback `minecraft:item/paper` |
| RARE | Trésor Public | TRIPWIRE_HOOK | 101 | crate_rare | fallback tripwire_hook |
| EPIC | Médaille du Tournoi (`getItemName`) ; enum `Médaille Épique` | SUNFLOWER | 102 | crate_epic | fallback sunflower |
| MYTHIC | Pièce Mythique | GOLD_NUGGET | 103 | crate_mythic | fallback gold_nugget |
| LEGENDARY | Ticket Légendaire | WRITABLE_BOOK | 104 | crate_legendary | fallback writable_book |

Sources : votes, quêtes, collections, events, `/crate give`, drop hebdo, tutoriel (Vote).

### 4.3 Items pack sans type Java S1

| Asset | CMD pack | Code |
|-------|----------|------|
| `statio_lytras.json` + `.png` | aucun `items/elytra.json` | retiré gameplay (`CrateLootRules`) |
| `cantox_coin.json` + `cantox.png` | gold_nugget 8001 | aucun `setCustomModelData(8001)` |
| gold_nugget seuil 24 | ancien CMD rune | reliquat pack ; voir [§10](#10-reliquats-hors-s1--dépréciés) |

**Total items custom S1 : 31** (26 types + 5 clefs). Reliques pack hors gameplay S1 : Statio, Cantox. Vie et Rune : [§10](#10-reliquats-hors-s1--dépréciés).

---

## 5. Catalogue resource pack (GUI / items / HUD)

Racine : `Cantale-ResourcePack-full/`. Format `min_format`/`max_format` `[97, 1]`. Pack optionnel S1.

### 5.1 Conteneurs et chrome

| Fichier | Taille | Appelant |
|---------|--------|----------|
| `assets/minecraft/textures/gui/container/generic_54.png` | 176×222 | Tous coffres 54 (PC, HDV, menus 6 lignes, trade, admininv) |
| `assets/minecraft/textures/gui/container/inventory.png` | 176×166 | Inventaire joueur |
| `assets/minecraft/textures/gui/container/crafting_table.png` | 176×166 | Établi (`/workbench` et vanilla) |
| `assets/minecraft/textures/gui/widgets.png` | 256×256 | Boutons vanilla |
| `assets/minecraft/textures/gui/title/minecraft.png` | 256×44 | Logo titre CANTALE |
| `assets/minecraft/textures/gui/title/background/panorama_0..5.png` | 64×64 | Panorama titre (placeholders) |
| `assets/minecraft/textures/gui/title/background/panorama_overlay.png` | 16×128 | Overlay panorama |
| `pack.png` | 64×64 | Icône pack |

Pas de texture GUI **par menu** : le plugin n’envoie que des items vanilla + titres texte. Le fond 54 est unique.

Absents (cités dans d’anciens guides) : `enderchest.png`, `edition.png`.

### 5.2 HUD pack

| Fichier | Taille | Usage S1 |
|---------|--------|----------|
| `gui/sprites/hud/hotbar.png` | 182×22 | Hotbar |
| `gui/sprites/hud/hotbar_selection.png` | 24×23 | Sélection |
| `gui/sprites/hud/crosshair.png` | 15×15 | Viseur |
| `gui/sprites/hud/experience_bar_background.png` | 182×5 | XP |
| `gui/sprites/hud/experience_bar_progress.png` | 182×5 | XP |
| `gui/sprites/hud/heart/full.png` `empty.png` | 9×9 | Cœurs vanilla |
| `gui/sprites/hud/food/full.png` `empty.png` | 9×9 | Faim |
| `gui/sprites/hud/cantale_life_full.png` `empty.png` | 8×8 | Reliquat pack : police S1 ne les référence plus ([§10](#10-reliquats-hors-s1--dépréciés)) |

### 5.3 Font et lang pack

- `assets/minecraft/font/default.json` : space + include default/space. **Aucun glyphe custom.**
- `assets/minecraft/lang/fr_fr.json` : titres conteneurs FR, morts PvP, respawn libre, wanted, Cantox.

### 5.4 Item Model Definitions (`assets/minecraft/items/`)

21 fichiers : iron/diamond/netherite pickaxe, axe, shovel, shears, netherite sword, paper, tripwire_hook, sunflower, gold_nugget, writable_book, totem_of_undying, netherite helmet/chest/leggings/boots.

`totem_of_undying.json` : `entries: []` — plus de dispatch Vie. `paper.json` dispatch encore CMD 6001 (reliquat rune, [§10](#10-reliquats-hors-s1--dépréciés)).

### 5.5 Modèles `assets/cantale/models/item/` (35 JSON)

Pickantaxes 12, cantaxes 3, multicantools 6, cantalame, cantox_coin, statio_lytras, crates 5, garde 4. Modèles `vie` et `rune_fortification` : reliquats pack ([§10](#10-reliquats-hors-s1--dépréciés)).

### 5.6 Textures items (14 PNG 16×16)

`pickantaxe_{iron,diamond,netherite}.png`, `cantaxe_{iron,diamond,netherite}.png`, `multicantool_{iron,diamond,netherite}.png`, `cantalame.png`, `statio_lytras.png`, `cantox.png`. Textures `vie.png` et `rune_fortification.png` : reliquats pack ([§10](#10-reliquats-hors-s1--dépréciés)).

Manquants : `crate_*.png` (5), `garde_*.png` (4). Voir `Cantale-ResourcePack-full/docs/textures-item-README.md`.

### 5.7 Modèles vanilla de repli `assets/minecraft/models/item/`

`iron/diamond/netherite` outils, `paper`, `gold_nugget`, `totem_of_undying`, `nether_star`, `diamond_sword`, `elytra` — fallback 1.21.3 ; le client 26.3 lit `items/*.json`.

### 5.8 Site

Le site sert des **skins / avatars** (`/api/minecraft/*`), pas les PNG du pack Cantale. Boutique web : UI Next.js, hors resource pack.

**Textures PNG inventoriées dans le pack : 38.**

---

## 6. HUD client Fabric

Fichiers : `ClientMod/src/main/java/fr/cantale/client/ui/{StatusHud,MinimapHud,MapScreen}.java`, rendu `render/*`, réseau `CantaleNetworkHandler` / `CantaleMapPayload`.

| Élément | Déclencheur | Assets |
|---------|-------------|--------|
| StatusHud | monde + handshake | couleurs `ClaimColors`, lang `cantale.hud.*` `cantale.territory.*` |
| MinimapHud | touche N | canvas `MapCanvas` |
| MapScreen | touche M | lang `screen.cantale.map.*` |
| Waypoints | markers serveur + perso | `MarkerIcons` |
| Cosmetics | packet `cosmetics` | particules / nametag, pas de PNG dédié |

Paquets client → serveur autorisés : `hello`, `inspect`. Serveur pousse claims, warps, homes, HUD, cosmetics.

Le HUD Fabric **ne dépend pas** du resource pack serveur.

---

## 7. Écarts pack vs code

| Écart | Détail |
|-------|--------|
| Textures caisses absentes | CMD 100–104 branchés, PNG manquants, modèles en fallback vanilla |
| Textures Garde absentes | CMD 9001–9004, modèles en netherite vanilla |
| Vie / rune / glyphes vies | Reliquats hors S1 : [§10](#10-reliquats-hors-s1--dépréciés) |
| `generic_54` unique | Menus 27/36/45 utilisent le fond coffre vanilla correspondant ; seul 54 est overridé |
| `enderchest.png` | Non fourni ; EC 54 virtuel utilise le fond coffre 54 |
| Statio-Lytras | PNG + modèle orphelins, plus de type Java |
| Cantox coin CMD 8001 | Pack dispatch, aucun give code |
| `UI_GUIDE.md` / `docs/UI_GUIDE.md` | Décrivent des GUI jamais alignées (HomeUI, WarpUI, VoteUI, AdminUI…) |
| `RESOURCE_PACK_GUIDE.md` racine | Table CMD globalement juste ; `docs/RESOURCE_PACK_GUIDE.md` encore en pack_format 75 / vies |
| `plugin.yml` pc2/pc3 | Texte VIP/Chèvre vs code prestige + abo |
| Menu principal slot 21 | `/leaderboard kills` alors que S1 `/top` est PvP/Build/Eco/Events |
| `FactionPowerShopUI` / cartes GUI | Code conservé, gameplay S1 fermé |
| `LifeUI` | Reliquat hors S1 : [§10](#10-reliquats-hors-s1--dépréciés) |
| Zip vs sources | `unzip -l` : mêmes fichiers utiles que `Cantale-ResourcePack-full/` |
| Site | Pas de service des textures d’items custom |
| `MondesUI` slot 18 | Retour spawn (`RED_BED`) ; Fermer reste en 22 |

---

## 8. Mapping inverse fichier → interfaces

### 8.1 Java UI → interfaces

| Fichier | Interfaces |
|---------|------------|
| `ui/inventory/BaseUI.java` | toutes les GUI `extends BaseUI` |
| `ui/UIManager.java` | MainMenu, FactionMain, Profile, Auction, TradeUI (dormant) |
| `ui/inventory/MainMenuUI.java` | Menu principal |
| `ui/inventory/FactionMainUI.java` | Royaume |
| `ui/inventory/FactionMembersUI.java` | Membres |
| `ui/inventory/MemberActionUI.java` | Actions membre |
| `ui/inventory/FactionClaimsUI.java` | Claims |
| `ui/inventory/ClaimActionUI.java` | Actions claim |
| `ui/inventory/FactionBankUI.java` | Banque |
| `ui/inventory/FactionBankHistoryUI.java` | Historique |
| `ui/inventory/FactionPowerShopUI.java` | Pouvoir (dormant) |
| `ui/inventory/FactionPermsUI.java` | Permissions |
| `ui/inventory/FactionMapUI.java` | Carte claims |
| `ui/inventory/FactionWarpsUI.java` | Warps |
| `ui/inventory/WarpActionUI.java` | Actions warp |
| `ui/inventory/FactionHomesUI.java` | Stub homes |
| `ui/inventory/EconomyUI.java` | Économie |
| `ui/inventory/AuctionUI.java` | HDV |
| `ui/inventory/MyAuctionListingsUI.java` | Mes ventes |
| `ui/inventory/TradeUI.java` | Menu trade dormant |
| `ui/inventory/TradeSessionUI.java` | Échange |
| `ui/inventory/PlayerSelectorUI.java` | Sélecteur |
| `ui/inventory/ConfirmDialogUI.java` | Confirmations |
| `ui/inventory/ProfileUI.java` | Profil |
| `ui/inventory/StatisticsUI.java` | Stats |
| `ui/inventory/LifeUI.java` | Reliquat hors S1 ([§10](#10-reliquats-hors-s1--dépréciés)) |
| `ui/inventory/MondesUI.java` | Mondes |
| `ui/inventory/TagCustomizationUI.java` | Tags |
| `ui/inventory/LeaderboardUI.java` | Classements GUI orphelin |
| `ui/inventory/LeaderboardCategoryUI.java` | Top catégorie orphelin |
| `ui/inventory/WantedUI.java` | Primes |
| `ui/inventory/ShopMainUI.java` | Shop |
| `ui/inventory/ShopCategoryUI.java` | Shop catégorie |
| `ui/inventory/CrateOpenUI.java` | Trésor Public |
| `ui/inventory/HarvestDepositUI.java` | Récolte |
| `ui/inventory/CollectionMainUI.java` | Collections |
| `ui/inventory/CollectionCategoryUI.java` | Collection catégorie |
| `ui/inventory/CollectionTiersUI.java` | Paliers |
| `ui/inventory/QuestMainUI.java` | Quêtes |
| `ui/inventory/QuestCategorySelectUI.java` | Périodes |
| `ui/inventory/QuestSoloUI.java` | Solo |
| `ui/inventory/QuestFactionUI.java` | Royaume |
| `ui/inventory/KingdomShopBuyUI.java` | Rshop achat |
| `ui/inventory/KingdomShopConfigUI.java` | Rshop config |
| `ui/inventory/LastDeathInventoryUI.java` | Last death |
| `ui/inventory/WorldMapUI.java` | Carte monde dormante |
| `ui/inventory/WorldMapTileActionUI.java` | Action tuile dormante |
| `ui/map/MapUI.java` | Tuiles FILLED_MAP / minimap item |
| `ui/chat/ChatMenu.java` | TPA, helpers |
| `ui/bossbar/RotatingBossBarManager.java` | BossBar |
| `events/FactionEventScoreboard.java` | Sidebar |
| `privatechest/PrivateChestService.java` | PC / EC |
| `commands/AdminInvCommand.java` | Admin inv |
| `rshop/KingdomShopListener.java` | Ouverture rshop |

### 8.2 Pack → interfaces

| Fichier pack | Interfaces / items |
|--------------|-------------------|
| `generic_54.png` | Toutes GUI 54 (menus, PC 54, trade, last death, admininv, carte claims) |
| `inventory.png` | Inventaire joueur (toujours visible sous les GUI) |
| `crafting_table.png` | `/workbench` |
| `widgets.png` | Boutons vanilla |
| `title/minecraft.png` + panorama | Écran titre |
| HUD sprites | Hotbar, cœurs, faim, XP, viseur |
| `items/*.json` + modèles cantale | Items custom en main, HDV, trade, coffres, drops |
| `lang/fr_fr.json` | Titres coffres vanilla + messages pack |
| `font/default.json` | Police (plus de glyphes Cantale) |
| Textures items PNG | Pickantaxe, Cantaxe, Multi, Cantalame, Statio, Cantox. Vie / Rune : reliquats pack |

### 8.3 Client → interfaces

| Fichier | Interface |
|---------|-----------|
| `StatusHud.java` | HUD combat / territoire |
| `MinimapHud.java` | Minimap N |
| `MapScreen.java` | Carte M |
| `WaypointWorldRenderer.java` | Waypoints |
| `CosmeticRenderer.java` | Pass |
| `lang/fr_fr.json` | Libellés HUD / carte |

---

## 9. Commandes sans GUI (pour éviter les faux positifs)

Ces commandes **n’ouvrent pas** d’inventaire en S1 : `/balance`, `/pay` (sauf passage par EconomyUI), `/home`, `/warp`, `/vote`, `/top`, `/daily`, `/prestige`, `/pass`, `/boutique`, `/faq`, `/guide`, `/link`, `/sell`, `/spawn`, `/rtp`, `/tpa`, `/r create|info|list`, `/r members`, `/r home`, `/crate preview`, `/events`, `/admin`, `/moderation`.

Commandes vies encore enregistrées dans `plugin.yml`, refusées en S1 (respawn libre) : `/dropvie`, `/givevie`, `/addlife`, `/removelife`, `/listemorts`, `/r revive`. Détail : [§10](#10-reliquats-hors-s1--dépréciés).

---

## 10. Reliquats hors S1 / dépréciés

CDC §9.1, §10.3 : items **Vie** et **Rune de Fortification** retirés du gameplay ; respawn infini. Le claim renforcé S1 (banque de royaume, clé technique `PASDIC`) est le nom joueur actuel.

Le joueur S1 voit le respawn libre, le profil Mondes, et le claim renforcé. Les classes, commandes et assets ci-dessous restent dans le dépôt comme reliquats.

### 10.1 Flag et commandes vies

| Élément | État réel |
|---------|-----------|
| `lives.gameplay-enabled` | Défaut Java / `config.yml` : `false`. Clé absente = S1. |
| `/dropvie` `/givevie` `/addlife` `/removelife` | Enregistrées (`LifeCommand` `@Deprecated`). Refus : « Les vies sont retirées en Saison 1. » |
| `/listemorts` | Enregistrée. Refus : « La Liste n'existe plus. » |
| `/r revive` | Refus : réanimation retirée. |
| Discord `/givevie` | Slash conservé, libellé « Retiré en Saison 1 ». |

### 10.2 GUI et HUD vies

| Élément | État réel |
|---------|-----------|
| `LifeUI` | Classe conservée. Ouverture uniquement depuis `ProfileUI` slot 13 **si** le flag vies est `true`. Défaut S1 : slot 13 = Mondes. |
| `ProfileUI` / `StatisticsUI` | Lignes vies seulement si le flag est `true`. |
| BossBar | Slide vies seulement si le flag est `true`. |
| `StatusHud` Fabric | Aucun cœur de vies. Lang `cantale.hud.lives_*` encore présent, inutilisé par le HUD S1. |
| Pack glyphes | `cantale_life_full.png` / `empty.png` orphelins ; `font/default.json` sans glyphe custom. |

### 10.3 Items Vie et Rune

| Élément | État réel |
|---------|-----------|
| Enum | `CustomItemType.VIE` (totem, CMD 7001) et `RUNE_FORTIFICATION` (paper, CMD 6001), `@Deprecated`. |
| Give | `/customitem`, giveaway Discord, caisses (`CrateLootRules`) : refus S1. |
| Shop / `shop.yml` / `crate.yml` | Absents. Wiki / vitrine site : fiches d’archive hors catalogue public. |
| Usage Vie | `CustomItemListener` refuse le clic-droit en S1. `grantMonthlyLives` retourne 0. |
| Usage Rune | Clic-droit rune : message « plus utilisées ». Listener encore enregistré. Sneak + main vide peut encore retirer une fortification **déjà en base** et recréer une rune. Protections / taxe des chunks `fortified_chunks` historiques restent dans le listener et `TerritoryTaxManager`. |
| Pack Vie | `vie.json`, `vie.png` présents. `totem_of_undying.json` : `entries: []` (CMD 7001 non dispatché). Si un item Vie était créé, le code poserait encore 7001. |
| Pack Rune | `rune_fortification.json` / `.png`. `paper.json` dispatch encore 6001. `gold_nugget.json` seuil 24 : ancien CMD rune. |

### 10.4 Claim renforcé (S1)

Le joueur voit **claim renforcé** (`ClaimActionUI`, carte claims violet, permission affichée « Claim renforcé »). La clé enum / SQL reste `PASDIC`. Conversion par banque de royaume.

---

## 11. Guides liés

- Commandes : [`COMMANDS.md`](../COMMANDS.md), [`docs/Commands.md`](Commands.md)
- Pack : [`RESOURCE_PACK_GUIDE.md`](../RESOURCE_PACK_GUIDE.md)
- Client : [`ClientMod/README.md`](../ClientMod/README.md)
- Caisses : [`docs/CratesSetup.md`](CratesSetup.md)
- CDC S1 : [`docs/CAHIER_DES_CHARGES_REFONTE.md`](CAHIER_DES_CHARGES_REFONTE.md)
- Aperçu HTML : `docs/gui-preview/index.html` (si le chantier parallèle l’a publié)

*Inventaire code au 28 décembre 2026. Toute nouvelle GUI doit être ajoutée ici.*
