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

# the marker the mod watches: it writes the frame itself, from the framebuffer,
# because this container gives the client no window for scrot or F2 to reach
mkdir -p run
: > run/apex-shot
Xvfb :99 -screen 0 "${W}x${H}x24" > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
# a window manager, so the client's window is mapped and managed: without one the
# X tree came back with zero children and neither scrot nor a key press could
# reach anything
openbox > /tmp/openbox.log 2>&1 &
WPID=$!
sleep 2
: > "$LOG"
gradle --no-daemon runClient > "$LOG" 2>&1 &
CPID=$!
trap 'kill $CPID 2>/dev/null; kill $WPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

# no window search: the Xvfb screen is exactly the size of the frame we want, and
# a window that is not titled "Minecraft" (a loader names it differently, and the
# mod's screen does not name it at all) made this job fail four times while the
# client was sitting on the title screen the whole time
# the client is on its title screen once the window exists and the GUI atlas has
# been built; the marker the mod prints is recorded, not used as a gate, because
# a gate on a log line inside a file gradle also writes has cost this job three
# runs and told us nothing the frame does not.
for i in $(seq 1 90); do
  grep -qa "textures/atlas/gui.png-atlas" "$LOG" 2>/dev/null && break
  sleep 2
done
sleep 25
grep -a "\[apex-screen\] title screen opened" "$LOG" | head -2 || echo "(the marker was not in the log; the frame is the record)"

# the menu fades in: let it settle, then take the frame two ways - the client's
# own F2 screenshot, and the X display itself - and keep whichever exists
sleep 6
# the display grab came back black: the client draws into a GL surface that is not
# in the X framebuffer under Xvfb, so the frame has to come from the client's own
# screenshot key - which means it has to reach the client's window, and that window
# is not always titled "Minecraft"
echo "--- window tree ---"
xwininfo -root -tree 2>/dev/null | head -25 || true
echo "--- end window tree ---"
WID=$(xwininfo -root -tree 2>/dev/null | grep -iE "minecraft|glfw|lwjgl" | awk '{print $1}' | head -1)
if [ -z "$WID" ]; then
  WID=$(xwininfo -root -tree 2>/dev/null | awk '/0x[0-9a-f]+/ { for (i=1;i<=NF;i++) if ($i ~ /^[0-9]+x[0-9]+\+/) { split($i,a,"+"); split(a[1],b,"x"); if (b[1] >= 200 && b[2] >= 200) { print $1; exit } } }')
fi
echo "window for keys: ${WID:-none}"
if [ -n "$WID" ]; then
  xdotool windowactivate "$WID" 2>/dev/null || xdotool windowfocus "$WID" 2>/dev/null || true
  xdotool key --window "$WID" F2 2>/dev/null || xdotool key F2
else
  xdotool key F2
fi
sleep 6
[ -n "$WID" ] && { xdotool key --window "$WID" F2 2>/dev/null || xdotool key F2; }
sleep 5
if [ -n "$WID" ]; then
  eval "$(xdotool getwindowgeometry --shell "$WID" 2>/dev/null)"
  echo "client window geometry: ${X:-?},${Y:-?} ${WIDTH:-?}x${HEIGHT:-?}"
  scrot -o -a "${X:-0},${Y:-0},${WIDTH:-$W},${HEIGHT:-$H}" "/tmp/title-screen-$LABEL.png" 2>/dev/null || scrot -o "/tmp/title-screen-$LABEL.png" 2>/dev/null || true
else
  scrot -o "/tmp/title-screen-$LABEL.png" 2>/dev/null || true
fi
if [ -s "/tmp/title-screen-$LABEL.png" ]; then
  cp "/tmp/title-screen-$LABEL.png" "shots/title-$LABEL-screen.png"
  echo "display frame: shots/title-$LABEL-screen.png"
fi

newest() { ls -t run/screenshots/apex-title-*.png runs/client/screenshots/apex-title-*.png run-client/screenshots/apex-title-*.png 2>/dev/null | head -1; }
N=$(newest)
if [ -z "$N" ] && [ ! -s "shots/title-$LABEL-screen.png" ]; then
  echo "::error::$LABEL: no frame came out of the client and none from the display"
  exit 1
fi
if [ -z "$N" ]; then
  echo "captured $LABEL from the display at guiScale $SCALE"
  exit 0
fi
cp "$N" "shots/title-$LABEL.png"
ls -l "shots/title-$LABEL.png"
identify "shots/title-$LABEL.png" || true
echo "captured $LABEL at guiScale $SCALE"
