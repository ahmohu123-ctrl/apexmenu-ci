#!/bin/bash
# Headless in-game capture that uses no clicking at all.
#
#   bash scripts/verify-client.sh <project-dir> [run-task]
#
# The mod itself drives the screens. Started with -Dapexmenu.verify=true (passed here through
# JAVA_TOOL_OPTIONS), it waits for the title screen and then advances one step each time a
# file named "apex-next" appears in the game directory:
#   1 -> APEX pause screen
#   2 -> APEX settings screen, MODS tab
#   3 -> APEX settings screen, HUD OVERLAYS tab
#   4 -> close
#
# So this script only has to launch, wait, drop the flag file, and press F2. No coordinates,
# no menu walk, no per-loader layout. It captures three screens, and it fails when it
# captures fewer than three: a capture job that cannot fail is not a check.
set -uo pipefail
PROJ="${1:?project dir}"
RUN_TASK="${2:-runClient}"
cd "$PROJ"

export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
LOG=/tmp/client.log

mkdir -p shots run
seed='version:3955
guiScale:1
overrideWidth:854
overrideHeight:480
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
narrator:0'
for d in run runs/client run-client; do
  mkdir -p "$d"
  printf '%s\n' "$seed" > "$d/options.txt"
done

Xvfb :99 -screen 0 1280x800x24 > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
: > "$LOG"
gradle --no-daemon "$RUN_TASK" > "$LOG" 2>&1 &
CPID=$!
trap 'kill $CPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

W=""
for i in $(seq 1 150); do
  W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
  [ -n "$W" ] && break
  sleep 2
done
if [ -z "$W" ]; then
  echo "::error::no Minecraft window appeared"
  tail -60 "$LOG" || true
  exit 1
fi
echo "window=$W"

# the GUI atlas line is printed by both 1.20.1 and 1.21.1 once the title screen is built
for i in $(seq 1 90); do
  grep -q "Created: 1024x512x0 minecraft:textures/atlas/gui.png-atlas" "$LOG" 2>/dev/null && break
  sleep 2
done
sleep 25

newest_shot() {
  ls -t run/screenshots/*.png runs/client/screenshots/*.png run-client/screenshots/*.png 2>/dev/null | head -1
}

FAILED=0

capture() {
  local label="$1"
  for d in run runs/client run-client; do
    [ -d "$d" ] && : > "$d/apex-next"
  done
  sleep 6
  xdotool key F2
  sleep 5
  local n
  n=$(newest_shot)
  if [ -n "$n" ]; then
    cp "$n" "shots/$label.png"
    echo "captured $label from $n"
  else
    echo "::error::no screenshot file appeared for $label"
    FAILED=1
  fi
}

capture 1-pause
capture 2-settings-mods
capture 3-settings-hud

cp run/screenshots/*.png shots/ 2>/dev/null || true
cp runs/client/screenshots/*.png shots/ 2>/dev/null || true
cp run-client/screenshots/*.png shots/ 2>/dev/null || true
ls -l shots || true
N=$(ls shots/*.png 2>/dev/null | wc -l)
echo "captured $N screenshots"
if [ "$N" -lt 3 ]; then
  echo "::error::captured $N of 3 screens, so this run proves nothing"
  tail -40 "$LOG" || true
  exit 1
fi
if [ "$FAILED" -ne 0 ]; then
  echo "::error::a capture reported no screenshot file for its label"
  exit 1
fi
exit 0
