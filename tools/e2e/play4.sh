#!/bin/bash
# play4.sh <version>: Sichtbarkeit des Panels. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
grep '"show"' run/config/dungeonprofit/config.json 2>/dev/null | grep -v AFTER_RUNS && echo "ACHTUNG: Show panel steht nicht auf After runs + hub, die Bilder beweisen nichts"
cmd "/function t:side" 2; s sicht1-vor-run
cmd "/function t:start" 3; s sicht2-im-run
xdotool key e; sleep 1.5; s sicht3-inventar-im-run; xdotool key Escape; sleep 1
cmd "/function t:dragons" 2; s sicht7-drachen-im-run
cmd "/function t:end" 5; s sicht4-nach-run # die Ortszeile fehlt weiter
cmd "/function t:hub" 2; s sicht5-hub
cmd "/function t:f7b" 2; cmd "/function t:start" 3; cmd "/function t:hub" 2; s sicht6-verlassen-hub
