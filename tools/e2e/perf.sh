#!/bin/bash
# perf.sh <version> <fabric api>: Was kostet die Mod je Bild und je Tick? Nach play.sh; startet den Client selbst neu.
# Ausgabe: Zeit und neuer Speicher je Aufruf. Mit vielen Runs messen: Session-Datei vorher nach run/config/dungeonprofit/sessions/ legen.
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; L=/tmp/client-$V.log; mkdir -p $O
tools/e2e/restart.sh "$1" "$2" 2
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
# auf die Messung mit diesem Namen warten, Bild machen, Menü schließen
w(){ for i in $(seq 1 40); do grep -q "PERF fertig: .*$1" $L && break; sleep .5; done; grep -q "PERF fertig: .*$1" $L || echo "keine Messung: $1"; import -window root $O/perf-${2:-$1}.png; [ "$1" = ohne ] || xdotool key Escape; sleep 1; }
cmd "/gamemode creative"; cmd "/function t:side" 2; cmd "/function t:chest" 2
# „Show“ auf „All time“ stellen, bleibt beim nächsten Öffnen erhalten
cmd "/dgp stats runs" 3; xdotool mousemove 1130 51; sleep .5; xdotool click 3; sleep 1; xdotool key Escape; sleep 1
cmd "/perf" 0; w ohne
for m in chest2:Obsidian runmenu:Master cls:Dungeoneering; do cmd "/function t:${m%:*}" 2; xdotool click 3; xdotool mousemove 1200 700; w ${m#*:}; done
cmd "/gamemode survival" 1; xdotool key e; sleep .5; xdotool mousemove 60 235; w Crafting; cmd "/gamemode creative"
for t in Loot Runs Sessions Drops Players; do cmd "/dgp stats ${t,}" 0; w "Statistik $t" $t; done
grep -o "PERF .*" $L | grep -v fertig | cut -c6- | tee $O/perf.txt
