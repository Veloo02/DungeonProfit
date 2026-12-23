#!/bin/bash
# play11.sh <version> <fabric api>: alle Wege ins Statistik-Fenster (Taste, Knopf im Inventar, Einstellungen). Nach play.sh, startet den Client selbst neu
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
W=$(xdotool search --name Minecraft | tail -1); [ -n "$W" ] && xdotool windowclose $W && sleep 8 # Optionen werden beim Beenden geschrieben
sed -i '/^key_key.dungeonprofit/d' run/options.txt; printf 'key_key.dungeonprofit.stats:key.keyboard.k\nkey_key.dungeonprofit.menu:key.keyboard.j\n' >> run/options.txt
tools/e2e/restart.sh "$1" "$2" 2
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/p11-$1.png; }
c(){ xdotool mousemove $1 $2; sleep .5; xdotool click 1; sleep 1.5; }
cmd "/function t:chest" 2 # auf die Steinplattform, sonst ertrinkt der Testspieler
cmd "/gamemode survival"; cmd "/dgp sim" 4
xdotool key k; sleep 1.5; s taste; xdotool key Escape; sleep 1
xdotool key j; sleep 1.5; s taste-menue; c 818 364; s einstellungen; xdotool key Escape; sleep 1
xdotool key e; sleep 1.5; c 247 287; s inventar; xdotool key Escape; sleep 1
cmd "/gamemode creative"
