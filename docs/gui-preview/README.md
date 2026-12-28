# Aperçu des interfaces Cantale (sans Minecraft)

Ouvre le fichier dans le navigateur :

```
docs/gui-preview/index.html
```

Chemin absolu :

```
/Users/Noe/Documents/Cantale/docs/gui-preview/index.html
```

Tu peux aussi servir le dossier :

```
cd docs/gui-preview && python3 -m http.server 8765
```

puis ouvrir `http://127.0.0.1:8765/`.

## Utilisation

- **T** ou **/** : focus console (comme le chat Minecraft).
- Commandes réelles du plugin : `/cantale`, `/f`, `/r`, `/ah`, `/hdv`, `/shop`, `/boutique`, `/pc`, `/ec`, `/quetes`, `/collections`, etc.
- Items custom : `/preview list`, `/preview give CANTALAME`, `/customitem pickantaxe_iron_3x3`, `/i`.
- Liste à gauche : toutes les GUI, recherche, conditions d’ouverture.
- Barre d’état : démo / vide / sans royaume, HUD Fabric, staff. Défaut S1 : pas de GUI vies, pas d’items Vie / Rune.
- Case **Démo reliquats vies / runes (hors S1)** : affiche `LifeUI` et les fiches Vie / Rune, clairement marquées hors gameplay.

Les soldes, membres et annonces AH sont un **état d’aperçu**, pas le serveur live.

Les textures custom viennent de `Cantale-ResourcePack-full/` (copies, le pack n’est pas modifié). Les icônes vanilla sont des PNG 16×16 téléchargés pour l’aperçu.
