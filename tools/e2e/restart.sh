#!/bin/bash
# restart.sh <version> <fabric api> [GUI-Größe]: Client mit demselben run/ neu starten und die Welt aus play.sh direkt öffnen
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
V=$1; export DISPLAY=:7 XDG_RUNTIME_DIR=/tmp/xdg VK_DRIVER_FILES=/usr/share/vulkan/icd.d/lvp_icd.json ALSOFT_DRIVERS=null JAVA_HOME="${JAVA_HOME:?Pfad zu Java 25 setzen}"
W=$(xdotool search --name Minecraft | tail -1); [ -n "$W" ] && xdotool windowclose $W; sleep 8
[ -n "$3" ] && sed -i "s/^guiScale:.*/guiScale:$3/" run/options.txt
L=/tmp/client-$V.log
setsid timeout 900 ./gradlew runClient -Pminecraft_version=$V -Pfabric_api_version=$2 --console=plain --args="--quickPlaySingleplayer \"New World\"" > $L 2>&1 &
for i in $(seq 1 60); do sleep 3; grep -qE "joined the game|BUILD FAILED" $L && break; done; sleep 6
W=$(xdotool search --name Minecraft | tail -1); xdotool windowsize $W 1280 720; xdotool windowmove $W 0 0; sleep 3
