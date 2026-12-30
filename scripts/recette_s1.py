#!/usr/bin/env python3
"""Sondes locales de recette S1. Aucun compte, vote ou achat réel."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
import socket
import struct
import time
from urllib.error import HTTPError
from urllib.request import build_opener, HTTPRedirectHandler, Request

HOST = "127.0.0.1"
ROOT = Path(__file__).resolve().parents[1]
PAGES = ("/ /a-propos /wiki /wiki/saison/mondes /wiki/items /items /items/pickantaxe-fer "
         "/boutique /connexion /vote /classements /royaumes /stats /carte /reglement "
         "/api/server/status /api/map/claims /api/shop/checkout /api/admin/status /api/auth/me /api/chat").split()
PAGES += ["/api/leaderboards?metric=" + key for key in
          "votes cantox playtime kills deaths kill_streak chat_reactions".split()]


def check(condition, message):
    if not condition:
        raise RuntimeError(message)


def varint(number):
    data = bytearray()
    while number > 127:
        data.append((number & 127) | 128)
        number >>= 7
    data.append(number)
    return bytes(data)


def read_number(stream):
    result = 0
    for pos in range(5):
        byte = stream.read(1)
        check(byte, "Réponse Java interrompue")
        result |= (byte[0] & 127) << (7 * pos)
        if byte[0] < 128:
            return result
    raise RuntimeError("VarInt trop long")


def java_status(port, version):
    host = HOST.encode()
    packet = b"\x00" + varint(version) + varint(len(host)) + host + struct.pack(">HB", port, 1)
    with socket.create_connection((HOST, port), timeout=5) as conn, conn.makefile("rb") as stream:
        conn.sendall(varint(len(packet)) + packet + b"\x01\x00")
        size = read_number(stream)
        check(0 < size < 1048576 and read_number(stream) == 0, "Réponse de statut Java invalide")
        length = read_number(stream)
        check(0 < length < size, "Longueur de statut Java invalide")
        status = json.loads(stream.read(length))
        reported = status["version"]["protocol"]
        check(reported == version, f"Java {version} annoncé comme {reported}")
        print(f"Statut Java {version} OK")


def bedrock_status(port):
    magic = bytes.fromhex("00ffff00fefefefefdfdfdfd12345678")
    ping = b"\x01" + struct.pack(">Q", int(time.time() * 1000)) + magic + bytes(8)
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as sock:
        sock.settimeout(5)
        sock.connect((HOST, port))
        sock.send(ping)
        data = sock.recv(4096)
        check(data[:1] == b"\x1c" and data[17:33] == magic and data[35:].startswith(b"MCPE;"),
              "Statut Bedrock invalide")
        print("Statut Bedrock RakNet OK")


class LocalOnly(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def web(port, path):
    method = "POST" if path == "/api/shop/checkout" else "GET"
    expected = {"/items": 308, "/api/shop/checkout": 503, "/api/admin/status": 401}.get(path, 200)
    req = Request(f"http://{HOST}:{port}{path}", method=method)
    try:
        response = build_opener(LocalOnly).open(req, timeout=15)
    except HTTPError as error:
        response = error
    with response:
        body = response.read()
        check(response.status == expected and body and b"NEXT_HTTP_ERROR_FALLBACK" not in body,
              f"{path} a répondu {response.status}, attendu {expected}")
        if path == "/items":
            check("/wiki/items" in response.headers.get("location", ""), "Redirection Items incorrecte")
        if path == "/api/server/status":
            check(isinstance(json.loads(body)["online"], int), "Statut Paper absent de MySQL")
        if path.startswith("/api/leaderboards"):
            check(isinstance(json.loads(body)["entries"], list), "Classement illisible")
        if path == "/api/shop/checkout":
            check("Paiement" in json.loads(body)["error"], "Le checkout ne confirme pas sa désactivation")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java", type=int, default=25565)
    parser.add_argument("--bedrock", type=int, default=19132)
    parser.add_argument("--web", type=int, default=3010)
    parser.add_argument("--server", type=Path, help="Dossier Paper pour vérifier le pack et le JAR")
    args = parser.parse_args()
    if args.server:
        props = dict(line.split("=", 1) for line in (args.server / "server.properties").read_text().splitlines()
                     if "=" in line and not line.startswith("#"))
        check(props.get("require-resource-pack") == "false", "Le pack doit rester facultatif")
        check(props.get("resource-pack"), "URL du pack manquante")
        digest = hashlib.sha1((ROOT / "cantale-resourcepack.zip").read_bytes()).hexdigest()
        check(props.get("resource-pack-sha1") == digest, "Le SHA-1 configuré diffère du pack du dépôt")
        jar = "cantale-plugin-1.0.0-SNAPSHOT.jar"
        check((ROOT / "target" / jar).read_bytes() == (args.server / "plugins" / jar).read_bytes(),
              "JAR du banc différent de target")
        print("JAR et empreinte configurée du pack OK")
    for version in (774, 777, 779):
        java_status(args.java, version)
    bedrock_status(args.bedrock)
    with ThreadPoolExecutor(max_workers=10) as pool:
        list(pool.map(lambda path: web(args.web, path), PAGES * 3))
    print(f"{len(PAGES) * 3} requêtes web conformes. Vérifier aussi les journaux et les connexions en jeu.")


if __name__ == "__main__":
    main()
