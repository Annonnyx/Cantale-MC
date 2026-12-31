# Organiser un combat devant le public

Le staff choisit les combattants. Le public vient par `/warp arene` et garde son inventaire. Aucun joueur ne s’inscrit de lui-même. Les commandes `/arene` et `/combattant` demandent le grade Cantale ADMIN ou OWNER. La console peut sélectionner une arène et arbitrer une manche. Les positions et la copie du kit nécessitent un administrateur en jeu.

## Préparer le Colisée une seule fois

1. Choisis un monde où le PvP est autorisé par Paper, par exemple la Warzone ou le monde Build. Garde le spawn du monde et les destinations publiques **hors de la fosse**. Dans les gradins, utilise `/warp create arene 24` ou, pour un warp existant, `/warp setspawn arene`.
2. Dans la fosse, place-toi aux deux coins opposés et tape successivement `/arene pos1` et `/arene pos2`. La sélection inclut le bloc des pieds à chaque extrémité. Deux points à la même altitude donnent une hauteur de 12 blocs. Pour une hauteur particulière, choisis un coin bas et le coin haut opposé. Minimum de trois blocs par axe.
3. Tape `/arene create Colisee`. Le Colisée est sélectionné pour toi. Sa zone protégée s’étend par défaut de 16 blocs autour de la fosse sur les trois axes, même entre les manches. Les arènes ne peuvent pas se chevaucher.
4. Si les gradins dépassent cette limite, refais `pos1` et `pos2` autour de **tout** le bâtiment, puis `/arene public Colisee`. Ce volume doit inclure la fosse. Deux points à la même altitude conservent la hauteur de la zone publique précédente.
5. Dans la fosse, place-toi au départ commun et tape `/arene spawn solo`. Pour deux départs opposés, place-toi successivement de chaque côté, face à l’adversaire, puis tape `/arene spawn rouge` et `/arene spawn bleu`. Les équipes sans emplacement dédié utilisent le départ solo. Prévois du sol et deux blocs d’air.
6. Si tu veux un kit, prépare ton inventaire, armure et main secondaire comprises. Tape `/combattant kit save` avant d’inscrire les joueurs. Les caisses et objets spéciaux Cantale sont refusés. Vide les emplacements contenant des objets personnels.
7. Quitte la fosse et vérifie `/arene info Colisee`. Pour une autre session ou un autre arbitre, utilise `/arene list` puis `/arene select Colisee`. La sélection est propre à chaque administrateur.

Les zones, départs et kits persistent en base. Pour retirer une définition vide, utilise `/arene delete Colisee confirmer`. Le warp reste indépendant. Si tu fermes le warp, la protection de l’arène demeure.

## Exemple de 2 contre 2

Les quatre joueurs viennent dans les gradins en survie, hors combat, hors échange et hors mini-jeu. Les tribunes doivent faire partie du volume public déclaré. L’arbitre lance les commandes suivantes.

```text
/arene select Colisee
/combattant team rouge Steve Alex
/combattant team bleu Jade Leo
/combattant friendlyfire off
/combattant kit
/combattant list
/combattant start 10
```

Chaque commande `team` inscrit les joueurs et les place à leur départ. Elle peut aussi réaffecter un groupe déjà inscrit avant le lancement. Sépare les nouvelles inscriptions des changements d’équipe. Les joueurs entrent avec un inventaire vide. La distribution du kit est facultative. Le décompte bloque les déplacements et les dégâts. Le combat commence à zéro.

| Action | Commande |
| --- | --- |
| Duel ou chacun pour soi | `/combattant add Steve Alex` |
| Basculer un joueur en solo ou le retirer | `/combattant Steve` |
| Passer des inscrits en solo | `/combattant team solo Steve Alex` |
| Voir les équipes, la phase et les tirs alliés | `/combattant list` |
| Activer les tirs alliés avant la manche | `/combattant friendlyfire on` |
| Suspendre la manche ou le décompte | `/combattant freeze` |
| Soigner pendant la préparation ou la pause | `/combattant heal` |
| Reprendre après trois secondes | `/combattant start 3` |
| Retirer des joueurs de la manche | `/combattant remove Steve Alex` |
| Arrêter et rendre tous les inventaires | `/combattant clear` |

Le décompte accepte de 0 à 60 secondes et vaut 10 par défaut. Les équipes sont verrouillées dès le premier départ. Les tirs alliés sont désactivés par défaut et se réinitialisent pour la manche suivante. La dernière équipe ou le dernier joueur solo en lice gagne. Une déconnexion compte comme une élimination. L’arbitre peut interrompre une manche sans désigner de vainqueur avec `clear`.

## Ce qui protège les joueurs

- Le PvP exige deux combattants inscrits dans la même fosse, pendant une manche en cours. Les tirs alliés ne changent pas la condition de victoire par équipe. Les protections du warp et des claims restent en vigueur pour le public.
- Le public ne peut ni entrer dans la fosse ni toucher les combattants. Les tirs depuis les gradins, les dégâts d’explosion dans la zone, les nuages de potion et les projectiles de manches précédentes sont filtrés. Les combattants ne peuvent pas emporter le kit en quittant la zone.
- Le mode sauvegarde l’inventaire d’origine dans les données persistantes Paper du joueur. Les commandes ordinaires, le stockage, les échanges, les déplacements hors fosse et les dépôts d’objets sont bloqués. Sur élimination, sortie ou arrêt, le joueur récupère son état et retourne à son emplacement. Une sauvegarde encore présente à la reconnexion déclenche la restauration. Les manches interrompues ne reprennent pas après redémarrage.
- Les duels manuels sont indépendants des mini-jeux `/events join` et des paris. L’arbitre doit fermer les mises avant le départ et valider le résultat séparément.

## Recette Paper à plusieurs comptes

Vérifier sur un serveur de test deux équipes, un modérateur et deux spectateurs, d’abord en Build puis en Warzone. Tester les deux sens des attaques au contact et à l’arc, les potions, les explosions, le passage par véhicule, les limites verticales et le chevauchement de la protection du warp. Suspendre un décompte puis en relancer un autre. Contrôler les inventaires, l’armure, la main secondaire, les effets et l’expérience après une élimination, une déconnexion, une annulation et un redémarrage. Vérifier que le classement, le butin et les sanctions de déconnexion du PvP du monde restent inchangés.
