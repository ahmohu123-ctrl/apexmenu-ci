#!/bin/bash
# Headless in-game check that does not depend on any loader's menu layout.
#
#   bash scripts/verify-client.sh <project-dir> [run-task]
#
# 1. Pre-seeds run/options.txt so the accessibility onboarding screen never appears and the
#    GUI scale and window size are fixed, which keeps every click coordinate deterministic.
# 2. Launches the dev client under Xvfb with software GL.
# 3. Waits for the main menu by watching the client log, not by sleeping a fixed time.
# 4. Walks Singleplayer > Create New World > Create, then waits until the log says a world
#    actually loaded before touching the keyboard again.
# 5. Captures: in-world HUD, APEX pause menu, settings MODS tab, settings HUD OVERLAYS tab.
set -euo pipefail
PROJ="${1:?project dir}"
RUN_TASK="${2:-runClient}"
cd "$PROJ"

export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
LOG=/tmp/client.log

mkdir -p run shots
cat > run/options.txt <<'OPT'
version:3955
guiScale:1
overrideWidth:854
overrideHeight:480
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
narrator:0
OPT

Xvfb :99 -screen 0 1280x800x24 > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3

: > "$LOG"
gradle --no-daemon "$RUN_TASK" > "$LOG" 2>&1 &
CPID=$!

wait_for() {
  local pattern="$1" limit="${2:-300}" i=0
  while [ "$i" -lt "$limit" ]; do
    if grep -qE "$pattern" "$LOG" 2>/dev/null; then return 0; fi
    sleep 2
    i=$((i + 2))
  done
  return 1
}

cleanup() {
  kill "$CPID" 2>/dev/null || true
  kill "$XPID" 2>/dev/null || true
}
trap cleanup EXIT

if ! wait_for "Created: 1024x512x0 minecraft:textures/atlas/gui.png-atlas" 420; then
  echo "::error::client never reached the main menu"
  tail -80 "$LOG" || true
  exit 1
fi
W=""
for i in $(seq 1 30); do
  W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
  [ -n "$W" ] && break
  sleep 2
done
if [ -z "$W" ]; then
  echo "::error::no Minecraft window appeared"
  tail -80 "$LOG" || true
  exit 1
fi
echo "window=$W"
sleep 8

click() { xdotool mousemove --window "$W" "$1" "$2"; sleep 1; xdotool click 1; sleep 1; }
shot() { xdotool key F2; sleep 4; }

# main menu -> singleplayer -> create new world -> create
click 427 239
sleep 8
click 583 393
sleep 8
click 267 448

# do not touch anything until the world is really up
if ! wait_for "Loaded [0-9]+ advancements|Preparing spawn area: 100%" 300; then
  echo "::error::world did not finish loading"
  shot
  cp run/screenshots/*.png shots/ 2>/dev/null || true
  tail -60 "$LOG" || true
  exit 1
fi
sleep 10
shot
xdotool key Escape
sleep 8
shot
# APEX pause menu is our own layout, so these two coordinates are stable on every loader
click 426 192
sleep 8
shot
click 206 104
sleep 6
shot

mkdir -p shots
cp run/screenshots/*.png shots/ 2>/dev/null || true
ls -l shots || true
echo "captured $(ls shots/*.png 2>/dev/null | wc -l) screenshots"
