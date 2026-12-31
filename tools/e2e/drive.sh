#!/bin/bash
REPO=$(cd "$(dirname "$0")/../.." && pwd); cd "$REPO"
# drive.sh <version> <fabric api>
V=$1; export DISPLAY=:7 XDG_RUNTIME_DIR=/tmp/xdg VK_DRIVER_FILES=/usr/share/vulkan/icd.d/lvp_icd.json ALSOFT_DRIVERS=null JAVA_HOME="${JAVA_HOME:?Pfad zu Java 25 setzen}"
mkdir -p -m 700 /tmp/xdg; pgrep Xvfb >/dev/null || (setsid Xvfb :7 -screen 0 1280x720x24 >/dev/null 2>&1 &); sleep 1
# alten Client schließen, sonst speichert er weiter nach run/config und überschreibt die Daten des neuen
W=$(xdotool search --name Minecraft 2>/dev/null | tail -1); [ -n "$W" ] && xdotool windowclose $W && sleep 8
cd $REPO; [ -d run ] && mv run "run-old-$(date +%s)"; mkdir run
printf 'onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:2\nsimulationDistance:5\nmaxFps:20\njoinedFirstServer:true\nnarrator:0\n' > run/options.txt
./gradlew e2eJar -Pminecraft_version=$V -Pfabric_api_version=$2 -q >/dev/null 2>&1; mkdir -p run/mods; cp "build/e2e/dungeonprofit-$(sed -n s/^version=//p gradle.properties)-e2e.jar" run/mods/e2e.jar
# Der Client lebt bis play16, das sind gut 20 Minuten
setsid timeout 2400 ./gradlew runClient -Pminecraft_version=$V -Pfabric_api_version=$2 --console=plain > /tmp/client-$V.log 2>&1 &
for i in $(seq 1 40); do sleep 4; xdotool search --name "Minecraft" >/dev/null 2>&1 && grep -qE "SoundSystem|Sound engine|BUILD FAILED" /tmp/client-$V.log && break; done; sleep 9
W=$(xdotool search --name Minecraft | tail -1); xdotool windowsize $W 1280 720; xdotool windowmove $W 0 0; sleep 2; import -window root /tmp/$V-title.png
