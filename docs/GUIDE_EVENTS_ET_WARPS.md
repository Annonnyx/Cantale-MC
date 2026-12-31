# Warps, événements et animations Cantale

Pour choisir les combattants manuellement et protéger les tribunes, suivre le [guide du mode combattant](ARENE_COMBATTANT.md). Les mini-jeux ci-dessous acceptent les inscriptions libres et doivent avoir un départ distinct de la fosse manuelle.

## Organiser un mini-jeu en cinq étapes

1. Place-toi au point d’arrivée, en regardant vers l’arène. Vérifie le sol, le dégagement et les règles PvP du monde.
2. Tape `/events create Colisee 12`. Le point ouvre immédiatement. Les 12 premiers blocs autour du centre forment une zone sans PvP. Pour préparer l’arène hors public, ferme le point avec `/events close Colisee`.
3. Déplace le point avec `/events setspawn Colisee`. Contrôle les coordonnées avec `/events info Colisee` et ouvre avec `/events open Colisee`.
4. Lance `/events start arena tournoi Colisee`. Les joueurs utilisent `/events join` ou `/events spectate`. Le point reste verrouillé pendant cette session. Un joueur qui y va par le warp rejoint aussi la session. Le point sert de réapparition aux participants.
5. Le mini-jeu se termine au chronomètre ou avec `/events stop`. Ferme ensuite le point si nécessaire. Pour retirer définitivement la destination de la base, tape `/events delete Colisee`.

Un événement libre peut rester ouvert sans mini-jeu. Les joueurs le rejoignent avec `/events join Colisee`. La commande `/events leave` s’applique aux sessions de mini-jeu. Les sessions planifiées conservent leur destination habituelle.

## Commandes Minecraft

La gestion en jeu exige le grade Cantale **ADMIN** ou **OWNER**. Les modérateurs jouent et consultent les points ouverts. La console serveur conserve le lancement et l’arrêt de session. Les modifications de destinations se font en jeu.

| Besoin | Commande |
| --- | --- |
| Voir les destinations et cliquer pour partir | `/warp`, `/events` |
| Aller à un point | `/warp Port`, `/warp tp Port`, `/events tp Colisee` |
| Voir emplacement, état et rayon | `/warp info Port` |
| Créer à ta position et orientation | `/warp create Port 24`, `/events create Colisee 12` |
| Déplacer, garder le nom et les réglages | `/warp setspawn Port` |
| Régler la zone sans PvP | `/warp pvp Port 24`, `/events pvp Colisee 12` |
| Retirer la zone sans PvP de ce point | `/warp pvp Port 0` |
| Ouvrir ou fermer | `/warp open Port`, `/warp close Port` |
| Supprimer le point | `/warp delete Port` |
| Jouer, regarder, quitter, consulter | `/events join`, `/events spectate`, `/events leave`, `/events status` |
| Lancer une partie | `/events start <type> [tournoi] [nom]` |

Les actions de gestion existent sous les deux commandes. `/events` limite les opérations aux événements. Les actions cliquables **[Gérer]** proposent les commandes à valider dans le chat. Les anciens raccourcis `/warp set Port`, `/warp set Colisee event` et `/warp toggle Port` restent disponibles. Les noms utilisent 1 à 32 lettres sans accent, chiffres, tirets ou tirets bas. Les six types sont `arena`, `parkour`, `dropper`, `koth`, `manhunt` et `uhc`.

Le rayon de 0 à 512 blocs s’applique à toute hauteur dans le monde du point, bord compris. Le défaut vaut 0, y compris pour les anciens warps. Les attaques entre joueurs sont bloquées si l’un des deux se trouve dans une zone active. Les zones se cumulent. Enlever une zone conserve les restrictions des autres warps, des claims et du monde. Le combat empêche d’entrer dans la zone. La protection de construction conserve son carré de 16 × 16 chunks et dépend aussi de l’ouverture du point. Fermer un point désactive donc ses protections.

## Paris en Cantox

Le pari est un marché manuel entre deux camps nommés. Une équipe, un royaume ou un joueur se représente par un nom court. Aucun lien automatique avec le résultat d’une guerre ou le score d’un mini-jeu. Prévoir un arbitre qui ne mise pas.

