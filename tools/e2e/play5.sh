#!/bin/bash
# play5.sh <version>: andere Mod blendet alle Chatzeilen aus. Nach play.sh im selben Client; erwartet: 1 Run und 1 Truhe mehr
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O; C=run/config/dungeonprofit
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
z(){ python3 -c "import json;s=json.load(open('$C/session.json'));print('$1','Runs',s['floors']['M7']['runs'],'Truhen',s['chests'])"; }
cmd "/gamemode creative"; cmd "/function t:side" 6; z vorher
cmd "/hidechat"; cmd "/function t:start" 3; cmd "/function t:end" 5; cmd "/function t:croesus" 1
cmd "/function t:chest" 2; xdotool click 3; sleep 2.5; xdotool key Escape; sleep 1; cmd "/function t:buy" 7
import -window root $O/hidechat.png; z nachher; cmd "/hidechat"
