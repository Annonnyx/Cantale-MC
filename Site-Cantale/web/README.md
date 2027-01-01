# Cantale · Site Saison 1

Le dépôt [Annonnyx/Cantale](https://github.com/Annonnyx/Cantale) contient les sources du site. La copie dans `Site-Cantale/web/` du dépôt Minecraft suit les mêmes fichiers lors des livraisons. Les deux dépôts ont des historiques séparés.

## Développement

Utiliser Node.js 22.23 ou 24, installer les dépendances avec `npm ci`, puis lancer `npm run dev`. Reprendre les noms de variables de `.env.example` dans un environnement local privé. Utiliser une base de recette pour les essais. Conserver `SHOP_ENABLED=false`.

## Vérification

```sh
node --test tests/*.test.mjs
npm run build -- --webpack
npm run start -- -H 127.0.0.1 -p 3086
```

Dans un autre terminal du même dossier, lancer les contrôles en lecture seule.

```sh
node scripts/check-release.mjs http://127.0.0.1:3086
```

Le script compare les pages à `.next/BUILD_ID`, vérifie les assets, le plan du site, les protections de l’administration et le statut du jeu. Si le jeu est hors ligne, l’API doit déclarer cet état avec le code HTTP 503. Le test ne connecte aucun joueur et ne déclenche aucun achat.

## Production

Le service systemd `cantale-web` exécute Next.js derrière Nginx. Le minuteur `cantale-web-snapshot.timer` relève les compteurs quotidiens des classements. Sauvegarder séparément la base, le code et la configuration du service. Conserver les secrets hors du dépôt.

Compiler et tester la version candidate dans un répertoire distinct. Conserver la version précédente pour le retour arrière, puis contrôler le domaine avec l’identifiant du build compilé sur le VPS.

```sh
node scripts/check-release.mjs https://www.cantale.world "$BUILD_ID"
```
