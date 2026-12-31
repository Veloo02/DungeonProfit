#!/bin/bash
# play16.sh <version>: Score-Meldung ab 285, 290, 295 mit Karte in Slot 9, Tab-Liste, Sidebar und Party-Chat. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; L=/tmp/client-$V.log; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 15 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
c(){ xdotool mousemove $1 $2; sleep .5; xdotool click 1; sleep .7; }
s(){ import -window root $O/p16-$1.png; }
n(){ grep -c "MELDUNG" $L; }
all(){ grep -oE "(MELDUNG|JETZT|WEG) .*" $L; }
# w <alte Zahl>: bis zu 4 s auf die nächste Meldung warten; e <Name> <alte Zahl> [erwartet]: Bild machen, sagen was kam und wie schnell
w(){ for i in $(seq 20); do [ $(n) -gt $1 ] && break; sleep .2; done; }
e(){ sleep .2; s $1; local m=$(grep -oE "MELDUNG .*" $L | tail -n +$(($2+1)) | head -1 | cut -c9-); echo "$1: ${m:-keine Meldung} (erwartet: ${3:-keine Meldung})"; }
# d <Name> <Zustand> [erwartet]
d(){ local a=$(n); cmd "/dungeon $2" 0; w $a; e $1 $a "$3"; }
switch(){ cmd "/dgp" 1.5; c 818 350; s schalter-$1; xdotool key Escape; sleep 1; }
# ein neuer Run beginnt wie auf Hypixel mit leerer Tab-Liste, nicht mit den Zahlen vom letzten; dann ist Blood fertig und erst danach der Rest
run(){ cmd "/dungeon 0 0 0 0.0 0 - ???-,???-,???-" .5; cmd "/function t:start"; cmd "/dungeon 28 53 10 20.0 1 blood ???-,???-,???-" 1.3; }
end(){ cmd "/function t:end" 3; }
A="trap,yellow,blood"; P="Ice Fill+,Quiz+,Higher Or Lower+"
cmd "/gamemode creative"; cmd "/function t:side"; cmd "/function t:mates"; cmd "/dungeonmap"
# Paul gibt hier 10 Punkte dazu, Mimic 2 stehen nur in der Sidebar: ohne beide käme keine der Meldungen
a=$(n); run; e anfang $a
d puzzle "94 246 34 60.0 5 $A Ice Fill-,Quiz+,Higher Or Lower+" "286 Ice Fill left"
sleep 4; d splus "97 263 35 60.0 5 $A $P"; end
# Trap, danach nur noch Secrets; dabei Healer-Alarm, dann steht die Score-Meldung darunter
run; d trap "94 250 34 45.0 5 yellow,blood $P" "290 Trap left"
sleep 4; a=$(n); cmd "/dungeon 97 257 35 45.0 5 $A $P" 0; cmd "/function t:hp_low0" 0; w $a; sleep .3; e secrets $a "295 Only secrets left"; cmd "/function t:hp_ok"; end
run; d raum "94 250 34 45.0 5 $A $P" "290 1 room left"; end
# für 295 fehlen nur noch die 2 vom Mimic: Die Ansage im Party-Chat reicht, die Sidebar steht noch
run; d ohne "97 255 35 45.0 5 $A $P"; a=$(n); cmd '/tellraw @a "Party > [MVP+] Ben: Mimic Killed!"' 0; w $a; e mimic $a "295 Only secrets left"; end
# danach jede Sekunde mehr Secrets, die Sidebar steht noch: Zahl läuft mit und ist bei 300 sofort weg
Q="$A Quiz+,Boulder+,Blaze+"; run; d vorher "97 255 35 40.0 5 $Q"
a=$(all | wc -l); cmd "/dungeon 97 255 35 45.0 5 $Q ; 97 255 35 52.5 5 $Q ; 97 255 35 60.0 5 $Q" 1.6; s laeuft; sleep 2
echo "läuft mit: $(all | tail -n +$((a+1)) | tr '\n' '|') (erwartet: 295, 298, dann WEG)"; end
# Karten-Item fehlt im Slot, das Bild kommt trotzdem; Boss beginnt: Meldung sofort weg
run; cmd "/dungeonmap"; d gelb "94 250 34 45.0 5 trap,blood $P" "290 Yellow left"
xdotool key t; sleep .3; xdotool type --delay 5 "/function t:m7_3"; xdotool key Return; sleep .6; echo "Boss: $(all | tail -1) (erwartet: WEG)"; s boss
cmd "/schedule clear t:m7_4"; end; cmd "/dungeonmap"
# ausgeschaltet
switch aus; run; d aus "94 250 34 45.0 5 yellow,blood $P"; switch an; cmd "/dgp dump" 1.5
python3 -I -c "
import glob,os,re;t=open(max(glob.glob('run/config/dungeonprofit/dumps/*'),key=os.path.getmtime),encoding='utf-8').read()
print(re.search(r'== Score ==\n(.*?)\n\n== Map ==\n(.*?)\n(.{0,150})',t,re.S).group(0))"
end; cmd "/dungeonmap"; cmd "/tabline Profile: Mango" 2
