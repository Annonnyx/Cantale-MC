# Portage Fabric 26.3

Le mod client est dans `ClientMod/`. Build S1 : **Minecraft 26.3**, mappings officiels Mojang (jeu non obfusqué), Loom `1.20-SNAPSHOT`, Gradle wrapper **9.9.4**, Java **25**.

Yarn s’arrête à 1.21.11. Le code utilise les noms 26.3 (`Minecraft`, `GuiGraphicsExtractor`, `Identifier`, `Component`).

## Build

```bash
cd ClientMod
./gradlew build
```

Livrable : `ClientMod/build/libs/cantale-client-1.0.0.jar`.

Prérequis joueur : Fabric Loader **0.20.1+**, Fabric API **0.170.0+26.3**, Java 25. Le jeu reste jouable sans mod. Bedrock n’a pas de minimap Fabric (`/r map` + messages de claim).

## Versions

| Élément | Valeur |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Loom | 1.20-SNAPSHOT |
| Gradle | 9.9.4 |
| Java | 25 |

## Déjà aligné S1

- HUD sans cœurs de vies (combat + territoire).
- Libellés joueur : royaume, claim renforcé, `/r spawn`.
- Protocole `cantale:map` : clé technique `PASDIC` conservée ; affichage « claim renforcé ».
- Carte M, minimap N, beams / HUD waypoints, cosmétiques pass.

Le test en jeu (handshake, M/N, claims) se fait après le boot serveur 26.3.
