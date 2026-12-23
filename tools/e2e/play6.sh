#!/bin/bash
# play6.sh <version>: Gewinn je Truhe neben Croesus- und Truhen-Menü, Warnung vor dem 60er-Limit. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
menu(){ cmd "/function t:$1" 2; xdotool click 3; sleep 2.5; xdotool mousemove 1200 700; sleep .5; s $2; xdotool key Escape; sleep 1; }
cmd "/gamemode creative"; cmd "/function t:side" 2
menu runmenu p6-croesus; menu chest2 p6-truhe; menu cls p6-andere
cmd "/tabline  Unclaimed chests: 57" 4; s p6-limit
