#!/bin/bash
# Captures the client's title screen on a loader tree.
#
#   bash scripts/record-title.sh <launch-script> <label> <game-dir> [guiScale]
#
# Unlike record-loader.sh this needs no world: the title screen is the first
# thing the client draws, so the frame is taken as soon as the mod says it
# opened. The job fails when no frame is produced, because a build with no frame
# proves nothing.
set -uo pipefail
LAUNCH="${1:?launch script}"
LABEL="${2:?label}"
GAMEDIR="${3:?game dir}"
SCALE="${4:-1}"
LOG="/tmp/client-$LABEL.log"
SHOTS="$PWD/shots"
mkdir -p "$SHOTS"
rm -f "$LOG"

# the GUI scale the client starts with, written where the game reads it
mkdir -p "$GAMEDIR"
if [ -f "$GAMEDIR/options.txt" ]; then
  grep -v '^guiScale:' "$GAMEDIR/options.txt" > "$GAMEDIR/options.txt.tmp" || true
  mv "$GAMEDIR/options.txt.tmp" "$GAMEDIR/options.txt"
fi
echo "guiScale:$SCALE" >> "$GAMEDIR/options.txt"
# the window has to be the frame size: a client that starts at 854x480 and is
# grabbed off a 1920x1080 screen is a small picture of a big desktop
if [ -n "${APEX_W:-}" ]; then
  grep -v '^overrideWidth:' "$GAMEDIR/options.txt" > "$GAMEDIR/options.txt.tmp" || true
  mv "$GAMEDIR/options.txt.tmp" "$GAMEDIR/options.txt"
  echo "overrideWidth:$APEX_W" >> "$GAMEDIR/options.txt"
fi
if [ -n "${APEX_H:-}" ]; then
  grep -v '^overrideHeight:' "$GAMEDIR/options.txt" > "$GAMEDIR/options.txt.tmp" || true
  mv "$GAMEDIR/options.txt.tmp" "$GAMEDIR/options.txt"
  echo "overrideHeight:$APEX_H" >> "$GAMEDIR/options.txt"
fi
echo "guiScale set to $SCALE in $GAMEDIR/options.txt, window ${APEX_W:-default}x${APEX_H:-default}"
grep -E '^(guiScale|overrideWidth|overrideHeight):' "$GAMEDIR/options.txt" || true

export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
export XDG_RUNTIME_DIR=/tmp/xdg
# APEX_SCREEN=pause photographs the ESC screen instead of the title screen
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true -Dapexmenu.screen=${APEX_SCREEN:-pause} -Dapexmenu.after=${APEX_AFTER:-sections} -Dapexmenu.category=${APEX_CATEGORY:-General}"
# 26.4.1 asks for a 4.6 core context. llvmpipe under Xvfb reports 4.5, and the client
# answered "Couldn't find matching GLX visual" and never drew: tell mesa to offer 4.6
export MESA_GL_VERSION_OVERRIDE="${MESA_GL_VERSION_OVERRIDE:-4.6}"
export MESA_GLSL_VERSION_OVERRIDE="${MESA_GLSL_VERSION_OVERRIDE:-460}"
mkdir -p /tmp/xdg
Xvfb :99 -screen 0 "${APEX_W:-1920}x${APEX_H:-1080}x24" +extension GLX +render -noreset > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
# a window manager, so the client's window is mapped and has an id: without one the X
# tree came back with nothing to search, F2 reached no window, and the only frame left
# was a black display grab
openbox > /tmp/openbox.log 2>&1 &
WPID=$!
sleep 2
trap 'kill $CPID 2>/dev/null; kill $WPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

bash "$LAUNCH" > "$LOG" 2>&1 &
CPID=$!
echo "launched $LAUNCH (pid $CPID)"

OK=0
for i in $(seq 1 600); do
  if grep -qa "\[apex-screen\] title screen opened" "$LOG"; then OK=1; break; fi
  if grep -qa "Game crashed" "$LOG"; then echo "::error::the client crashed"; tail -30 "$LOG"; exit 1; fi
  if grep -qiE "Mixin apply failed|Critical injection failure|Injection failure|Failed to load mod|Incompatible mods found" "$LOG"; then
    echo "::error::the loader rejected the mod"
    grep -iE -A3 "Mixin apply failed|Injection failure|Failed to load mod|Incompatible mods" "$LOG" | head -30
    exit 1
  fi
  sleep 1
