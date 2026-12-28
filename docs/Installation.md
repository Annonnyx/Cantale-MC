Installation

Prérequis Saison 1 :
- Serveur **Paper 26.3** (build 278 stable)
- **Java 25**
- MySQL (recommandé) ou SQLite (fallback de développement)
- Maven pour compiler
- ViaVersion + ViaBackwards
- Geyser + Floodgate (Bedrock)
- GrimAC (anti-triche)
- Client Fabric optionnel : `ClientMod/` (`./gradlew build`, Java 25, Minecraft 26.3)

Build local :

```bash
mvn test
mvn -DskipTests package
```

Le jar produit est `target/cantale-plugin-1.0.0-SNAPSHOT.jar`.

Déploiement :
- Copier le jar dans `plugins/` du serveur Paper 26.3.
- Poser ViaVersion, ViaBackwards, Geyser-Spigot, Floodgate, GrimAC (builds 26.3).
- Laisser le plugin générer `config.yml` / `faq.yml`, ou copier ceux du dépôt.
- Secrets : variables d’environnement `CANTALE_DB_*`, `CANTALE_REDIS_*`, `CANTALE_DISCORD_TOKEN`, etc.
- Redémarrer le serveur.

Notes :
- Un jar `api-version: 26.3` ne se charge pas sur Paper 1.21.11.
- Si `plugins/CantalePlugin/faq.yml` date de l’ancien serveur, le plugin copie `faq.yml.pre-s1` puis installe la FAQ S1.
- `lives.gameplay-enabled` absent dans un `config.yml` live = respawn libre.
- MySQL : droits SELECT/INSERT/UPDATE/DELETE, accès réseau depuis l’IP du serveur.
