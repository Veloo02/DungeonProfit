#!/bin/bash
# beide.sh: gegen Minecraft 26.2 und 26.3 bauen und testen, Klassen vergleichen, bei Gleichheit die Jar nach download/ legen.
# Braucht JAVA_HOME (Java 25), unzip und diff. Welche Fabric API zu welcher Version gehört, steht nur hier.
cd "$(dirname "$0")/.." || exit 1
: "${JAVA_HOME:?Pfad zu Java 25 setzen}"
V=$(sed -n 's/^version=//p' gradle.properties); T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
for p in "26.2 0.161.2+26.2" "26.3 0.170.0+26.3"; do
	set -- $p
	echo "== Minecraft $1"
	./gradlew build "-Pminecraft_version=$1" "-Pfabric_api_version=$2" --console=plain > "$T/$1.log" 2>&1 || { grep -E "FAILED|error:|What went wrong" -A5 "$T/$1.log" | head -40; exit 1; }
	mkdir "$T/$1"; cp "build/libs/dungeonprofit-$V.jar" "$T/$1.jar"; (cd "$T/$1" && unzip -qo "../$1.jar")
done
# nur META-INF/MANIFEST.MF darf abweichen (dort steht die Version, gegen die gebaut wurde)
if D=$(diff -r -x MANIFEST.MF "$T/26.2" "$T/26.3"); then
	mkdir -p download; cp "$T/26.3.jar" "download/dungeonprofit-$V.jar"
	echo "Gleiche Klassen, Jar liegt in download/dungeonprofit-$V.jar"
else
	echo "UNTERSCHIEDE zwischen 26.2 und 26.3, eine gemeinsame Jar geht so nicht:"; echo "$D"; exit 1
fi
