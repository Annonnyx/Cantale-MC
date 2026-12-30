# TODO Saison 1 — Refonte Cantale

Source de vérité : [`docs/CAHIER_DES_CHARGES_REFONTE.md`](./CAHIER_DES_CHARGES_REFONTE.md) (v1.1, 27 décembre 2026).

Règle dépôt : aucun fichier ni dossier n’est supprimé. Les systèmes retirés du gameplay restent dans le code, marqués dépréciés, et ne sont plus exposés aux joueurs.

Légende : `[ ]` à faire · `[-]` en cours · `[x]` fait.

Ordre d’implémentation : chaque lot s’appuie sur le précédent. Les points ouverts du CDC §21 (prix euros, quantités de Couronnes gagnées, calendrier events) ne bloquent pas le socle.

---

## 0. Socle / docs / identité

- [x] **CDC S1 figé** — `docs/CAHIER_DES_CHARGES_REFONTE.md` v1.1. *Acceptation :* identité Royaume, 4 mondes, vies retirées, Couronnes, guerres joueurs.
- [x] **TODO S1 séquencée** — ce fichier. *Acceptation :* lots 0–11, refs CDC, critères d’acceptation.
- [x] **Vocabulaire Royaume partout** — messages YAML, `plugin.yml` (`/r` `/rc` `/rw`), GUI, commandes Java, `COMMANDS.md`, Discord, `faq.yml` S1. `/r` principal, `/f` alias. Resource pack : lot 9. CDC §1.3, §2.4, §20.1.
- [x] **Retirer l’identité hardcore des textes joueur** — PASDIC nommé claim renforcé ; FAQ, tutoriel, welcome, profil, bossbar sans vies. CDC §2.4, §18.25, §20.1.
- [x] **Marquer déprécié sans supprimer** — vies, pouvoir, PASDIC, secret, Serial Killer, raids, runes, Statio-Lytras (getter de rang), empires / pays, monde `world` (`WorldTopology.LEGACY`). CDC §3.7, §17.
- [x] **Docs stack** — `docs/Installation.md` / `Overview.md` / `PORTAGE_PAPER_26_3.md` : Paper 26.3, Java 25. CDC §17.
- [x] **Aperçu GUI hors-jeu** — `docs/gui-preview/index.html` : inventaires Paper, commandes plugin, items custom, HUD Fabric, sans lancer Minecraft.

## 1. Site public S1 (cette étape)

