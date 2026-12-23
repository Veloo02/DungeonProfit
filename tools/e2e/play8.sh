#!/bin/bash
# play8.sh <version>: Session zurücksetzen → Datei in sessions/, alte Session im Fenster anklicken. Nach play.sh und play7.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
m(){ xdotool mousemove $1 $2; sleep .7; }
cmd "/dgp reset session" 2; ls -la run/config/dungeonprofit/sessions/
cmd "/function t:start" 4; cmd "/function t:end" 5
cmd "/dgp stats sessions" 3; m 640 710; s p8-sessions; m 200 224; xdotool click 1; sleep 1; s p8-alt; m 247 50; xdotool click 1; m 640 710; s p8-alt-loot; xdotool key Escape; sleep 1
# löschen: erster Klick fragt nach, zweiter löscht
cmd "/dgp stats sessions" 2; m 200 224; xdotool click 1; m 1200 171; xdotool click 1; sleep .5; s p8-frage; sleep .5; xdotool click 1; sleep 1; s p8-geloescht; xdotool key Escape; sleep 1; ls run/config/dungeonprofit/sessions/ | wc -l
python3 -I -c "
import json,glob
for f in sorted(glob.glob('run/config/dungeonprofit/sessions/*.json')):
    s=json.load(open(f)); print(f.split('/')[-1], 'Runs', len(s['runLog']), 'Truhen', len(s['chestLog']))
s=json.load(open('run/config/dungeonprofit/session.json')); print('neu: Runs', len(s['runLog']), 'Truhen', len(s['chestLog']))"
