"""Construit le service autonome avec le transport Redis et l'amorce du VPS S1."""
from hashlib import sha256
from pathlib import Path
import argparse
import subprocess
import zipfile

BASE_SHA256 = "4d9810783a16c1ae6c6d38970f9da92f4655b19be195eb1126e70f7cd4f80d54"
ROOT = Path(__file__).resolve().parents[1]
PLUGIN = ROOT / "src/main/java/fr/cantale/plugin"


def build(base, output):
    if sha256(base.read_bytes()).hexdigest() != BASE_SHA256:
        raise ValueError("Le JAR de référence ne correspond pas au transport Cantale S1 validé.")
    output.mkdir(parents=True, exist_ok=False)
    classes = output / "classes"
    classes.mkdir()
    sources = [f for f in (PLUGIN / "discord").rglob("*.java") if f.stem not in {
        "PaperDiscordHost", "DiscordConfig", "DiscordRelay", "SupabaseSync", "WantedTrackerTask"}]
    sources.append(PLUGIN / "events/Quiz.java")
    sources.extend((PLUGIN / "chatbot/faq").glob("*.java"))
    sources.extend(PLUGIN / "database" / (name + ".java") for name in (
        "SqlTransaction", "DailyClaimRepository", "DiscordPaymentRepository",
        "PlayerBalanceRepository", "DiscordLinkRepository", "EventBets"))
    subprocess.run(["javac", "--release", "25", "-encoding", "UTF-8", "-proc:none",
                    "-cp", str(base), "-d", str(classes), *map(str, sorted(sources))], check=True)

    jar = output / "cantale-discord-bot.jar"
    replacements = {f.relative_to(classes).as_posix(): f for f in classes.rglob("*.class")}
    replacements["faq.yml"] = ROOT / "src/main/resources/faq.yml"
    families = {path[:-6] for path in replacements if path.endswith(".class")}
    with zipfile.ZipFile(base) as original, zipfile.ZipFile(jar, "x", zipfile.ZIP_DEFLATED) as result:
        for info in original.infolist():
            name = info.filename
            if name in replacements or name.split("$", 1)[0] in families:
                continue
            result.writestr(info, original.read(name))
        for name, file in sorted(replacements.items()):
            result.write(file, name)
    with zipfile.ZipFile(jar) as archive:
        if archive.testzip() or len(archive.namelist()) != len(set(archive.namelist())):
            raise ValueError("Archive invalide")
    print(sha256(jar.read_bytes()).hexdigest(), jar)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base", type=Path, help="JAR autonome S1 d'origine sauvegardé")
    parser.add_argument("output", type=Path, help="Nouveau dossier de compilation")
    args = parser.parse_args()
    build(args.base, args.output)