- [x] **Identité home / nav / footer / metadata** — Royaume, chill-compétitif, build + PvP + farm, plus de trois vies. CDC §2.2, §2.4, §16.2.
- [x] **Concept & CTA rejoindre** — 4 mondes, Bedrock, Java 26.3 / Via, plus de 1.21 hardcore. CDC §3, §4, §5.
- [x] **Royaumes** — `/royaumes` (+ fiches), `/factions` redirigé. Vocabulaire Royaume ; prestige live R0–R5. CDC §6, §16.2.
- [x] **Classements** — 4 tableaux de royaume (PvP, Build, Économie, Events) branchés sur les scores S1 ; états vides si aucun score ; plus de vitrine « Vies ». CDC §11.1, §16.2.
- [x] **`/la-liste`** — plus un mémorial 0 vie ; page Saison 1 / respawn. Fichiers conservés. CDC §2.4, §10.3.
- [x] **Boutique Couronnes** — paliers Commun 10 / Rare 45 / Épique 250 / Mythique 1 000 / Légendaire ticket d’or. Jamais Cantox, jamais avantage PvP. Checkout « bientôt », aucun prix euro inventé. CDC §8.9, §21.1.
- [x] **Wiki / règlement / items / vote** — wiki réécrit sur le serveur S1 fini (prestige, guerre/siège, métiers, Couronnes, `/r`). Plus de vies, PASDIC nommé claim renforcé, Bedrock supporté, items Vie/Rune retirés de la vitrine. Anciens slugs wiki redirigés. CDC §3.3, §9, §16.2.
- [x] **Profils / stats / carte** — vies masquées ; PASDIC affiché « claim renforcé » côté joueur. CDC §2.4, §6.6.
- [x] **Motion & graphiques** — Lenis + GSAP ScrollTrigger ; Anime.js (tracés SVG) ; ECharts pour stats ; `prefers-reduced-motion` respecté. Classements : structure S1, pas de scores inventés.
- [x] **Observatoire `/stats`** — tableau de bord dense (KPI, courbes, jauges, radar, heatmap, sankey) branché sur le registre réel ; états vides et filtres monde / période / royaume prêts. Aucun score inventé. CDC §16.2.
- [x] **Polish copy S1 restant** — chat, connexion, carte, wiki, vote, recrutement, mentions. Fond Oriflamme plat (plus de grain). Preview DA : `/design` (7 planches). Live : L’Oriflamme, header sombre. Hero : titre CANTALE seul sur fond sombre. Route publique Saison 1 : `/saison` (`/la-liste` redirigé, fichiers conservés).
- [x] **Fiches royaume live prestige / diplomatie** — `/royaumes` et fiches lisent `factions.prestige`, `player_prestige` et `diplomatie`. Palier R0–R5, claims max, alliances / guerres. Tiret si la colonne n’est pas lisible. CDC §16.2.
- [x] **Brancher les 4 classements sur les scores S1** — `/classements` lit `kingdom_rankings` + économie banque/membres, votes plafonnés à 5 %. État vide si aucun score > 0. CDC §11.
- [x] **Boutique site** — hero, 3 abonnements (2,99 / 5,99 / 13,99 €), code couleur Aventurier bleu / VIP rouge / GOAT doré, tableau comparatif, roulette hebdo, catalogue Couronnes. Checkout toujours fermé. Prod Vercel `dpl_GkiUWQknYqkYKuP6FVNQbh3KsZR7` sur www.cantale.world.
- [ ] **Paiement Couronnes / abonnements** — après micro-entreprise (§21.1).
- [x] **Découvrabilité Google / IA** — robots, sitemap www, canonical, JSON-LD, `/a-propos`, `/llms.txt`. CDC §16.2.

## 2. Portage Paper 26.3 + Via + Geyser

Préparation : [`docs/PORTAGE_PAPER_26_3.md`](./PORTAGE_PAPER_26_3.md). Plugin compilé et packagé contre `paper-api` 26.3.build.278-stable, Java 25. 93 tests réussis, voir [le compte rendu de recette](AUDIT_S1_2026-12-30.md).

- [x] **Paper 26.3 + Java 25** — `pom.xml` + `api-version: '26.3'`. CDC §3.1, §3.6.
- [x] **Porter CantalePlugin 1.21.11 → 26.3** — compile sans erreur d’API ; jar `target/cantale-plugin-1.0.0-SNAPSHOT.jar`. Démarrage local validé avec SQLite et MySQL. CDC §3.6.
- [-] **ViaVersion + ViaBackwards 5.13.2** — statuts des trois protocoles vérifiés. Connexions et véhicules à tester. CDC §3.2.
- [-] **Geyser + Floodgate** — statut Bedrock local reçu. Session Bedrock et accès réseau à vérifier. CDC §3.3.
- [-] **GrimAC + module natif** actifs sur 26.3. Recette des alertes et du comportement avec ViaBackwards à effectuer. CDC §3.1, §15.1.
- [x] **Kick clair Java < 1.21** — `ProtocolGuardListener` via protocole Via (seuil 767). CDC §3.2.
- [x] **GUI coffres utilisables Bedrock** (clic simple) — `/mondes` déjà simple ; claims, warps, carte monde Bedrock, shop (mode vente) ouvrent des menus clic simple. CDC §3.3, §23.

## 3. Mondes, onboarding

