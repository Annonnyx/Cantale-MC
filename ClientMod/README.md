# Cantale Braise pour Fabric

Le mod optionnel de Cantale transforme les menus compatibles, affiche la carte et regroupe le suivi de quête, le territoire et le combat dans un HUD réglable. Les clients sans Braise utilisent les menus d’inventaire du serveur. Voir le [guide de recette et de mise en service](../docs/BRAISE_RECETTE.md).

- **Minecraft** : 26.3 · **Java** : 25 · **Loader** : Fabric 0.20.1+ (Fabric API 0.170.0+26.3 requis)
- **Portage** : [`docs/PORTAGE_FABRIC_26_3.md`](../docs/PORTAGE_FABRIC_26_3.md)
- **Licence** : propriétaire — réservé au serveur Cantale.
- **HUD S1** : combat tag + territoire. Aucun cœur de vies.
- **Inventaire GUI / HUD** : [`docs/INTERFACES_GUI.md`](../docs/INTERFACES_GUI.md)

## Fonctionnalités

| Touche | Action |
| ------ | ------ |
| **B** | Ouvrir l’accueil personnalisé. Réactive Braise après le choix permanent des menus classiques. |
| **M** | Carte plein écran : terrain réel top-down (teintes biome + ombrage de relief), **drag** souris pour se déplacer, **molette** pour zoomer (1 → 16 blocs/pixel), centrée sur le joueur à l'ouverture. |
| **N** | Afficher ou masquer la minicarte. Le côté, la hauteur et la taille se règlent depuis l’accueil. Le zoom de la minicarte suit la distance de rendu. |

**Overlays serveur** (quand le serveur exécute le plugin Cantale) :

- **Claims colorés par relation** : vert = ton royaume, bleu = allié, **orange = guerre**,
  rouge = ennemi, **violet = claim renforcé**, gris = autre.
- **Warps** publics (cyan, or pour les warps d'event), **homes** perso (vert),
  **/r spawn** de ton royaume (orange), **flèche du joueur** orientée.
- Mises à jour **en direct** : claim/unclaim, changement de diplomatie, claim renforcé,
  warps/homes créés ou supprimés.

Sur la carte, clique sur un territoire pour lire sa fiche puis sur son en-tête pour la replier. Les touches sont reconfigurables dans *Options → Contrôles → Cantale*. Les anciens profils peuvent conserver une touche différente. Pour récupérer B, M et N, réinitialise ces trois raccourcis dans les contrôles du jeu.

## Menus et préférences

- Ouvre `/cantale`, `/r`, `/r perms`, `/quetes`, `/profile`, `/ah`, `/shop`, `/boutique`, `/events` ou `/top`. Le serveur reste responsable des droits et des transactions. Le bouton **Classique** rend la main au menu d’inventaire déjà ouvert.
- **Réglages** permet de choisir le raccourci de l’accueil, la période de quête et les préférences d’affichage. **Disposition du HUD** permet de déplacer la minicarte, les informations de territoire et les alertes. Les alertes ordinaires de Braise sont différées pendant un combat. Le journal de session conserve les 60 dernières.
- Après accord du serveur, les préférences Braise sont enregistrées dans les données du joueur et copiées dans `config/cantale/braise-v1/`. La version du serveur prime en cas de conflit. Les raccourcis Minecraft, les repères personnels et le journal de session restent locaux.
- Pour récupérer un gain, utilise `/cantale reserve`. Un clic gauche retire ce qui tient dans l’inventaire. Aucun dépôt n’est accepté. L’activation de la visibilité de la fortune dans le profil est commune aux classements publics.

Les interfaces qui n’ont pas d’équivalent Braise gardent leur fonctionnement habituel.

## Build

Prérequis : **JDK 25** installé (le wrapper Gradle télécharge le reste).

```bash
cd ClientMod
sh gradlew build        # Sous Windows, utiliser gradlew.bat build
```

Le jar se trouve dans `build/libs/cantale-client-<version>.jar`.
Le premier build est long (téléchargement du client Minecraft 26.3) ;
les suivants prennent quelques secondes.

## Installation / distribution

1. Le joueur installe **Fabric Loader 0.20.1 ou ultérieur pour Minecraft 26.3** (installateur sur fabricmc.net) ou
   utilise un launcher compatible (Prism, Modrinth App…).
2. Déposer dans le dossier `mods/` :
   - `cantale-client-<version>.jar`
   - **Fabric API** 26.3 (obligatoire — téléchargeable sur Modrinth/CurseForge).
3. Lancer le jeu et rejoindre le serveur : le log client affiche
   `Serveur Cantale détecté (protocole v2) — carte synchronisée.`

Pour une distribution de masse : intégrer le jar + Fabric API dans le **modpack /
launcher** du serveur (Profil Prism exporté, modpack CurseForge/Modrinth, ou
launcher maison). Le pack de ressources du serveur est indépendant du mod.

## Compatibilité

| Situation | Comportement |
| --------- | ------------ |
| Serveur **sans** le plugin Cantale (ou bridge désactivé `map.client-mod.enabled: false`) | La carte affiche **uniquement le terrain** : pas de claims ni marqueurs, aucune erreur. |
| **Sans le mod** (client vanilla) | Le serveur n'envoie rien (le client n'a pas fait le handshake) : rien ne change, `/carte` et `/f map` restent disponibles. |
| Version du protocole plus récente que le mod | Les messages sont ignorés proprement (log debug), la carte reste fonctionnelle. |
| **Geyser / Bedrock** | Les joueurs Bedrock ne peuvent pas installer de mods Java : pas de carte moddée pour eux (ils gardent `/carte` en jeu). Aucun impact serveur. |

