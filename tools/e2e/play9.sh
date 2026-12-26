#!/bin/bash
# play9.sh <version> <fabric api>: kaputte Session-Dateien dürfen das Spiel nicht beenden. Startet den Client selbst neu, braucht die Welt aus play.sh
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O run/config/dungeonprofit/sessions
echo '{"startedMs":1797000000000,"runs":null,"runLog":[null,{"at":1797000300000,"floor":"M7","ms":280000,"ok":true,"rank":null,"party":null,"splits":null}],"chestLog":[{"at":1797000400000,"floor":null,"type":null,"drops":[{"name":null,"amount":1,"coins":5}]}],"floors":{"M7":{"runs":1}}}' > run/config/dungeonprofit/sessions/2026-12-11_kaputt.json
echo 'kein json {{{' > run/config/dungeonprofit/sessions/2026-12-10_muell.json
tools/e2e/restart.sh "$@"
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
# Rechtsklick auf „Show“: direkt auf „All time“
cmd "/dgp stats runs" 2; xdotool mousemove 1130 51; sleep .5; xdotool click 3; sleep 1; s p9-runs; xdotool key Escape; sleep 1
for t in loot sessions drops players; do cmd "/dgp stats $t" 2; s p9-$t; xdotool key Escape; sleep 1; done
grep -c "Fehler im Statistik-Fenster" /tmp/client-$V.log; pgrep -f dli.config >/dev/null && echo "Spiel läuft noch"
