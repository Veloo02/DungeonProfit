#!/bin/bash
# play13.sh <version>: Klick auf eigene Flächen mit Item am Mauszeiger, Truhen-Fenster ziehen, Größe, zurücksetzen. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; L=/tmp/client-$V.log; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
c(){ xdotool mousemove $1 $2; sleep .5; xdotool click ${3:-1}; sleep .7; }
s(){ import -window root $O/p13-$1.png; }
where(){ cmd "/function t:where" 1; echo "$1: $(grep -oE "ITEM (NOCH DA|WEGGEWORFEN)" $L | tail -1)"; }
spot(){ python3 -I -c "import json;c=json.load(open('run/config/dungeonprofit/config.json'));print('$1',c.get('chestX'),c.get('chestY'),c.get('chestScale'))"; }
cmd "/function t:side" 2; cmd "/function t:chest" 2; cmd "/gamemode survival"
# Diamant im Inventar nehmen, damit zweimal auf den Titel des Panels klicken (zu und wieder auf)
cmd "/function t:gift" 1; xdotool key e; sleep 1.5; c 496 494; c 70 127; s inventar; c 70 127; xdotool key Escape; sleep 1.5; where Inventar
# dasselbe im Truhenmenü auf dem Truhen-Fenster, dabei ziehen
cmd "/function t:gift" 1; cmd "/function t:runmenu" 2; spot vorher; xdotool click 3; sleep 2.5; s auto
c 496 548; xdotool mousemove 860 155; sleep .4; s hover; xdotool mousedown 1; sleep .3; xdotool mousemove 600 300; sleep .3; xdotool mousemove 90 420; sleep .4; xdotool mouseup 1; sleep .6; s gezogen; spot gezogen
for i in 1 2 3; do xdotool click 4; sleep .2; done; sleep .5; s gross; xdotool key Escape; sleep 1.5; spot groesser; where Truhe
# anderes Menü: gleicher Abstand zur Bildschirmmitte
cmd "/function t:chest2" 2; xdotool click 3; sleep 2.5; s andere-truhe; c 90 420 3; s zurueck; xdotool key Escape; sleep 1.5; spot rechtsklick
cmd "/gamemode creative"
