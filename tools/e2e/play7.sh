#!/bin/bash
# play7.sh <version>: Statistik-Fenster mit Beispieldaten und danach mit den echten Daten aus play.sh, im selben Client
# 12 s nach t:real: den Key nennt nur der Chat, die Mod bucht ihn erst nach 5 s, gespeichert wird alle 5 s
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
m(){ xdotool mousemove $1 $2; sleep .7; }
cmd "/function t:m7" 1; cmd "/tabline [393] [MVP+] Player_X (Mage XL)" 2.2; cmd "/tabline  Secrets Found: 45" 2.2; cmd "/tabline  Crypts: 5" 2.2; cmd "/tabline Team Deaths: 1" 10; cmd "/function t:real" 12; python3 -I -c "
import json;s=json.load(open('run/config/dungeonprofit/session.json'))
print(s['runLog'][-1]);print(s['chestLog'][-1]);print('Runs',len(s['runLog']),'Kismets',s['kismets'],'Keys',s['keys'])"
cmd "/dgp stats loot" 2; m 640 710; s p7-echt-loot; m 800 176; s p7-echt-truhe; xdotool key Escape; sleep 1
cmd "/dgp stats runs" 2; m 800 176; s p7-echt-runs; xdotool key Escape; sleep 1
cmd "/dgp sim" 4
cmd "/dgp stats loot" 2; m 640 710; s p7-loot; m 340 110; s p7-karte-stunde; m 860 110; s p7-karte-kosten; m 1100 110; s p7-karte-truhen; m 300 200; s p7-drop; m 800 200; s p7-truhe; xdotool click 5; xdotool click 5; sleep .5; s p7-scroll; xdotool key Escape; sleep 1
cmd "/dgp stats runs" 2; m 640 710; s p7-runs; m 100 110; s p7-karte-floor; m 340 110; s p7-karte-klasse; m 200 235; s p7-balken; m 800 200; s p7-run; xdotool key Escape; sleep 1
cmd "/dgp stats sessions" 2; m 640 710; s p7-sessions; m 200 224; xdotool click 1; sleep .7; s p7-session2; xdotool key Escape; sleep 1
# Kästchen: Handle, dazu Shadow Warp, dann „Show all“
cmd "/dgp drops" 2; m 640 710; s p7-drops; m 800 242; s p7-drop-alt; m 588 114; xdotool click 1; m 640 710; s p7-nur-handles; m 1140 114; xdotool click 1; m 640 710; s p7-handles-warps; m 1140 178; xdotool click 1; m 640 710; s p7-wieder-alle; xdotool key Escape; sleep 1
cmd "/dgp stats players" 2; m 200 224; xdotool click 1; m 640 710; s p7-players; xdotool key Escape; sleep 1
cmd "/dgp sim stop" 1
