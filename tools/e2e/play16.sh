#!/bin/bash
# play16.sh <version>: Score-Meldung 285, 290, 295 mit Karte in Slot 9, Tab-Liste und Sidebar. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; L=/tmp/client-$V.log; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 15 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
c(){ xdotool mousemove $1 $2; sleep .5; xdotool click 1; sleep .7; }
s(){ import -window root $O/p16-$1.png; }
n(){ grep -c "MELDUNG" $L; }
# d <Name> <Zustand> [erwartet]: Zustand setzen, bis zu 6 s auf eine Meldung warten, Bild machen, sagen was kam
d(){ local a=$(n); cmd "/dungeon $2" 0; for i in $(seq 30); do [ $(n) -gt $a ] && break; sleep .2; done; sleep .2; s $1
	local m=$(grep -oE "MELDUNG .*" $L | tail -n +$((a+1)) | head -1 | cut -c9-); echo "$1: ${m:-keine Meldung} (erwartet: ${3:-keine Meldung})"; }
switch(){ cmd "/dgp" 1.5; c 818 350; s schalter-$1; xdotool key Escape; sleep 1; }
# ein neuer Run beginnt wie auf Hypixel mit leerer Tab-Liste, nicht mit den Zahlen vom letzten
run(){ cmd "/dungeon 0 0 0 0.0 0 - ???-,???-,???-" .5; cmd "/function t:start"; }
A="trap,yellow,blood"
cmd "/gamemode creative"; cmd "/function t:side"; cmd "/function t:mates"; cmd "/dungeonmap"
# Paul gibt hier 10 Punkte dazu, Mimic 2 stehen nur in der Sidebar: ohne beide käme keine der Meldungen
run; d anfang "28 53 10 20.0 1 blood ???-,???-,???-"
d puzzle "94 246 34 60.0 5 $A Ice Fill-,Quiz+,Higher Or Lower+" "285 Ice Fill left"
sleep 4; d splus "97 263 35 60.0 5 $A Ice Fill+,Quiz+,Higher Or Lower+"; cmd "/function t:end" 3
# zweiter Run: Trap, danach nur noch Secrets; dabei Healer-Alarm, dann steht die Score-Meldung darunter
run; d trap "94 250 34 45.0 5 yellow,blood Ice Fill+,Quiz+,Higher Or Lower+" "290 Trap left"
sleep 4; a=$(n); cmd "/dungeon 97 257 35 45.0 5 $A Ice Fill+,Quiz+,Higher Or Lower+" 0; cmd "/function t:hp_low0" 0; for i in $(seq 25); do [ $(n) -gt $a ] && break; sleep .2; done; sleep .5; s secrets
echo "secrets: $(grep -oE "MELDUNG .*" $L | tail -n +$((a+1)) | head -1 | cut -c9-) (erwartet: 295 Only secrets left)"; cmd "/function t:hp_ok"; cmd "/function t:end" 3
# dritter Run: Karten-Item fehlt im Slot, das Bild kommt trotzdem; Boss beginnt: Meldung sofort weg
run; cmd "/dungeonmap"; d gelb "94 250 34 45.0 5 trap,blood Ice Fill+,Quiz+,Higher Or Lower+" "290 Yellow left"
xdotool key t; sleep .3; xdotool type --delay 5 "/function t:m7_3"; xdotool key Return; sleep .6; echo "Boss: $(grep -oE "MELDUNG .*" $L | tail -1 | cut -c9-) (erwartet: weg)"; s boss
cmd "/schedule clear t:m7_4"; cmd "/function t:end" 3; cmd "/dungeonmap"
# ausgeschaltet
switch aus; run; d aus "94 250 34 45.0 5 yellow,blood Ice Fill+,Quiz+,Higher Or Lower+"; switch an; cmd "/dgp dump" 1.5
python3 -I -c "
import glob,os,re;t=open(max(glob.glob('run/config/dungeonprofit/dumps/*'),key=os.path.getmtime),encoding='utf-8').read()
print(re.search(r'== Score ==\n(.*?)\n\n== Map ==\n(.*?)\n(.{0,150})',t,re.S).group(0))"
cmd "/function t:end" 3; cmd "/dungeonmap"; cmd "/tabline Profile: Mango" 2
