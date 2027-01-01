# Statistiques Discord de Cantale

La page [Discord](https://www.cantale.world/discord) utilise la session Discord du site. La liaison avec un personnage Minecraft est facultative. Les visiteurs voient les résultats anonymisés. L’annuaire, les avatars, les filtres par membre et le rang personnel sont réservés aux membres actuels du serveur connectés au site.

## Lecture des chiffres

- Les fenêtres couvrent aujourd’hui, 7, 30 ou 90 jours civils, aujourd’hui inclus, à l’heure de Paris. Les compteurs ont démarré le 31 décembre 2026 à 18 h 11, heure de Paris. Aucun historique antérieur n’est reconstitué.
- Le total des membres exclut les bots. L’estimation des comptes en ligne provient de Discord et peut inclure des bots. Le nombre de rôles exclut les intégrations et le rôle de base. La répartition présente les rôles publics attribués. Un membre peut être compté plusieurs fois.
- Le classement des messages compte les envois acceptés par la modération dans les salons texte accessibles au public ou aux membres vérifiés. Les tickets, le compteur, les journaux, les messages privés, les webhooks et les bots sont exclus.
- Le vocal mesure le temps de présence dans les salons vocaux ouverts au public ou aux membres vérifiés, hors AFK. Aucun son ni texte de message ne figure dans les statistiques.
- Le quiz compte les bonnes réponses à `/quiz` et les tentatives. Une réponse incorrecte contribue au dénominateur du taux de réussite. L’assiduité compte chaque jour avec au moins une activité.
- Les ex æquo partagent le même rang. Les filtres et la pagination conservent le rang global. Les comptes sans score pour une catégorie ne sont pas classés.

## Exploitation

Le service JDA autonome collecte les événements. En mode réseau, les relais Paper ne les comptent pas une deuxième fois. `BotStore.initialize` crée les tables lors du démarrage. `DiscordActivity` regroupe les événements, sépare les durées à minuit et reprend les sessions vocales depuis le cache JDA. `ActivityStore` écrit les totaux et l’état du service toutes les 30 secondes dans une même transaction.

La table `discord_activity_daily` conserve une ligne par guilde, date et membre pendant 90 jours. La table `discord_activity_status` contient la date de démarrage, la dernière synchronisation et l’effectif vocal. Les compteurs peuvent perdre la dernière fenêtre non enregistrée en cas d’arrêt brutal du processus. Les périodes hors connexion ne sont pas estimées.

Le site met les compteurs en cache pendant 30 secondes et les membres pendant une minute. La page s’actualise chaque minute lorsqu’elle est visible. Au-delà de 150 secondes sans synchronisation, elle signale l’interruption. Si la liste des membres est inaccessible, le classement reste indisponible.

## Vérifications

Depuis `Site-Cantale/web`, les tests d’agrégation s’exécutent avec `node --test tests/discord-activity.test.mjs` sous Node 24. Les tests de stockage et de changement de jour se trouvent dans `DiscordActivityTest`. Pour vérifier l’activité du service sans consulter les comptes, utiliser les deux requêtes suivantes sur la base partagée.

```sql
SELECT FROM_UNIXTIME(since_ms / 1000), FROM_UNIXTIME(updated_ms / 1000), in_voice
FROM discord_activity_status;

SELECT activity_day, COUNT(*), SUM(messages), SUM(voice_ms), SUM(attempts), SUM(correct)
FROM discord_activity_daily
GROUP BY activity_day ORDER BY activity_day DESC LIMIT 7;
```

Le classement du site filtre les membres partis depuis leur dernière activité. Les sommes brutes en base peuvent donc être supérieures aux totaux affichés.
