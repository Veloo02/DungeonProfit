#!/bin/bash
# alle.sh "26.3 0.170.0+26.3" "26.2 0.161.2+26.2": ganzer Testablauf je Version, etwa 25 min
cd "$(dirname "$0")/../.." || exit 1
[ $# -gt 0 ] || { sed -n '2p' "$0"; exit 1; }
python3 tools/e2e/gen.py # immer neu: mit einem alten Datapack fehlen Funktionen, dann beweist der Schritt nichts
for p in "$@"; do
	set -- $p
	tools/e2e/drive.sh "$1" "$2"
	tools/e2e/play.sh "$1"
	# Ohne Client käme auch keine Meldung, und „keine Meldung (erwartet: keine Meldung)“ sähe bestanden aus
	for k in 2 3 4 5 6 7 8 12 13 14 15 16; do
		echo "== play$k"; tools/e2e/play$k.sh "$1"
		DISPLAY=:7 xdotool search --name Minecraft >/dev/null 2>&1 || echo "Fehler: Client weg, play$k zählt nicht"
	done
	grep -o "Unknown function.*" "/tmp/client-$1.log" | sort -u # müsste leer sein
	for k in 9 10 11; do echo "== play$k"; tools/e2e/play$k.sh "$1" "$2"; done
	echo "ENDE $1, Fehler im Log: $(grep -c Fehler "/tmp/client-$1.log")"
done