- [x] **4 mondes persistants** — hub, build, ressources, warzone déjà créés. Claims uniquement monde Build ; legacy `world` hors claim / spawn / rtp. CDC §4.
- [x] **`/mondes` GUI** + `/rtp` Build ou Ressources seulement. CDC §4.4, §14.
- [x] **Règles mondes CDC** — PvP hub / Build hors event / Ressources interdit, warzone forcé ; chute et portails hub annulés ; homes perso Build seulement ; coffres farm en Ressources ; bordure 528 blocs Ressources + Warzone ; RTP Ressources dans la zone, RTP Build hors claims ; timer reset dans `/mondes` ; lit spawn slot 18. CDC §4.2, §4.4.
- [x] **Première connexion** — spawn hub, kit, resource pack proposé (non bloquant), `/guide`, `/lang`. CDC §5.1, §3.4.
- [x] **Kit de départ** identique Java/Bedrock, sans item haut tier. CDC §5.2.
- [x] **Tutoriel réécrit et branché** — `/guide`, première connexion. CDC §5.3.
- [x] **FAQ / guide** — `faq.yml` S1 ; `/faq` lecture joueur ; fiches locales préservées au démarrage. CDC §5.4, §3.3.
- [x] **Parrainage sans +1 vie** — 500 Cantox + 80 prestige chacun. CDC §5.5.
- [x] **PNJ hub** — villageois hub (shop, quêtes, collections, guide, HDV, events, primes, Couronnes) ; `/npc create|remove|move|action|list` staff. CDC §13.4.

## 4. Royaumes / prestige / claims

- [x] **`/r` = `/f`**, création à 2 joueurs, coût 0. CDC §6.1, §22.2.
- [x] **Matrice `/r perms` configurable** + droits Vétéran. GUI + table `faction_permissions`. CDC §6.2, §6.3.
- [x] **Claims monde Build uniquement** ; max claims = prestige royaume (R0 = 40). CDC §6.5, §7.2.
- [x] **Claim renforcé** remplace PASDIC (nom joueur) ; alias `/r reinforce`. CDC §6.6.
- [x] **Patrimoine** `/chunkprotect`. CDC §6.7.
- [x] **Homes de royaume** restaurés (`/r home|sethome|delhome`, `/rhome`). CDC §6.8. Slots extra au shop si R5, officier+, banque.
- [x] **Homes perso par grade** — 3 sans grade, 5 Aventurier, 8 VIP, 13 GOAT. Slot extra à P6 pour 1 000 000 Cantox (`/shop custom`).
- [x] **Alliance mutuelle + `/r unally`**. CDC §6.11.
- [x] **Retirer du gameplay** : pouvoir, raids, secret, `/r enemy` comme guerre. Code conservé. CDC §6.12.
- [x] **Prestige joueur P0–P6** et **prestige royaume R0–R5**. Tables `player_prestige` / `factions.prestige`. CDC §7. Monter de palier joueur verse des Couronnes.
- [x] **3 métiers** — plus d’Artisan ; Négociant hors pouvoir. CDC §13.3.

## 5. Économie / Couronnes

- [x] **Cantox jamais vendus** ; Couronnes = solde unique (`/couronnes`, `/balance`, `/boutique`), jamais convertible. CDC §8.1, §8.9.
- [x] **Boutique `/boutique`** distincte de `/shop` ; alias `boutique` retiré de `/shop`. Paiement euros encore §21. CDC §8.3, §8.9.
- [x] **Paliers 10 / 45 / 250 / 1 000** ; Légendaire = ticket d’or. Affichés par `/boutique`. CDC §8.9.2–8.9.3.
- [x] **`/sell` + plafonds × prestige**. CDC §8.3.
- [x] **HDV taxe 5 %** ; plafond = types d’items distincts, prestige + bonus d’abonnement. P6 = 22 types. CDC §8.4.
- [x] **`/rshop` mono-item**. CDC §8.6.
- [x] **PC** selon prestige. `/ec` 54 slots dès P3, QoL ou staff (EC virtuel persisté). CDC §8.7.
- [x] **Daily 1 000 sans bonus payant**. CDC §8.8.
- [x] **Spawners formule 8 s, T8 = 1 mob/s**. CDC §9.3.
- [x] **Caisses** : plus de vies / runes ; Statio-Lytras très rare en Cadeau du Roi ; Couronnes dès l'Épique ; clés jamais P2W. CDC §9.4, shop Items custom.
- [x] **Items Vie, Rune** hors gameplay (give/giveaway/caisses refusés). Statio-Lytras de retour : consommable 15 min, shop et Cadeau du Roi. CDC §9.1.
- [x] **Passe d’équilibrage** S1 : daily 1 000, plafonds shop 15k–300k selon prestige, spawners T1 250k / 1,25M / 5M, siège 250k / 300k / 750k / Cœur 200k, quêtes et collections sans vies, QoL et pass 250 Couronnes. Annexe : `docs/ANNEXE_EQUILIBRAGE_S1.md`. Recalibrage après mesures live = lot 11. CDC §8.2, §19.

