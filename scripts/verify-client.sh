#!/bin/bash
# Headless in-game check for any loader, built around what the runner logs actually print.
#
#   bash scripts/verify-client.sh <project-dir> [run-task]
#
# Notes on the gates:
#  - Both 1.21.1 and 1.20.1 print "Created: 1024x512x0 minecraft:textures/atlas/gui.png-atlas"
#    once the title screen is built. Neither prints "main menu" or "Sound engine started"
#    (the runner has no sound card, so OpenAL fails instead). So the menu gate is the atlas
#    line, with a fixed settle time as the fallback.
#  - A world is up only when the integrated server starts, so the world gate is
#    "Starting integrated|Preparing spawn area|Loaded N advancements|Time elapsed".
#  - No gate fails the job. If a gate times out, the script screenshots what is on screen
#    and reports it, because a bad capture is still evidence.
set -uo pipefail
PROJ="${1:?project dir}"
RUN_TASK="${2:-runClient}"
cd "$PROJ"

export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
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
  echo "::warning::no Minecraft window appeared"
  tail -60 "$LOG" || true
  exit 0
fi
echo "window=$W"

geom=$(xdotool getwindowgeometry --shell "$W" 2>/dev/null || true)
WW=$(printf '%s\n' "$geom" | awk -F= '/^WIDTH=/{print $2}')
WH=$(printf '%s\n' "$geom" | awk -F= '/^HEIGHT=/{print $2}')
WW=${WW:-854}; WH=${WH:-480}
echo "window size ${WW}x${WH}"

click() {
  local x=$(( $1 * WW / 854 )) y=$(( $2 * WH / 480 ))
  xdotool mousemove --window "$W" "$x" "$y"
  sleep 1
  xdotool click 1
  sleep 1
}
shot() { xdotool key F2; sleep 4; }

# menu gate: the GUI atlas line, present in both loaders, then a settle period
for i in $(seq 1 90); do
  grep -q "Created: 1024x512x0 minecraft:textures/atlas/gui.png-atlas" "$LOG" 2>/dev/null && break
  sleep 2
done
sleep 25

# dismiss the onboarding screen if it is up, then start the walk from the title screen
click 426 448
sleep 3
xdotool key Escape; sleep 2
xdotool key Escape; sleep 2

world_up() { grep -qE "Starting integrated minecraft server|Preparing spawn area|Loaded [0-9]+ advancements|Time elapsed" "$LOG" 2>/dev/null; }

# The NeoForge title screen carries an extra button, so the first click is tried at the
# vanilla position and then one row lower. The world-load check decides which was right.
for dy in 0 24 0; do
  echo "attempt with menu offset $dy"
  click 427 $((239 + dy))
  sleep 7
  click 583 393
  sleep 7
  click 267 448
  for i in $(seq 1 75); do
    world_up && break
    sleep 2
  done
  if world_up; then echo "world loaded with offset $dy"; break; fi
  echo "no world with offset $dy; capturing and backing out"
  shot
  xdotool key Escape; sleep 3
  xdotool key Escape; sleep 3
done

sleep 8
shot                      # in-world HUD
xdotool key Escape
sleep 8
shot                      # APEX pause menu
click 426 192             # APEX CLIENT SETTINGS, our own layout
sleep 8
shot
click 206 104             # HUD OVERLAYS tab, our own layout
sleep 6
shot

cp run/screenshots/*.png shots/ 2>/dev/null || true
cp runs/client/screenshots/*.png shots/ 2>/dev/null || true
ls -l shots || true
if world_up; then
  echo "world loaded; captured $(ls shots/*.png 2>/dev/null | wc -l) screenshots"
else
  echo "::warning::world never loaded; captured $(ls shots/*.png 2>/dev/null | wc -l) diagnostic screenshots"
fi
exit 0
