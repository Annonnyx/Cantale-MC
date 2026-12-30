Cantale - Commandes (extrait de plugin.yml)

Format : /commande — usage — permission (si présente)

- /cantale — Affiche les informations du serveur et les commandes utiles
- /guide (aliases /tuto, /aide, /tutoriel) — Tutoriel Saison 1, relançable (`/guide next`, `/guide skip`)
- /faq [question] — Consulter la FAQ. Staff : `/faq reload|preview|add|remove` (cantale.admin)
- /admin — Liste toutes les commandes admin et modérateur — permission : cantale.admin
  - /admin f rename <royaume> <nouveau_nom> — Renommer un royaume (+ tag / Discord)
- /dropvie — Retiré en Saison 1 (respawn libre)
- /givevie <joueur> — Retiré en Saison 1 (respawn libre)
- /addlife <joueur> <nombre> — Retiré en Saison 1 (respawn libre)
- /removelife <joueur> <nombre> — Retiré en Saison 1 (respawn libre)
- /r (aliases /f, /faction, /royaume) — Commandes de royaume
  - /r create <nom> — Créer un royaume (2 joueurs, coût 0)
  - /r rename <nouveau_nom> — Renommer (chef seulement ; alias /r name, /r renommer)
  - /r claim / /r unclaim / /r autoclaim — Gestion des claims (monde Build ; quota = prestige royaume)
  - /r map — Carte interactive des claims. Shift + clic gauche sur un claim de son royaume : démarrer la conversion en claim renforcé.
  - /r claimrenforce [confirm] (aliases : /r renforce, /r reinforce, /r pasdic, /r protect) — Convertir le claim actuel en claim renforcé ou le retirer. Confirmation et paiement banque de royaume.
  - /r raid — Retiré en Saison 1 (plus de raid hors guerre)
  - /r war <royaume> — Déclarer la guerre (Officier+). Mutuel : la 1re déclaration reste « en attente » (15 min) ; à l'acceptation, 25 000 Cantox sont prélevés sur chaque banque. `/r enemy` n'est plus un alias de guerre.
  - /r war restitute | /r war accept-casus — Réponse casus belli (restitution du stuff ou guerre forcée).
  - /r peace <royaume> — Proposer la paix (Officier+). Mutuel : la guerre ne prend fin que si l'autre royaume propose aussi la paix.
  - /r surrender <royaume> — Capituler (Officier+) : fin immédiate de la guerre, annonce publique de défaite et réparations Cantox banque → banque (50 000 par défaut, transfert partiel si banque insuffisante).
  - /r warend <royaumeA> <royaumeB> — Terminer une guerre de force (staff) — permission : cantale.faction.bypass. Log console d'audit.
  - /r ally <royaume> — Proposer une alliance (Officier+). L'alliance n'existe que si l'autre royaume accepte (`/r ally` en retour). Expiration 15 min.
  - /r unally <royaume> (alias /r neutral) — Rompre une alliance.
  - /r secret — Retiré du gameplay S1
  - /r spawn / /r setspawn — Spawn interne de royaume (membres)
  - /r home [nom] / /r sethome <nom> / /r delhome <nom> / /r homes — Homes de royaume (`/rhome`, `/fhome`)
  - /r prestige — Prestige du royaume (claims / homes / warps)
  - /rw / /rw <nom> / /rw create <nom> / /rw delete <nom> (aliases /fw, /fwarp, /fwarps) — Warps de royaume publics (tout le serveur peut TP ; create/delete Officier+)
  - /r warp / /r setwarp / /r delwarp — alias des warps de royaume (même table faction_warps)
  - /r bank — Gestion de la banque de royaume
  - /rshop (alias /fshop) — Coffres-shops de royaume : `/rshop create` en regardant un coffre dans un claim, un seul type d’item, clic = achat x1/x16/x64. Officier+ (`SHOP`). Quota = prestige royaume. `/rshop stock` ou sneak+clic pour réapprovisionner. Retirer le shop ne vide pas le coffre.
  - /r power / /r pouvoir — Retiré : les quotas suivent le prestige
  - /r promote / /r demote — Gestion des grades
  - /r members — Liste des membres
  - /r perms — GUI de permissions par grade (chef). `/r perms <grade>` liste encore la matrice.
  - /rc [message] (alias /fc) — Canal de royaume
  - /r bypass — Active/désactive le bypass admin : ignore toutes les protections de claims (build, conteneurs, spawners, claims renforcés…). Session uniquement, coupé à la déco. Permission cantale.faction.bypass.
