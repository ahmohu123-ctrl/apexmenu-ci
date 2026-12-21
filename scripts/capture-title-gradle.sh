#!/bin/bash
# Captures the client's title screen through Loom's runClient.
#
#   bash scripts/capture-title-gradle.sh <project-dir> <label> <guiScale> [w] [h]
#
# The 26.x trees are assembled by hand from Mojang's metadata, but 1.21.11 is an
# obfuscated release and has no such path: its launch comes from Loom. This uses
# the same runClient the verify job uses, waits for the mod to say it opened the
# title screen, and presses F2 - no coordinates, no clicking.
set -uo pipefail
PROJ="${1:?project dir}"
LABEL="${2:?label}"
SCALE="${3:-1}"
W="${4:-1920}"
H="${5:-1080}"
cd "$PROJ"
export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
LOG="/tmp/client-$LABEL.log"

mkdir -p shots run
seed="version:3955
guiScale:$SCALE
overrideWidth:$W
overrideHeight:$H
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
narrator:0"
for d in run runs/client run-client; do
  mkdir -p "$d"
  printf '%s\n' "$seed" > "$d/options.txt"
done

Xvfb :99 -screen 0 "${W}x${H}x24" > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
: > "$LOG"
gradle --no-daemon runClient > "$LOG" 2>&1 &
CPID=$!
trap 'kill $CPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

WIN=""
for i in $(seq 1 150); do
  WIN=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
  [ -n "$WIN" ] && break
  sleep 2
done
if [ -z "$WIN" ]; then
  echo "::error::$LABEL: no Minecraft window appeared"
  tail -60 "$LOG" || true
  exit 1
fi
echo "window=$WIN"

OK=0
for i in $(seq 1 600); do
  if grep -qa "\[apex-screen\] title screen opened" "$LOG"; then OK=1; break; fi
  if grep -qa "Game crashed" "$LOG"; then echo "::error::$LABEL: the client crashed"; tail -40 "$LOG"; exit 1; fi
  sleep 1
done
grep -a "\[apex-screen\] title screen opened" "$LOG" | head -2 || true
if [ "$OK" = "0" ]; then
  echo "::error::$LABEL: the title screen never reported itself. Last 40 lines:"
  tail -40 "$LOG" || true
  exit 1
fi

# the menu fades in: let it settle, then press F2 twice so one frame is never the
# only chance to catch it
sleep 6
xdotool windowfocus "$WIN" 2>/dev/null || true
xdotool key F2
sleep 4
xdotool key F2
sleep 4

newest() { ls -t run/screenshots/*.png runs/client/screenshots/*.png run-client/screenshots/*.png 2>/dev/null | head -1; }
N=$(newest)
if [ -z "$N" ]; then
  echo "::error::$LABEL: no screenshot file appeared"
  exit 1
fi
cp "$N" "shots/title-$LABEL.png"
ls -l "shots/title-$LABEL.png"
identify "shots/title-$LABEL.png" || true
echo "captured $LABEL at guiScale $SCALE"
