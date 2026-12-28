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
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
# 26.4.1 asks for a 4.6 core context. llvmpipe under Xvfb reports 4.5, and the client
# answered "Couldn't find matching GLX visual" and never drew: tell mesa to offer 4.6
export MESA_GL_VERSION_OVERRIDE="${MESA_GL_VERSION_OVERRIDE:-4.6}"
export MESA_GLSL_VERSION_OVERRIDE="${MESA_GLSL_VERSION_OVERRIDE:-460}"
mkdir -p /tmp/xdg
Xvfb :99 -screen 0 "${APEX_W:-1920}x${APEX_H:-1080}x24" +extension GLX +render -noreset > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
trap 'kill $CPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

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

# two frames: the menu fades in, so the second one is the settled state
sleep 2
grab "$SHOTS/title-$LABEL-a.png"
sleep 3
grab "$SHOTS/title-$LABEL.png"
for f in "$SHOTS/title-$LABEL-a.png" "$SHOTS/title-$LABEL.png"; do
  [ -f "$f" ] && echo "frame $f $(identify -format '%wx%h mean=%[mean]' "$f" 2>/dev/null || echo '?')"
done
if [ ! -s "$SHOTS/title-$LABEL.png" ]; then
  echo "::error::$LABEL: no frame was written"
  exit 1
fi
