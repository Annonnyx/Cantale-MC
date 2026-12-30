# Bots S1 — recette des lots 5 à 8

Le 30 décembre 2026, la compilation Maven hors ligne sous Java 25 a réussi dans une copie isolée. Les 127 tests passent avec SQLite puis avec MySQL isolé pour les 15 scénarios de [transactions](../src/test/java/fr/cantale/plugin/database/BotTransactionTest.java). Le JAR est lisible et ses fichiers `faq.yml` et `plugin.yml` correspondent aux sources. Les tests de concurrence utilisent deux appels simultanés. Les contrôles ci-dessous restent à faire avec Paper et Discord.

## Préparer la bêta

1. Utiliser une guilde de test, deux comptes joueurs, un modérateur et une copie protégée de la base. Relever les identifiants des panneaux, les commandes déjà présentes, les rôles et les dérogations de salons. Conserver le JAR précédent et un instantané de la base. Aucun secret dans le compte rendu.
2. Laisser finir les concours ouverts avec l'ancienne version. Leurs participants étaient conservés en mémoire. Éviter la coexistence des deux versions sur la même base pendant les remises.
3. Vérifier la création des tables `bot_state`, `bot_history`, `bot_unlink`, `bot_draw`, `bot_participant`, `bot_prize`, `bot_outbox` et de l'index `bot_subject_time`. Redémarrer avec les mêmes données. Contrôler les lignes existantes de `pending_rewards` et `legendary_tickets`.
4. Comparer les fiches installées à la FAQ livrée. Le démarrage préserve le fichier local. Relever les capacités détectées pour `GUILD_MEMBERS` et `MESSAGE_CONTENT` et les erreurs de guilde, de salon ou de hiérarchie. Vérifier séparément la connexion, la présence des commandes et le fonctionnement des services.

## Scénarios à exécuter

| Lot | Manipulation | Résultat attendu |
|---|---|---|
| 5 | Sur Java puis Bedrock, chercher connexion, liaison, royaume, vente et support depuis les rubriques. Saisir les commandes sans clic, ouvrir le détail et rejouer le guide. | Deux choix au plus depuis la rubrique adaptée. Réponse privée et progression préservée. Aucun message dans le chat de royaume. |
| 5 | Comparer avec `/faq question` sur Discord. Refuser les MP, essayer le bouton d'autrui, changer de canal, attendre deux minutes puis relancer. Tester un webhook et un message relayé. | Aucun repli public. Une relance au plus. Seul l'auteur peut confirmer l'aperçu dans le canal d'origine avant expiration. Aucune boucle automatique. |
| 6 | Démarrer deux fois, reconnecter JDA, tester avec et sans accès au contenu. Simuler une arrivée, un rôle inaccessible, une déliaison suivie d'une nouvelle liaison, une création et une dissolution de royaume. | Commandes tierces préservées, un panneau par usage et aucune tâche ou attribution en double. Accueil après attribution effective. FAQ locale disponible hors connexion. |
| 7 | Double-cliquer sur la création, essayer avec un tiers, prendre en charge, mettre en attente, fermer comme auteur puis rouvrir comme staff. Recommencer avec un sujet web, un recrutement et un partenariat. | Un seul salon privé. Les actions réservées au staff restent refusées au joueur. Le suivi survit au redémarrage sans copier la conversation. |
| 7 | Tester le ticket d'or et le gain légendaire avec un membre hors cache et un salon inaccessible. Puis avertir sur Discord, redémarrer et consulter `/infractions`. | Aucune publication vers les annonces. Le ticket légendaire reste en attente avant accès confirmé. Sanctions de jeu et actions Discord distinctes. Les répétitions observées ne déclenchent aucune nouvelle sanction. |
| 8 | Partager la base entre deux nœuds. Couper Discord avant puis après un tirage, reconnecter un gagnant déjà lié, puis lier un autre gagnant après publication. Tester un inventaire plein. | Tirage inchangé, même message de résultat, une inscription par participant et un reçu par lot. Vérifier le solde, le grade ou l'objet réellement reçu. |
| 8 | Déclencher guerre, casus belli, wanted, VoteParty, saison, sanction et maintenance. Couper le réseau, refuser la lecture de l'historique et rétablir les droits. | Contrôler chaque destination et les traces d'échec. Pas de sanction dans un salon public, de vieux chat rejoué ni de renvoi aveugle après remise incertaine. |
| 8 | Reprendre le compteur et le rappel de bump sur deux nœuds. Vérifier les classements à 18 h de Paris aux deux changements d'heure. Comparer le temps de tick sans abonné puis en charge identique avec abonnés. | Un seul avancement par message et une réservation par échéance. Aucune collecte de statut sans abonné. Consigner médiane et 95e percentile avant et après. |

## Diagnostiquer une reprise

Requêtes de lecture réservées au staff habilité, à exécuter sur la base de test après stabilisation des tâches.

```sql
SELECT id, reward_type, claimed FROM pending_rewards WHERE claimed = 2;
SELECT message_id, attempts, published FROM bot_draw WHERE published = 0 AND result_json IS NOT NULL;
SELECT message_id, COUNT(*) AS en_attente FROM bot_prize WHERE recipient IS NULL GROUP BY message_id;
SELECT kind, attempts, uncertain, expires_ms, COUNT(*) AS restant
FROM bot_outbox WHERE delivered = 0 GROUP BY kind, attempts, uncertain, expires_ms;
```

- **Remises** — `claimed=0` signifie disponible, `1` traité et `2` réservé. Les Cantox et les grades sont traités dans la transaction SQL. Un arrêt entre la remise physique et sa confirmation peut laisser un objet en état 2. Suspendre les remises concernées, vérifier les journaux, l'inventaire et les coffres. Confirmer la livraison seulement si elle est établie. Ne rouvrir le lot qu'après preuve de non-remise. En cas de doute, conserver la réservation et transmettre son numéro au staff.
- **Concours** — un destinataire absent peut attendre sa liaison. Après huit tentatives de publication, vérifier les droits et le message d'origine. Conserver le résultat enregistré et les reçus. Ne jamais refaire le tirage pour réparer une annonce.
- **Notifications** — la file SQL traite au plus huit entrées par passage, avec six tentatives au maximum. Une prime wanted expire après cinq minutes, les autres notifications de cette file après douze heures. En cas d'incertitude, rechercher le marqueur du pied de message dans le salon. Si les 100 derniers messages ne couvrent plus l'envoi, vérifier manuellement. Le chat, les MP et les demandes directes au staff restent hors de cette file.

En cas de retour arrière, arrêter les nœuds de test et rapprocher les remises avec le dernier instantané avant toute restauration. Conserver les preuves de livraison et les résultats des tirages. Reporter les écarts et les mesures dans la [TODO principale](../TODO.md) avant la décision de mise en service du [lot 9](PLAN_BOTS_S1.md).
