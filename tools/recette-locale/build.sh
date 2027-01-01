#!/bin/sh
# Usage depuis la racine du dépôt, avec un JDK 25.
set -eu
server=${1:?Dossier Paper}
main=${2:?JAR Cantale}
output=${3:?Dossier de sortie}
src=$(dirname "$0")
classes=$(mktemp -d)
libs=$(find "$server/libraries" -name '*.jar' | paste -sd: -)
javac -proc:none --release 25 -encoding UTF-8 -cp "$main:$libs" -d "$classes" "$src/RecetteCantale.java"
mkdir -p "$output"
jar --create --file "$output/RecetteCantale.jar" -C "$classes" . -C "$src" plugin.yml
