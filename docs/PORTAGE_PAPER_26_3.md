# Portage Paper 26.3

Lot 2. Le plugin compile contre Paper **26.3.build.278-stable** et **Java 25**.

## Cible S1 (CDC §3.1)

| Composant | Cible | État au 27 décembre 2026 |
|---|---|---|
| Serveur | Paper **26.3** stable, build **278** | Artefact Maven `26.3.build.278-stable` |
| Java serveur | **Java 25** | Temurin 25.0.2 ; `pom.xml` `java.version` 25 |
| Plugin | CantalePlugin → 26.3 | **Compilé** : 449 sources, `api-version: '26.3'` |
| Jar | `target/cantale-plugin-1.0.0-SNAPSHOT.jar` | Produit (`mvn -DskipTests package`) |
| Clients plus récents | ViaVersion | Plugin serveur à poser ; softdepend déclaré |
| Clients plus anciens | ViaBackwards | Plugin serveur à poser ; softdepend déclaré |
| Bedrock | Geyser + Floodgate | Aucun jar dans le dépôt ; softdepend déclaré |
| Kick Java &lt; 1.21 | Message clair | `ProtocolGuardListener` lit le protocole Via |
| Anti-triche | GrimAC + module natif | À revalider au boot 26.3 |

Paper 26.4.1 est encore en beta : ce n’est **pas** le runtime S1.

## Compile

```bash
java -version   # 25
mvn test
mvn -DskipTests package
```

Premier compile 26.3 : aucune erreur d’API. Dépréciations restantes (non bloquantes) : `Sound.valueOf`, `MapPalette.matchColor`, `AnvilInventory` repair cost, `TeleportCause.CHORUS_FRUIT`.

Aucun import NMS / CraftBukkit. `Bukkit.getServerConfig()` compile toujours (`VelocityGuardListener`).

## Plugins serveur à poser (hors dépôt)

Le dépôt n’embarque pas les jars Via / Geyser / Floodgate / Grim. Sur le serveur Paper 26.3 :

1. ViaVersion (build compatible 26.3) — obligatoire, y compris pour Bedrock (Geyser émule Java 26.4.1).
2. ViaBackwards — clients 26.0–1.21.11.
3. Geyser-Spigot compatible 26.3 (rename `CraftItemStack.asBukkitMirror`).
4. Floodgate.
5. GrimAC build 26.3.

Sans Via, Paper 26.3 refuse déjà les handshakes trop anciens. Avec Via, un protocole &lt; 767 (Java &lt; 1.21) est kické avec un message clair.

## Inventaire API (inchangé)

- Surface Bukkit : events, entity, command, inventory, `ChatColor`, Adventure, PersistentDataContainer.
- Paper : `ServerConfiguration`, `PlayerArmorChangeEvent`.
- `PlayerLoginEvent` encore utilisé (Velocity + protocole).

## Ops

- Runtime live : passer le serveur à Paper 26.3 + Java 25 avant de charger ce jar (`api-version: 26.3` ne charge pas sur 1.21.11).
- `plugins/CantalePlugin/faq.yml` : au démarrage, si le fichier live n’a pas l’identité S1, copie `faq.yml.pre-s1` puis remplacement par la ressource du jar.
- `config.yml` live : `lives.gameplay-enabled` absent = respawn libre S1.
- Jars **ViaVersion, ViaBackwards, Geyser-Spigot, Floodgate, GrimAC** : hors dépôt, à poser sur le serveur live. Impossible depuis cet environnement.
- Resource pack : sources S1 dans `Cantale-ResourcePack-full/` (description S1, format 97.1, plus de glyphes de vies). URL/SHA-1 live = ops.
- Mod Fabric : **26.3** dans `ClientMod/` (`./gradlew build`, Java 25). HUD S1 sans vies. Détail : [`PORTAGE_FABRIC_26_3.md`](./PORTAGE_FABRIC_26_3.md).
- `quests.yml` live : ajouter `monthly` si le fichier existe déjà (`saveResource` ne fusionne pas).