## 6. Guerre / siège

- [x] **Respawn infini** ; commandes de vies inactives (`lives.gameplay-enabled: false`). Code vies conservé. CDC §10.3, §22.6.
- [x] **Combat tag** ; déco = mort + drop, plus de perte de vie. CDC §10.1.
- [x] **Loot** selon le lieu (tueur en warzone / siège ; drop PvE protégé 5 min ; keep inventory hub/combattant). CDC §10.2.
- [x] **Guerre mutuelle joueurs** ; coût 25 000 à l'acceptation ; staff `/r warend`. CDC §10.4.
- [x] **Casus belli** Nouveau / 5 kills, restitution ou guerre. CDC §10.5.
- [x] **Fenêtre 18h–22h Paris** ; PvP de claim en guerre seulement dans la fenêtre ; casse à la main interdite. CDC §10.6.
- [x] **Kit de siège + Cœur + brèche 15 min** (`/shop siege`). CDC §10.7, §10.8.
- [x] **Wanted** chasseurs + pings ; Serial Killer retiré. `/wanted join|leave|staff`. CDC §10.11, §15.5.

## 7. Classements / saisons

- [x] **`/top` 4 boards royaume** + kills/argent joueur en secondaire. CDC §11.1.
- [x] **Build = grille staff + votes ≤ 5 %**. CDC §11.1.
- [x] **Saison 3 mois** ; `/day`, `/saison`. CDC §11.2.
- [x] **Soft reset** : archive mondes + snapshot SQL ; Cantox/prestige/HDV reset ; cosmétiques et Couronnes conservés. Régénération des mondes = ops. CDC §11.3.
- [x] **Site branché** sur ces boards (suite du lot 1). `/classements` lit les scores S1. CDC §16.2.

## 8. Events / mini-jeux

- [x] **Moteur mini-jeux** (planning, join, spectate, leave, keep inventory, Cantalame interdite, anti-AFK). CDC §12.2.
- [x] **Mini-jeux du soir** 20h30–22h30 (mer/ven/dim + `/events start`). CDC §12.3.
- [x] **Tournois week-end** (samedi/dimanche 15h + `/events start <type> tournoi`). CDC §12.4.
- [x] **Events aléatoires** vocabulaire Royaume — messages Event Royaume ; plus de récompense pouvoir affichée. CDC §12.5.
- [x] **KOTH = event seulement** + bossbar. Plus de farm permanente. CDC §12.6.
- [x] **Quêtes mensuelles** + saisonnières. CDC §13.1.
- [x] **Pass cosmétique** piste Couronnes (`/pass premium`, 250 Couronnes), zéro avantage de jeu. CDC §13.5.

## 9. Mod client / resource pack

- [x] **Resource pack unique**, envoyé, non obligatoire (plugin déjà). Sources S1 dans `Cantale-ResourcePack-full/` : description S1, format 97.1, plus de glyphes de vies. Zip SHA-1 `3de371b22fcd9af4c6a568c3e6cfeb1c4f131ed0`. URL/SHA-1 live = ops. CDC §3.4.
- [x] **Mod Fabric 26.3 optionnel** — carte, minimap, HUD combat / territoire sans vies, claims renforcés, `/r spawn`. Jar `ClientMod/build/libs/cantale-client-1.0.0.jar`. CDC §3.5, §16.3.
- [x] **Bedrock : pas de minimap Fabric** ; `/r map` + messages claim. CDC §3.3, §3.5.
- [x] **Minimaps tierces toujours bloquées**. CDC §2.5, §3.5.
- [x] **Réviser `ClientMod/CAHIER_DES_CHARGES.md`**. CDC §3.5.

