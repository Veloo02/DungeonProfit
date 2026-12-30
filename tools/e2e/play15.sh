#!/bin/bash
# play15.sh <version>: Drop-Wand mit echten Daten: Run-Nummer aus Mort › Catacombs Profile, Truhe eines älteren Runs über Croesus. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; L=/tmp/client-$V.log; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
c(){ xdotool mousemove $1 $2; sleep .5; xdotool click ${3:-1}; sleep .7; }
m(){ xdotool mousemove $1 $2; sleep .7; }
s(){ import -window root $O/p15-$1.png; }
esc(){ xdotool key Escape; sleep 1; }
open(){ cmd "/function t:$1" 2; xdotool click 3; sleep 2.5; }
run(){ cmd "/function t:side"; cmd "/function t:start" 3; cmd "/function t:end" 6; cmd "/function t:hub" 2; }
cmd "/gamemode creative"; cmd "/tabline Profile: Mango" 3
# ohne Zahl von Hypixel: Nummern ab dem ersten Run mit Mod, oben ein Hinweis, wo es sie gibt
cmd "/dgp drops" 2; m 640 710; s ohne-zahl; m 400 112; s hinweis; esc
open profile; s profil; esc; s gemeldet
sleep 15 # die längste Pause: hierhin gehören die Runs, die unten fehlen
run; run; sleep 8
# zweiter Eintrag = vorletzter Run. Doppelklick: beim zweiten Mal hängt der Kopf schon am Mauszeiger, der erste Klick muss weiter gelten
open overview; c 568 226; s croesus; c 568 226; esc
open runmenu; esc; open chest; esc; cmd "/function t:buy" 12
python3 -I -c "
import json;s=json.load(open('run/config/dungeonprofit/session.json'));r=[x for x in s['runLog'] if x['ok']];c=s['chestLog'][-1]
print('Nummern:',[x.get('no',0) for x in r][-3:],'| Truhe gehört zum vorletzten Run:',c['run']==r[-2]['at'])"
cmd "/dgp drops" 2; m 640 710; s wand; m 270 260; s karte; m 772 114; xdotool click 1; m 640 710; s nur-implosion; m 772 114; xdotool click 1; esc
# Hypixel zählt zwei Runs mehr, als die Mod gesehen hat: der neueste Drop rückt von 1,338 auf 1,340
open profile2; esc; s nachgelesen; sleep 6; cmd "/dgp drops" 2; m 640 710; s nachgerueckt; esc
python3 -I -c "
import json;r=json.load(open('run/config/dungeonprofit/profiles/Mango/records.json'))
print('Blicke auf Hypixels Zahl:',[(x['total'],x['total']-x['counted'] if x['counted']>=0 else 0) for x in r['readings'] if x['floor']=='M7'],'| M7 jetzt',r['completions']['M7'])"
cmd "/dgp runs M7 1234" 1; cmd "/dgp runs X9 5" 1; s befehl; cmd "/dgp drops" 2; m 640 710; s neue-zahl; esc
# zweites Profil mit eigener Zählung: sein Run bekommt die 50, die Nummern des ersten Profils bleiben
cmd "/tabline Profile: Zucchini" 4; cmd "/dgp runs M7 49" 1; run; sleep 8; cmd "/dgp drops" 2; m 640 710; s profil2; esc; cmd "/tabline Profile: Mango" 4
python3 -I -c "
import json;r=[x for x in json.load(open('run/config/dungeonprofit/session.json'))['runLog'] if x['ok']]
print('Zwei Profile:',[(x['profile'],x.get('no',0)) for x in r][-2:])"
cmd "/dgp drops" 2; m 640 710; s zwei-profile; esc
# vierter Eintrag: ein M7 von gestern, den die Mod nicht sah. Kein neuer Drop: Er steht ganz unten, ohne Nummer
open overview; c 640 226; esc; open runmenu; esc; open chest; esc; cmd "/function t:buy" 12
python3 -I -c "
import json,time;c=json.load(open('run/config/dungeonprofit/session.json'))['chestLog'][-1]
print('Run ohne Mod, spätestens vor Stunden (erwartet 23.9):',round((time.time()-c['run']/1000)/3600,1) if c['run'] else 'unbekannt')"
cmd "/dgp drops" 2; m 640 710; s ohne-mod; esc
