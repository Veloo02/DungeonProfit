#!/bin/bash
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
# play.sh <version>: Welt anlegen, Datapack laden, Ablauf spielen
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
c(){ xdotool mousemove $1 $2; sleep .4; xdotool click ${3:-1}; sleep ${4:-1.5}; }
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
c 640 295 1 4; c 640 216; c 640 216; s create; c 480 692 1 5; for i in $(seq 1 40); do grep -q "joined the game" /tmp/client-$V.log && break; sleep 2; done; sleep 12
D=$(ls -d $REPO/run/saves/*/ | head -1); mkdir -p "$D/datapacks"; cp -r $REPO/tools/e2e/pack "$D/datapacks/"
cmd "/reload" 3; cmd "/datapack enable \"file/pack\"" 3
cmd "/function t:chest" 3; cmd "/function t:side"; cmd "/function t:cls" 2; xdotool click 3; sleep 2.5; s cls; xdotool key Escape; sleep 1
cmd "/function t:start" 12; s run; cmd "/function t:end" 5; s end; cmd "/function t:end" 5
cmd "/function t:chest" 2; xdotool click 3; sleep 2.5; s chest; xdotool key Escape; sleep 1
cmd "/function t:chestr" 2; xdotool click 3; sleep 2.5; xdotool key Escape; sleep 1
# zweite Truhe desselben Runs, ebenfalls „already rerolled“: darf kein zweites Kismet zählen
cmd "/function t:chest2" 2; xdotool click 3; sleep 2.5; xdotool key Escape; sleep 1
cmd "/function t:buy" 1; cmd "/function t:jackpot" 2; s after; cmd "/gamemode survival" 1; xdotool key e; sleep 1.5; xdotool mousemove 60 235; sleep 1; s inv; xdotool key Escape; sleep 1
cmd "/dgp" 2; s settings; xdotool key Escape; sleep 1; cmd "/dgp dump" 2
# HUD-Editor: ziehen, Pfeiltaste, Rechtsklick
pos(){ python3 -c "import json;c=json.load(open('run/config/dungeonprofit/config.json'));print('$1',c['hudX'],c['hudY'])"; }
ed(){ cmd "/dgp" 2; c 375 422 1 2; }
pos vorher; ed; xdotool mousemove 60 150; sleep .5; xdotool mousedown 1; sleep .4; xdotool mousemove 200 250; sleep .4; xdotool mousemove 460 350; sleep .5; xdotool mouseup 1; sleep .5; s editor; xdotool key Escape; sleep 1; xdotool key Escape; sleep 1; pos gezogen
ed; xdotool key Right; sleep .3; xdotool key Down; sleep .5; xdotool key Escape; sleep 1; xdotool key Escape; sleep 1; pos pfeile
ed; c 470 360 3 1; xdotool key Escape; sleep 1; xdotool key Escape; sleep 1; pos rechtsklick
