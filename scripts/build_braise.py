"""Construit le ZIP de recette depuis Braise et les textures S1, sans modifier les sources."""
import argparse
import hashlib
import json
from pathlib import Path
import struct
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "Cantale-ResourcePack-full" / "assets" / "cantale"


def encode(value):
    return (json.dumps(value, ensure_ascii=False, indent=2) + "\n").encode()


def exact_model(data, model_id, name):
    """Le seuil suivant est le float immédiatement supérieur, même pour les objets non Cantale."""
    model = data["model"]
    if model["type"] != "minecraft:range_dispatch":
        model = {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data",
                 "index": 0, "entries": [], "fallback": model}
        data["model"] = model
    if model.get("property") != "minecraft:custom_model_data" or model.get("index", 0) != 0:
        raise ValueError(name)
    bits = struct.unpack(">I", struct.pack(">f", model_id))[0]
    limit = struct.unpack(">f", struct.pack(">I", bits + 1))[0]
    if any(model_id <= e["threshold"] <= limit for e in model["entries"]):
        raise ValueError(f"Seuil déjà utilisé pour {name}")
    model["entries"].extend([
        {"threshold": model_id, "model": {"type": "minecraft:model", "model": "cantale:item/" + name}},
        {"threshold": limit, "model": model["fallback"]},
    ])
    model["entries"].sort(key=lambda entry: entry["threshold"])


def build(source, client, output):
    with ZipFile(source) as base, ZipFile(client) as vanilla:
        version = json.loads(vanilla.read("version.json"))
        fmt = version["pack_version"]
        meta = json.loads(base.read("pack.mcmeta"))["pack"]
        if version["id"] != "26.3" or meta["min_format"] != [fmt["resource_major"], fmt["resource_minor"]]:
            raise ValueError("Le client et le pack doivent correspondre à Java 26.3")
        files = {path: base.read(path) for path in base.namelist() if not path.endswith("/")}
        if len(files) != len(set(base.namelist())) or any(".." in path.split("/") or path.startswith("/") for path in files):
            raise ValueError("Archive source inattendue")
        for texture, name in (("statio_lytras", "statio_lytras"), ("cantox", "cantox_coin")):
            for path in (f"textures/item/{texture}.png", f"models/item/{name}.json"):
                source_path = ROOT / "assets" / "braise" / f"{texture}.png" if path.endswith(".png") else ASSETS / path
                files["assets/cantale/" + path] = source_path.read_bytes()
        files["assets/cantale/textures/item/prestige.png"] = files["pack.png"]
        files["assets/cantale/models/item/prestige.json"] = encode({
            "parent": "minecraft:item/generated", "textures": {"layer0": "cantale:item/prestige"}})
        for material, model_id, name in (("elytra", 22, "statio_lytras"),
                                         ("gold_nugget", 8001, "cantox_coin"),
                                         ("nether_star", 8100, "prestige")):
            path = f"assets/minecraft/items/{material}.json"
            fallback = json.loads(vanilla.read(path))["model"]
            data = json.loads(files.get(path, vanilla.read(path)))
            exact_model(data, model_id, name)
            if data["model"]["fallback"] != fallback:
                raise ValueError(f"Modèle vanilla non préservé pour {material}")
            files[path] = encode(data)
            files[f"assets/cantale/items/{name}.json"] = encode(
                {"model": {"type": "minecraft:model", "model": f"cantale:item/{name}"}})
        for layer in ("humanoid", "humanoid_leggings"):
            if f"assets/cantale/textures/entity/equipment/{layer}/garde.png" not in files:
                raise ValueError("Couche d’armure manquante")
    if output.resolve() in (source.resolve(), client.resolve()):
        raise ValueError("La sortie doit être distincte des sources")
    output.parent.mkdir(exist_ok=True, parents=True)
    with ZipFile(output, "w") as archive:
        for path, data in sorted(files.items()):
            entry = ZipInfo(path, (2026, 12, 31, 0, 0, 0))
            entry.external_attr = 0o100644 << 16
            archive.writestr(entry, data, compress_type=ZIP_DEFLATED, compresslevel=9)
    with ZipFile(output) as archive:
        damaged = archive.testzip()
        if damaged:
            raise ValueError(damaged)
    print(f"{output} · {len(files)} fichiers · SHA-1 {hashlib.sha1(output.read_bytes()).hexdigest()}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("client", type=Path, help="JAR du client Minecraft Java 26.3")
    parser.add_argument("--source", type=Path, default=ROOT / "Cantale-S1-26.3.zip")
    parser.add_argument("--output", type=Path, default=ROOT / "target/recette-braise/Cantale-Braise-26.3-menus.zip")
    args = parser.parse_args()
    build(args.source, args.client, args.output)
