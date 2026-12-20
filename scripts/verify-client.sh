#!/bin/bash
# Headless in-game check: launch the dev client, create a world, open the APEX pause menu,
# open the settings screen and the HUD OVERLAYS tab, capturing an F2 screenshot at each step.
set -euo pipefail
PROJ="${1:?project dir}"
RUN_TASK="${2:-runClient}"
cd "$PROJ"
export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 1280x800x24 > /tmp/xvfb.log 2>&1 &
sleep 3
gradle --no-daemon "$RUN_TASK" > /tmp/client.log 2>&1 &
CPID=$!
W=""
for i in $(seq 1 120); do
  W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
  [ -n "$W" ] && break
  sleep 3
done
if [ -z "$W" ]; then
  echo "::error::no Minecraft window appeared"
  tail -80 /tmp/client.log || true
  kill $CPID 2>/dev/null || true
  exit 1
fi
echo "window=$W"
sleep 30
click() { xdotool mousemove --window "$W" "$1" "$2"; sleep 1; xdotool click 1; sleep 1; }
mkdir -p shots
click 426 448 || true
sleep 5
click 427 239
sleep 8
click 583 393
sleep 8
click 267 448
sleep 100
xdotool key F2; sleep 4
xdotool key Escape; sleep 8
xdotool key F2; sleep 4
click 426 192
sleep 8
xdotool key F2; sleep 4
click 206 104
sleep 6
xdotool key F2; sleep 4
cp run/screenshots/*.png shots/ 2>/dev/null || true
ls -l shots || true
kill $CPID 2>/dev/null || true
echo "captured $(ls shots/*.png 2>/dev/null | wc -l) screenshots"
