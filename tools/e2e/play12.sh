#!/bin/bash
# play12.sh <version>: Healer-Alarm. Zählt die Ambossschläge: ohne Ult 0, mit bereiter Ult 5 je Meldung. Nach play.sh im selben Client
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; L=/tmp/client-$V.log; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
n=0; last=$(grep -c "TON block.anvil.land" $L)
# low <erwartet> <Name>: Leben fällt weiter, Bild nach 0,4 s, Schläge der nächsten 2 s zählen
low(){ cmd "/function t:hp_low$n" .4; import -window root $O/p12-$2.png; sleep 1.6; n=$((n+1)); now=$(grep -c "TON block.anvil.land" $L); echo "$2: $((now-last)) Schläge, erwartet $1"; last=$now; }
cmd "/gamemode creative"; cmd "/function t:side"; cmd "/function t:mates"
cmd "/tabparty Healer N/A" 2.5; low 0 ohne-ult
cmd "/tabparty Healer Ready" 2.5; low 5 tab-bereit
cmd "/function t:ult_used"; low 0 benutzt
cmd "/function t:ult_ready"; low 5 chat-bereit
cmd "/function t:hp_dead" 2; now=$(grep -c "TON block.anvil.land" $L); echo "tot: $((now-last)) Schläge, erwartet 0"
cmd "/tabparty DEAD Ready" 2.5; low 0 selbst-tot
cmd "/tabparty Mage Ready" 2.5; low 0 kein-healer
cmd "/function t:hp_ok"; cmd "/tabparty Healer Ready" 2.5; cmd "/function t:hub" 1; low 0 im-hub
cmd "/function t:side"; cmd "/function t:mates"; cmd "/tabparty Healer Ready" 2.5; low 5 wieder
