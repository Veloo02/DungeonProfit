#!/bin/bash
# play3.sh <version>: Tab-Liste (Test-Mod), Profilwechsel, kleine Bildschirme. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O; C=run/config/dungeonprofit
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/$1.png; }
cls(){ python3 -c "import json,sys;d=json.load(open(sys.argv[1]));print(sys.argv[2],{k:round(v/1e6,2) for k,v in d['xp'].items()})" "$1" "$2"; }
cmd "/gamemode creative"; cmd "/function t:side"
cmd "/tabline  Profile: Mango" 4; grep '"profile"' $C/config.json; ls $C/profiles; cls "$C/profiles/Mango/classes.json" Mango
cmd "/tabline &e Unclaimed chests: &c52" 4; cmd "/gamemode survival"; xdotool key e; sleep 1.5; xdotool mousemove 60 235; sleep 1; s tab-unclaimed; xdotool key Escape; sleep 1
# anderes Profil: Klassen müssen leer sein, danach zurück und wieder da
cmd "/tabline Profile: Zucchini" 4; s tab-profil2; cls "$C/profiles/Zucchini/classes.json" Zucchini
cmd "/tabline [300] &b[MVP&c+&b] {me} &r(&dTank XLV&r)" 4; cmd "/dgp dump" 2; f=$(ls -t $C/dumps/* | head -1); sed -n '/== Classes/,/== XP/p' "$f" | head -14
cmd "/tabline Profile: Mango" 4; cls "$C/profiles/Mango/classes.json" Mango; s tab-zurueck
# Datei mit null-Feldern: Panel muss nach dem Neuladen des Profils weiter erscheinen
echo "{\"xp\":null,\"exact\":null}" > $C/profiles/Zucchini/classes.json; cmd "/tabline Profile: Zucchini" 4; s tab-null; cmd "/tabline Profile: Mango" 3
# vermutetes Tab-Widget „Dungeons:“: Healer muss auf 43,5 stehen (124,56 Mio. XP), die anderen Klassen bleiben
cmd "/tabline  Healer 43: 50.0%" 4; cmd "/dgp reset session" 1; cls "$C/profiles/Mango/classes.json" "Tab-Fortschritt"