done
grep -a "\[apex-screen\] title screen opened" "$LOG" | head -3 || true
if [ "$OK" = "0" ]; then
  echo "::error::$LABEL: the title screen never reported itself. Last 30 lines:"
  tail -30 "$LOG" || true
  exit 1
fi

W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
GEOM=""
if [ -n "$W" ]; then
  eval "$(xdotool getwindowgeometry --shell "$W" 2>/dev/null)"
  GEOM="$X,$Y,$WIDTH,$HEIGHT"
  echo "game window $W geometry $GEOM"
  xdotool windowfocus "$W" 2>/dev/null || true
fi
grab() { if [ -n "$GEOM" ]; then scrot -o -a "$GEOM" "$1" 2>/dev/null || scrot -o "$1"; else scrot -o "$1"; fi; }

# The display grab came back black: under Xvfb the client draws into a GL surface that
# is not in the X framebuffer, so scrot photographs an empty screen. The frame has to be
# the client's own screenshot key - F2 writes a real PNG into the game's screenshots
# folder - and the display grab is kept only as a fallback that has to prove itself.
sleep 2
W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
if [ -z "$W" ]; then
  W=$(xwininfo -root -tree 2>/dev/null | awk '/0x[0-9a-f]+/ { for (i=1;i<=NF;i++) if ($i ~ /^[0-9]+x[0-9]+\+/) { split($i,a,"+"); split(a[1],b,"x"); if (b[1] >= 400 && b[2] >= 300) { print $1; exit } } }')
fi
echo "window for the screenshot key: ${W:-none}"
if [ -n "$W" ]; then
  xdotool windowactivate "$W" 2>/dev/null || xdotool windowfocus "$W" 2>/dev/null || true
  xdotool key --window "$W" F2 2>/dev/null || xdotool key F2
else
  xdotool key F2
fi
sleep 4
if [ -n "$W" ]; then xdotool key --window "$W" F2 2>/dev/null || xdotool key F2; fi
sleep 3

newest_shot() {
  # the mod writes the frame itself in verify mode, because this container gives the
  # client no window for F2 or scrot to reach
  ls -t "$GAMEDIR"/apex-pause.png "$GAMEDIR"/apex-title.png "$GAMEDIR"/screenshots/*.png "$GAMEDIR"/screens/*.png 2>/dev/null | head -1
}
SHOT=$(newest_shot)
if [ -n "$SHOT" ]; then
  cp "$SHOT" "$SHOTS/title-$LABEL.png"
  echo "client screenshot: $SHOT"
fi
# every frame the client wrote for itself, kept under its own name: the pause card, the
# section behind it, and anything else a screen writes
for f in "$GAMEDIR"/apex-*.png; do
  [ -f "$f" ] || continue
  cp "$f" "$SHOTS/$LABEL-$(basename "$f")"
  echo "kept $(basename "$f")"
done
# the fallback: the display itself, which is black here unless something changed
if [ -z "$SHOT" ]; then
  scrot -o "$SHOTS/title-$LABEL.png" 2>/dev/null || true
  echo "no screenshot from the client; kept the display grab"
fi
for f in "$SHOTS/title-$LABEL.png"; do
  [ -f "$f" ] && echo "frame $f $(identify -format '%wx%h mean=%[mean] std=%[standard-deviation]' "$f" 2>/dev/null || echo '?')"
done
STD=$(identify -format '%[standard-deviation]' "$SHOTS/title-$LABEL.png" 2>/dev/null | cut -d. -f1)
if [ ! -s "$SHOTS/title-$LABEL.png" ] || [ "${STD:-0}" -eq 0 ]; then
  echo "::error::$LABEL: the frame is blank (standard deviation ${STD:-0}). The title screen reported itself, so the client drew it - what failed is the grab. Pressing F2 must write a PNG into $GAMEDIR/screenshots."
  exit 1
fi
echo "captured $LABEL at guiScale $SCALE"