1. Un admin ouvre `/events pari creer coupe01 team Loups Lynx 15`. Le dernier nombre fixe la durée des mises en minutes, de 1 à 1 440. Types admis `guerre`, `pvp`, `tournoi` et `team`. Chaque identifiant est à usage unique.
2. Un joueur consulte `/events pari`, puis peut miser une seule fois avec `/events pari miser coupe01 Loups 100`. La mise définitive de 1 à 1 000 Cantox est débitée immédiatement. Le créateur du pari ne peut pas miser.
3. Avant le combat, l’admin tape `/events pari fermer coupe01` et vérifie la fermeture. Le délai bloque également les mises à échéance.
4. Après vérification du résultat, l’arbitre tape `/events pari resultat coupe01 Loups`. En cas de nul ou d’annulation, il utilise `/events pari annuler coupe01`. Ces décisions sont définitives. Fermer un événement ou arrêter une session ne règle pas son pari.
5. `/events pari info coupe01` donne le résultat et le versement personnel, même après reconnexion. La liste affiche les dix premières échéances non réglées. Discord propose `/paris` et `/paris id:coupe01` en lecture seule.

Le pot entier est partagé au prorata des mises gagnantes, avec les unités restantes attribuées aux plus grandes fractions puis départagées par UUID. Sans mise gagnante ou en cas d’annulation, chacun récupère sa mise. Si une écriture échoue, toute la transaction est annulée. Après une réponse incertaine, consulter le statut avant toute nouvelle action.

## Discord et ChatReaction

- `/modstats [jours]` est une réponse privée réservée à la modération. Période glissante de 1 à 30 jours, 7 par défaut. Les actions automatiques et manuelles sont ventilées par résultat. Les mesures du jeu concernent les comptes liés relayés. Les tickets comptent les salons distincts avec activité enregistrée. Le tableau ne contient ni motifs ni conversations. Utiliser `/infractions` pour le détail individuel et `/modconfig` pour les réglages.
- `/quiz` lance un entraînement privé à trois choix sans récompense. Minecraft tire un quiz environ une fois sur quatre dans les créneaux ChatReaction existants. La première bonne réponse dans le chat gagne selon les règles de ChatReaction. Casse et accents sont ignorés.
- `/defis` affiche l’objectif du défi de royaume, le temps restant et les cinq premiers. Actualisation environ toutes les 30 secondes, expiration après 90 secondes sans nouvelles, résultat final visible 24 h ou jusqu’au prochain défi. Paper et le bot doivent partager la base et le même identifiant de serveur Discord.

## Recette sur serveur de test

- Vérifier les droits avec un joueur, un modérateur, un admin et un propriétaire, y compris la complétion et les raccourcis.
- Tester un déplacement ou une fermeture pendant le délai de TP, un monde absent, un redémarrage, la carte et la conservation de l’orientation.
- À deux joueurs, tester la bordure et deux zones superposées, les attaques dans les deux sens, flèches, potions, entrée en combat et retour après décès.
- Tester la session nommée en joueur et spectateur, le retour, le refus de modification pendant la partie, puis la fermeture du point.
- Vérifier le quiz dans un chat modéré, les boutons privés Discord, les classements en direct et le tableau de bord avec et sans permission.
- Vérifier sur des comptes de recette une annulation, un résultat et un versement hors ligne avant d’ouvrir les mises aux joueurs.

## Changelog Discord

Le bot autonome vérifie environ chaque minute les branches publiques du dépôt GitHub Cantale. Son premier démarrage enregistre les pointes des branches sans republier l’historique. Chaque nouveau commit publié sur une branche est annoncé une fois dans **#⟡changelog**, avec un lien, la branche, le titre, le résumé et un aperçu de cinq fichiers au maximum. Une fusion ne réannonce pas les commits déjà traités. Les mentions sont désactivées. Un commit local sans push ou une branche créée puis supprimée entre deux vérifications ne sont pas visibles du bot.

Pour chaque commit, rédiger un titre court, puis un paragraphe décrivant ce qui change pour les joueurs ou le staff. Préciser quand une fonctionnalité nécessite encore une installation sur le serveur. Ces textes sont publics. En l’absence de paragraphe, le bot utilise la liste des fichiers modifiés.

Le service nécessite Git, la lecture HTTPS du dépôt public et les droits Discord de lecture, d’historique, d’envoi et d’intégration dans le salon. La file d’annonces se contrôle via `/modconfig`. Le diagnostic `/bot-etat` indique les envois en attente. Un commit détecté sur plusieurs branches simultanément est annoncé sous la première branche rencontrée par ordre alphabétique.
