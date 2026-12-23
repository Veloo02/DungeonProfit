#!/bin/bash
# play2.sh <version>: Teil 2, direkt nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
menu(){ cmd "/function t:$1" 2; xdotool click 3; sleep 2.5; [ -n "$2" ] && s $2; xdotool key Escape; sleep 1; }
cmd "/gamemode creative" 1; cmd "/clear" 1
menu croesus; menu chest2 chest2; cmd "/function t:buy2" 1; s vor-womp; cmd "/function t:womp" 2; s key
# Neuer Run auf neuem Server, dann Abbruch in den Hub
cmd "/function t:f7b" 2; cmd "/function t:start" 6; cmd "/function t:hub" 3; s verlassen
# Run auf M5, scheitert laut Endblock mit D
cmd "/function t:m5" 2; cmd "/function t:start" 5; cmd "/function t:fail" 4; s fail
cmd "/dgp dump" 2; cmd "/gamemode survival" 1; xdotool key e; sleep 1.5; xdotool mousemove 60 235; sleep 1; s inv2; xdotool key Escape
sleep 2; cat run/config/dungeonprofit/session.json 2>/dev/null || ls -R run/config/dungeonprofit