## 10. Discord / staff / anti-cheat

Le VPS exécute **JDA dans le service autonome** `cantale-discord-bot`. Les sources de `fr.cantale.plugin.discord` sont partagées avec le plugin Paper. Éviter deux connexions JDA concurrentes pour la même guilde. Le serveur Minecraft a son propre déploiement.

Déjà fait côté textes Discord joueur (identité) : welcome S1 sans vies, footer statut, `/profile` sans vies, tickets plus nommés PASDIC, libellés « royaume ». `/fleaderboard` et daily boards utilisent les 4 tableaux S1.

### Amélioration des bots S1

- [x] [Diagnostic et plan des bots](PLAN_BOTS_S1.md) avec [recette FAQ](RECETTE_FAQ_S1.md). Les cases historiques ci-dessous décrivent les fonctionnalités livrées. Leur efficacité en bêta reste à mesurer.
- [x] Lots 0 à 2 en local, catalogue révisé, moteur commun, recherche privée sur les deux plateformes et premiers contrôles Discord. Détail et résultats dans la [TODO principale](../TODO.md).
- [x] Lots 5 à 8 développés et testés localement. Guide, avis privés, reprise des rôles et panneaux, suivi du support, modération et automatisations persistantes. 127 tests réussis, dont 15 scénarios de transactions sur SQLite et MySQL.
- [x] [Lot 9](RECETTE_BOTS_LOT_9.md) en local. Comparaison des moteurs, 135 tests, restauration SQL, essais du processus autonome avec et sans Redis. Panneau de modération privé et rappel de bump administrable.
- [x] Service autonome déployé sur le VPS. 41 commandes vérifiées en guilde, 66 fiches et trois panneaux enregistrés. `/rappel-bump`, `/bot-etat` et `/modconfig` disponibles. Le déploiement Paper reste distinct.
- [ ] Faire valider les sujets par le staff sur des questions inédites, exécuter la [recette des lots 5 à 8](RECETTE_BOTS_LOTS_5_8.md) avec Paper et Discord et compléter les contrôles de mise en service du lot 9.

### 10.1 Bot Discord — identité et commandes

- [x] **Vocabulaire Royaume dans tout le bot** — welcome, footer, profil, tickets, `/fleaderboard`, daily board, reasons de rôles, `/help` `/aide`. « Faction » reste un nom de table / salon technique (`lb-factions`, `mc-factions`). `/givevie` encore enregistré, réponse S1. CDC §1.3, §16.1.
- [x] **`/givevie` Discord inactif** — la commande reste enregistrée, réponse S1 : respawn libre. CDC §10.3, §17.
- [x] **`/fleaderboard` / daily boards** — 4 tableaux S1 (PvP, Build, Économie, Events). CDC §11.1, §16.1.
- [x] **Rôles Discord de royaume** — création / rename / dissolve : reasons « Royaume Minecraft créé / dissous / renommé ». CDC §16.1.
- [x] **Annonces de guerre Discord** — vocabulaire Royaume ; claims vulnérables seulement 18h–22h. CDC §10.6, §16.1.
- [x] **Ticket d’or boutique** — `/boutique ticket` + motif Discord « Ticket d'or boutique Couronnes ». CDC §8.9.3, §16.1.
- [x] **Aide Discord `/help` `/aide`** — commandes S1 Minecraft + Discord, vocabulaire Royaume. CDC §16.1.

### 10.2 Relais Discord (dépendent du plugin S1)

