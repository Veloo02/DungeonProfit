#!/bin/bash
# play10.sh <version> <fabric api>: Spiel mitten im Run schließen, neu starten, Run beenden. Nach play.sh, startet den Client selbst neu
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7; O=/tmp/e-$V; mkdir -p $O
cmd(){ xdotool key t; sleep .9; xdotool type --delay 25 "$1"; sleep .3; xdotool key Return; sleep ${2:-1}; }
stand(){ python3 -I -c "
import json;s=json.load(open('run/config/dungeonprofit/session.json'))
print('$1',{f:(v['runs'],v['failed']) for f,v in s['floors'].items()},'Laufzeit',round(s['runMs']/1000),'s, Downtime',round(s['downtimeMs']/1000),'s')"; }
cmd "/function t:side" 2; stand vorher; cmd "/function t:start" 8
tools/e2e/restart.sh "$@"
# die Sidebar übersteht den Neustart der Testwelt nicht, auf Hypixel ist sie sofort da
cmd "/function t:side" 3; stand "nach Neustart"; cmd "/function t:end" 4; import -window root $O/p10-ende.png; cmd "/function t:end" 6; stand "nach dem Ende"