- /profile — Affiche le profil du joueur
- /link — Génère un code pour lier son compte Discord (Java et Bedrock Floodgate, UUID distinct)
- /unlink confirm — Délie son propre compte Discord (et ancien lien site s'il reste)
- /linkforce <Pseudo MC> <ID Discord> — Force la liaison Discord ↔ Minecraft (admin) — permission : cantale.admin
- /forceunlink <joueur> — Force la suppression de la liaison Discord d'un joueur (admin) — permission : cantale.admin
- /pay <joueur> <montant> — Payer un joueur
- /balance [joueur] (aliases : /bal, /money) — Afficher le solde Cantox et Couronnes
- /couronnes — Solde Couronnes. Staff : `/couronnes give|take <joueur> <montant>`, `/couronnes qol <joueur> <jours>`. Jamais convertible en Cantox.
- /ah (aliases : /auction, /hdv) — Hôtel des ventes
- /trade <joueur> | /trade accept | /trade decline — Échange sécurisé : demande (60 s, boutons cliquables) → GUI (dépôt d'items, bouton argent avec saisie du montant, confirmation des deux côtés) → compte à rebours 5 s → échange. Annulation = items rendus (même hors ligne).
- /customitem <type> — Donner un item custom (admin) — permission : cantale.admin
- /home [set|delete|del] [nom] — Gérer ses homes personnels : 3 sans grade, 5 Aventurier, 8 VIP, 13 Chèvre (TP : cooldown 30 s, warmup 3 s). Slot extra à P6 via `/shop custom`
- /adminhome check <joueur> | /adminhome tp <joueur> <nom> | /adminhome delete <joueur> <nom> (aliases : ahome, seehome) — Lister / TP vers / supprimer les homes d'un joueur (online/offline) — permission : cantale.moderator (admin inclus)
- /adminec <joueur> (aliases : aec, seeec) — Voir/éditer l'ender chest d'un joueur — permission : cantale.moderator
- /adminpc <joueur> [1|2|3] (aliases : apc, sepc) — Voir/éditer les PC d'un joueur — permission : cantale.moderator
- /warp [nom|set|delete|toggle] — Téléportation aux warps publics (cooldown 30 s, warmup 3 s)
- /rw [nom|create|delete|list] (aliases /fw, /fwarp, /fwarps) — Warps de royaume publics : liste / TP tout le serveur ; create/delete officiers+ dans un claim (quota prestige)
- /spawn — Téléportation au hub (cooldown 30 s, warmup 3 s)
- /mondes [hub|build|ressources|warzone] (aliases /worlds, /monde) — GUI des quatre mondes, ou TP direct
- /rtp — Téléportation aléatoire monde Build ou Ressources (cooldown 5 min + 30 s global, warmup 3 s)
- /moderation <kick|mute|tp|tphere|vanish> — Outils de modération — permission : cantale.moderator
- /vanish — Activer/désactiver le vanish — permission : cantale.moderator
- /modhelp — Aide pour les commandes de modération — permission : cantale.moderator
- /wanted [add|list|join|leave] (aliases : /prime, /primes) — Primes. `/wanted join|leave` : chasseur. Staff : `/wanted staff <joueur> <prix> <raison>`, `/wanted remove`. Pings hors hub / hors claim du royaume cible. Pas de prime en event keep-inventory.
- /pc — Coffre privé virtuel
- /quetes [royaume] (alias /quests ; /quetes fac encore accepté) — Quêtes solo / royaume (jour, semaine, mois, saison)
- /quete reroll <solo|royaume> <daily|weekly|monthly|seasonal> — Régénérer un pool — permission : cantale.admin
- /quete give <joueur> <daily|weekly|monthly|seasonal|rare|epic|mythic|legendary> — Donner une récompense de quête — permission : cantale.admin
- /collections — Collections long terme (paliers)
- /saison [status|snapshot|close|reset] — Infos saison (jour, dates Paris). Staff : snapshot, close/reset (soft reset : Cantox/prestige/HDV reset, Couronnes et cosmétiques conservés)

- /spawner buy <mob> — Acheter un spawner Cantale T1 (250 000 Cantox)
- /spawner give <joueur> <mob> [tier] — Donner un spawner Cantale (paliers 1–8) — permission : cantale.admin
- /crate preview [type] — Aperçu des caisses S1 (plus de vies / runes ; Statio-Lytras très rare en Cadeau du Roi)
- /perm <set|remove|check|list> — Gérer les permissions des joueurs
- /unbanip <ip> — Débannir une IP
- /top [pvp|build|eco|events] [limite] (aliases : leaderboard, lb) — 4 classements de royaume. Staff : `/top grade <royaume> <originalité> <technique> <taille> <finition>`. `/top vote <board> <royaume>` vote d'ambiance plafonné à 5 %.
- /lastdeath [joueur] — Date + coords de la dernière mort (online/offline)
- /optimize [stats|hotspots [n]|governor|mode <auto|normal|degraded|critical>|cleanup|clearall [named]|save|villagers <on|off|remove>|clearlag [secondes]|on|off|reload] — optimisation serveur (gouverneur de perf, diagnostic, clearlag) — permission : cantale.admin
- /ec — Ouvrir l’Ender Chest (27 slots dès P0, 54 dès prestige P3 ou abonnement QoL Couronnes)
- /feed — Restaurer la faim dès prestige P3 (cooldown 10 min, hors combat) ou abonnement QoL
- /pc2 — 2ème coffre privé (prestige P4)
- /pc3 — 3ème coffre privé (prestige P6)
- /rank <set|remove|info> <joueur> [AVENTURIER|VIP|CHEVRE|NONE] — permission : cantale.admin
- /day — Jour de saison + heure Minecraft de l’overworld
- /daily (aliases : /journalier) — Réclame 1 000 Cantox (plus de bonus de grade payant) + prestige
- /prestige — Prestige joueur P0–P6 et prestige de royaume
- /sell <item|hand|all> [quantité|all] — Vendre au shop Cantox (plafonds × prestige)
- /shop siege [tnt-sismique|tnt-thermique|belier|coeur] — Kit de siège Cantox (jamais Couronnes)
- /shop custom (alias `/boutique custom`) — Catégorie Items custom : clés, outils, Cantalame, Statio-Lytras, slots de homes /rw /rshop
- /boutique (alias /store) — Boutique Couronnes (cosmétiques, jamais de Cantox). `/boutique ticket` : ticket d’or Légendaire. `/boutique custom` : items custom.
- /r home|sethome|delhome|homes — Homes de royaume pour tous les membres (`/rhome`, `/fhome`)
- /events [join|spectate|leave|status] — Mini-jeux / tournois / KOTH d’event. Staff : `/events start <arena|parkour|dropper|koth|manhunt|uhc> [tournoi]`, `/events stop`.
- /waradmin <approve|deny|start|stop|window|list> — Arbitrage staff guerres / casus — permission : cantale.moderator
- /jury build <royaume> [originalité] [technique] [taille] [finition] — Notation build — permission : cantale.moderator
- /pass [equip|unequip|premium] — Pass cosmétique. `/pass premium` : piste Couronnes (prix §21, aucun avantage de jeu)
- /rhome [nom] (alias /fhome) — Homes de royaume
- /chunkprotect <add|remove|list> — Patrimoine staff — permission : cantale.admin
- /npc <create|remove|move|action|list> — PNJ du hub — permission : cantale.admin
- /parrain <joueur> — Remercie ton parrain (une seule fois) ; 500 Cantox + 80 prestige chacun — permission : cantale.parrain (défaut true)
- /vote [claim|stats|top|help] — Système de vote
- /web (aliases : website, site) — Obsolète : affiche le lien https://www.cantale.world/connexion (connexion Discord OAuth). Liaison Discord : /link · délier : /unlink confirm
- `/faq` affiche les rubriques, `/faq page 2` les sujets de la deuxième rubrique et `/faq <question>` répond en privé.
- Avec `cantale.admin`, utiliser `/faq preview <id> <expression 1,expression 2> | <réponse>` puis `/faq add` avec les mêmes arguments pour publier. `/faq remove <id>` désactive la fiche. `/faq reload` recharge le fichier local.
- Sur Discord, `/faq question` répond en privé. `/faq-admin` utilise le même catalogue et les mêmes actions.
- `/faq detail <id>` affiche toute la réponse. Les actions « Utile », « Pas résolu » et « Contacter le staff » sont disponibles deux minutes. Le transfert exige une confirmation de l’aperçu. Le staff consulte les compteurs en mémoire avec `/faq stats`.
- Sur Discord, `/ticket close` ferme son propre ticket. Le staff utilise `/ticket setup`, `/ticket prendre`, `/ticket attente` et `/ticket suivi`. Le bouton de réouverture est réservé au staff.
- `/modconfig` ouvre un panneau privé avec les réglages actuels. Les administrateurs et les responsables de modération autorisés peuvent modifier les filtres et les seuils. Les rubriques Services Discord, Salon anti-bot et Rappel de bump sont réservées aux administrateurs.
- `/rappel-bump` indique l’état et le salon. `/rappel-bump actif:False` suspend le rappel. `/rappel-bump actif:True` le réactive. Sélectionner la valeur booléenne proposée par Discord. Le rappel vise Disboard et ne lance jamais le bump à la place du joueur.
- `/bot-etat` affiche aux administrateurs l’état de JDA, les éventuelles capacités manquantes, les services, la révision SQL des réglages et le nombre d’annonces en attente.
- `/infractions utilisateur` affiche en privé les dix dernières mesures connues du bot pour ce membre, avec leur origine et leur résultat.
- /anticheat (alias /ac) — Administration anti-cheat — permission : cantale.admin
  - /ac toggle [check] — Activer/désactiver l'anti-cheat global ou un check (runtime, non persisté)
  - /ac reload — Recharger la config anti-cheat (les toggles runtime sont conservés)
  - /ac info <joueur> — Moteur actif (Grim/fallback), trust, ping, TPS, kicks 24 h, violations session + BDD
  - /ac alerts — Activer/désactiver ses alertes anti-cheat en jeu (par session)
  - /ac clear <joueur> — Réinitialiser violations et trust d'un joueur
- /tag <create|delete|add|remove|list> — Gérer les tags — permission : cantale.moderator
- `/discord public <message>` — Publier dans le salon Discord depuis Minecraft.
- `/discord mp <joueur ou @identifiant> <message>` — Envoyer un MP. Une cible ambiguë bloque l’envoi.
- `/discord reply <référence> <message>` — Répondre en privé pendant dix minutes depuis le bouton reçu en jeu.
- /pasdic set <true|false> — Administration : activer/désactiver un claim renforcé manuellement — permission : cantale.admin

Notes :
- Certaines commandes nécessitent un accès à la base de données (link, unlink, forceunlink, pc2, vote, ranks, tags, etc.). En cas d’indisponibilité DB, elles renvoient un message d’erreur ou sont différées selon l’implémentation.
- Les téléportations (home, warp, spawn, rtp, tpa, /r spawn, /r go, /rw, /events, claims GUI) : cooldown global **30 s** entre deux TP ; **/rtp** attend aussi **5 min** (le plus long des deux). Warmup **3 s** immobile avec préchargement du chunk (annulé si tu bouges ou subis des dégâts). Combat-tag bloque. Exemptés : `cantale.admin` et mode trace `/moderation`. VIP / Chèvre ne sont pas exemptés.
- Mapping rapide des permissions : owner/admin → cantale.admin ; modérateur → cantale.moderator ; joueur standard → permissions de base.

## Systèmes de royaume revus

### Claim renforcé
- Plus de mode Adventure. Un claim renforcé : seuls les membres du royaume peuvent y poser/casser.
- Interdit d’y placer des conteneurs de stockage (coffres, trapped chest, barrel, ender chest, shulkers). Les fours, fumoirs, hauts fourneaux, hoppers, droppers et dispensers restent autorisés.
- Les spawners (Cantale et vanilla) peuvent être posés et fonctionnent dans un claim renforcé par les membres du royaume.
- Conversion : `/r claimrenforce` dans un claim de son royaume → confirmation → paiement via la banque de royaume. Shift + clic gauche sur `/r map` déclenche aussi la commande.
- Les runes de fortification ne peuvent pas être appliquées dans un claim renforcé.

### Mode secret
- Retiré du gameplay Saison 1. `/r secret` répond que la commande est inactive. Le code reste dans le dépôt.

### Raids et guerre
- `/r raid` est retiré en Saison 1 (plus de raid hors guerre).
- `/r war <royaume>` : déclaration mutuelle (expiration 15 min). À l’acceptation, 25 000 Cantox sont prélevés sur chaque banque. Broadcast serveur + Discord.
- PvP et casse de claim en guerre seulement dans la fenêtre 18h–22h (heure de Paris). Casse à la main interdite. Kit de siège : `/shop siege`.
- Casus belli : `/r war restitute` ou `/r war accept-casus`.
- Fin de guerre : `/r peace` mutuel, `/r surrender` (réparations 50 000 Cantox par défaut), ou `/r warend` staff.
- Les claims renforcés restent protégés.

### Claim principal
- Le claim `/r setspawn` (spawn de royaume) n’a plus d’immunité explosion spéciale. Il est traité comme un claim normal.

### Items custom
- Les items custom ne peuvent pas être désenchantés à la table de désenchantement ni modifiés à l’enclume.

### Respawn
- Respawn libre en Saison 1. Combat tag : déconnexion = mort + drop, sans perte de vie.

## Discord
- Bot JDA embarqué dans le plugin. Aide joueur : `/help` ou `/aide` (commandes `/r` `/rc` `/rw` `/mondes` `/guide` `/faq` `/prestige` `/sell` `/boutique` `/rshop` `/link` + commandes Discord).
- `/warn` Discord est Discord uniquement : il n’existe pas de `/warn` en jeu.
- Sanctions en jeu (vanilla `/ban` `/kick` `/pardon`, console, `/moderation`, site admin, anti-cheat) relayées vers le salon mod-logs.

## Anti-cheat (Grim + module natif)

- **Grim AC** (packet-based, compensation ping/TPS native) est le moteur principal : mouvement (Speed, Fly, NoFall, Step, Timer, Jesus, NoSlow…), combat (Reach, KillAura, Aim), rotations, BadPackets. Voir `docs/AntiCheat-Grim-Setup.md` pour l'installation (JARs dans `server-plugins/`).
- Le **module natif** garde la valeur ajoutée Cantale : FastBreak (exemptions outils custom), AutoClicker (seuil haut), AutoArmor/ChestStealer/FastUse (corrigés, GUIs vanilla uniquement).
- Si Grim est absent au démarrage, les checks natifs mouvement/combat/rotation sont **réactivés automatiquement** (fallback — jamais de trou de protection).
- **Trust** : 100 au départ ; violations (Grim + natif) retirent des points (plafond 1 pénalité/tick, 10 pts/min max) ; regen 1 pt/min.
- **Sanctions progressives** : warn (≤ 50) → kick (≤ 25, cooldown 5 min) → trust 0 = alerte staff prioritaire + kick. **Jamais de ban auto** ; tempban auto optionnel uniquement sur récidive (`punishments.ban-auto`, 3 kicks/24 h).
- **Preuves** : chaque violation est loguée en BDD (`anticheat_violations` : source, check, VL, trust, ping, TPS, détails) + alertes Discord #mod-logs.