## Protocole `cantale:map` v2

À la connexion, le mod émet `HELLO 2`. Le serveur choisit une version commune. Les messages JSON `welcome`, `claims`, `markers` et leurs deltas sont maintenus pour les clients v1. Braise reçoit aussi les données d’accueil, `menu`, `settings`, `notice` et le suivi de quête du HUD. Le canal accepte une inspection ou un réglage validé avec son numéro de révision. Les achats et les retraits utilisent les contrôles d’inventaire ordinaires du serveur.

Exemples des messages de carte envoyés à un ancien client

```jsonl
{"v":1,"type":"welcome","protocol":1,"worlds":[{"name":"world","dim":"overworld"}]}
{"v":1,"type":"claims","world":"world","page":0,"pages":2,"chunks":[{"x":12,"z":-5,"rel":"OWN"}]}
{"v":1,"type":"markers","warps":[{"name":"Spawn","world":"world","x":-67,"y":65,"z":-144,"event":false}],"homes":[]}
{"v":1,"type":"claim_add","world":"world","x":13,"z":-5,"rel":"ALLY"}
{"v":1,"type":"claim_remove","world":"world","x":13,"z":-5}
{"v":1,"type":"claims_reset"}
```

`rel` ∈ `OWN | ALLY | WAR | ENEMY | OTHER | PASDIC`, calculée **pour le joueur
receveur**. Les pages d'un envoi complet sont assemblées côté client avant affichage.

## Structure du code

```
src/main/java/fr/cantale/client/
├── CantaleMod.java                  point d'entrée, touches, tick
├── net/
│   ├── BraiseSession.java           réglages, journal et reconnaissance des menus
│   ├── CantaleMapPayload.java       payload brut du canal cantale:map
│   └── CantaleNetworkHandler.java   handshake + réception + décodage JSON (try/catch)
├── data/
│   └── ServerDataStore.java         stockage thread-safe claims / marqueurs / mondes
├── render/
│   ├── TerrainSampler.java          couleurs top-down du terrain (cache par chunk)
│   └── MapCanvas.java               texture de carte + overlays (claims, marqueurs, joueur)
└── ui/
    ├── BraiseScreen.java            accueil, navigation, cartes et confirmations
    ├── StatusHud.java               combat, territoire, quête et notifications
    ├── MapScreen.java               écran plein format (touche M)
    └── MinimapHud.java              overlay HUD (touche N)
```