- [-] **Chat** jeu ↔ Discord ↔ site — déjà là, à retester en bêta après `/rc`. CDC §16.1.
- [x] **Guerres** — déclaration, acceptation, paix, capitulation, warend. CDC §10.4, §10.9, §16.1.
- [x] **Casus belli** — ouverture, restitution, acceptation, expiration, `/waradmin approve|deny`. CDC §10.5, §16.1.
- [x] **Wanted** — pose de prime, prise, alertes chasseurs. CDC §10.11, §16.1.
- [x] **Events** — annonce mini-jeux, tournois, KOTH d’event, VoteParty. CDC §9.5, §12, §16.1.
- [x] **Sanctions en jeu** — bans, kicks, unbans, mutes et unmutes (vanilla, console, `/moderation`, site admin, anti-cheat) relayés vers mod-logs, sans double message `/moderation`. Pas de `/warn` en jeu : Discord `/warn` reste Discord uniquement. CDC §15.2, §16.1.
- [x] **Saison** — ouverture, snapshot, soft reset. CDC §11.2, §11.3.

### 10.3 Liaison `/link` Java + Bedrock

- [x] **`/link` `/unlink` Bedrock** — UUID Floodgate, préfixe, même flux Discord, rôle Joueur. CDC §3.3, §16.1.
- [x] **Site `/connexion`** — même flux `/link` Java / Bedrock ; UUID Floodgate reconnu ; skins Geyser. CDC §3.3, §16.2.
- [x] **Rôle Joueur Discord** après link Bedrock, comme Java.

### 10.4 Plugin Minecraft — messages, commandes, staff

- [x] **`messages_fr.yml` / `messages_en.yml`** — Royaume, claim renforcé, `/r`. Clés `faction.*` conservées. Aide `/r revive` masquée tant que `lives.gameplay-enabled` est false. CDC §2.4, §20.1.
- [x] **`plugin.yml` descriptions** — `/r` principal, `/f` alias ; `/rc` `/rw` ; claim renforcé ; plus de PASDIC nommé. CDC §2.4.
- [x] **FAQ in-game `faq.yml`** — identité S1. CDC §5.4, §20.7.
- [x] **`config.yml` commentaires S1** — clés techniques conservées (`factions.*`, `pasdic.*`). Gameplay claim renforcé = lot 4.
- [x] **Commandes vies Discord + jeu inactives** — `/givevie`, `/dropvie`, `/addlife`, `/removelife`, `/listemorts`, `/r revive`. CDC §10.3, §22.6.
- [x] **Exemption fly claim** — `/fly` P6 / QoL / admin dans ses claims ; `GrimBridge` ignore fly/flight/simulation si `allowFlight`. Jar Grim live = ops. CDC §15.1.
- [x] **`/waradmin`, `/jury`, `/combattant`**. CDC §15.3, §15.4.
- [x] **`/r` `/rc` `/rw` `/mondes` `/guide` `/faq` `/prestige` `/sell` `/boutique` `/rshop`** livrés. Discord `/help` et `/aide` listent ces commandes en vocabulaire Royaume.

### 10.5 Acceptation bot

- [x] Aucun texte Discord / FAQ joueur : trois vies, La Liste, deathban, hardcore, PASDIC, Bedrock non supporté. Les anciens mots restent des déclencheurs FAQ vers le respawn libre. CDC §20.1, §20.7.
- [ ] Relais casus belli + VoteParty visibles sur Discord en bêta. CDC §16.1.

## 11. Ouverture

- [ ] **Recette CDC §20** complète (identité, mondes, royaumes, éco, guerre, events, staff).
- [x] **Paiement fermé** pour l’ouverture. Checkout refusé lors de la recette locale.
- [-] **§21** — voir les valeurs existantes dans [l’audit](AUDIT_S1_2026-12-30.md). Valider l’équilibrage et le calendrier après la bêta.
- [x] **Sauvegarde de recette** — mondes, plugins et 71 tables MySQL restaurés et comparés.
- [ ] **Préproduction** — valider la sauvegarde réelle, les extensions, les accès réseau, les votes externes et les relais Discord.
- [ ] **Bêta fermée + passe d’éco**. CDC §19.
- [x] **Aucun fichier dépôt supprimé pendant la recette**. CDC §20.7.
- [-] **Annonce S1** rédigée dans l’audit. Publication en attente de la décision d’ouverture.
