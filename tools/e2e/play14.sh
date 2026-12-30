#!/bin/bash
# play14.sh <version>: Downtime vor dem ersten Run, „Show panel“ im laufenden Run, XP-Events aus dem Chat, fertige Klasse gespielt. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
s(){ import -window root $O/p14-$1.png; }
c(){ xdotool mousemove $1 $2; sleep .5; xdotool click ${3:-1}; sleep .7; }
dt(){ cmd "/dgp dump" 1.5; python3 -I -c "
import glob,os,re;t=open(max(glob.glob('run/config/dungeonprofit/dumps/*'),key=os.path.getmtime)).read()
print('$1',*re.findall(r'\"(?:runMs|downtimeMs)\": \d+',t)[:2],*re.findall(r'\"show\": \"\w+\"',t)[:1],*re.findall(r'^bonus=.*',t,re.M))"; }
# noch kein Run in dieser Session: im Hub muss die Downtime laufen
cmd "/gamemode creative"; cmd "/function t:side"; cmd "/function t:hub"; cmd "/dgp reset session"; cmd "/function t:queue" 5; s downtime; dt "vor dem ersten Run:"
# im Run: erst ausgeblendet, nach einem Klick auf „Show panel“ da, nach zwei weiteren wieder wie vorher
cmd "/function t:side"; cmd "/function t:start" 3; s run-aus; cmd "/dgp" 1.5; c 462 310; s einstellungen; xdotool key Escape; sleep 1; s run-an; dt "im Run:"
cmd "/dgp" 1.5; c 462 310; c 462 310; xdotool key Escape; sleep 1
# Event: Marke neben dem Titel, RTCA ohne, Hover mit Event
cmd "/function t:event"; cmd "/function t:end_event" 4; dt "Event:"; cmd "/gamemode survival"; xdotool key e; sleep 1.5; xdotool mousemove 60 257; sleep 1; s event; xdotool key Escape; sleep 1
xdotool key e; sleep 1.5; xdotool mousemove 60 157; sleep 1; s zeit; xdotool key Escape; sleep 1
# nächstes Betreten mit anderer Ansage: gilt sofort. Mage ist schon 50 (Tab-Zeile wie im Hub, play12.sh hat sie auf 49 gesetzt): Die Zeile nennt die Klasse, zu der man wechseln sollte
cmd "/function t:anniversary"; cmd "/tabline Mage 50: MAX"; cmd "/function t:pick_mage" 2; xdotool key e; sleep 1.5; xdotool mousemove 60 257; sleep 1; s wechsel; xdotool key Escape; sleep 1; dt "Anniversary:"
python3 tools/dump_check.py "$(ls -t run/config/dungeonprofit/dumps/* | head -1)" | sed -n '/## Panel/,/^$/p' | grep -E "RTCA|Switch|XP per run|est\.|With|Mage"; cmd "/tabline Profile: Mango"; cmd "/function t:pick_healer"; cmd "/gamemode creative"
