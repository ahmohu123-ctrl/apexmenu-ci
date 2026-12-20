#!/bin/bash
# Records the APEX pause screen on a loader tree (Forge / NeoForge).
#
#   bash scripts/record-loader.sh <launch-script> <label> <game-dir>
#
# The client is started from an assembled runtime (scripts/runtime-loader.py),
# not from gradle: 26.x has no Gradle run task for these loaders here. The job
# fails when no frame is produced, because a build with no frame proves nothing.
set -uo pipefail
LAUNCH="${1:?launch script}"
LABEL="${2:?label}"
GAMEDIR="${3:?game dir}"
LOG="/tmp/client-$LABEL.log"
SHOTS="$PWD/shots"
mkdir -p "$SHOTS"
rm -f "$LOG"

export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
export MESA_LOADER_DRIVER_OVERRIDE=llvmpipe
export MESA_GL_VERSION_OVERRIDE=4.6
export MESA_GLSL_VERSION_OVERRIDE=460
export __GLX_VENDOR_LIBRARY_NAME=mesa
export XDG_RUNTIME_DIR=/tmp/xdg
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
mkdir -p /tmp/xdg

# 26.x renders through its own backend and asks for a GLX visual that a bare
# Xvfb screen does not offer ("Couldn't find matching GLX visual"), so the GLX
# extension and a software driver are both forced on
Xvfb :99 -screen 0 "${APEX_W:-1280}x${APEX_H:-800}x24" +extension GLX +render -noreset > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
trap 'kill $CPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

t0=$(date +%s)
bash "$LAUNCH" > "$LOG" 2>&1 &
CPID=$!
echo "launched $LAUNCH (pid $CPID)"

# 1. the mod's own verify thread has to speak before anything else counts: it
#    only runs when the mod loaded, and it only gets to a world when the client
#    really started.
OK=0
for i in $(seq 1 900); do
  if grep -q "apex-verify\] stage 0" "$LOG"; then OK=1; break; fi
  if grep -q "Game crashed" "$LOG"; then echo "::error::the client crashed"; break; fi
  sleep 1
done
echo "verify stage 0 after $(( $(date +%s) - t0 ))s (ok=$OK)"
grep -E "apex-forge|apex-neo|apex-verify" "$LOG" | head -20 || true

# 2. the hook advances one screen per apex-next file: stage 1 -> the APEX pause
#    screen, stage 2 -> the settings screen. Touch it until the layout is drawn.
DRAWN=0
# one touch per stage: touching again while a screen is still being drawn walks
# past it (that is how a settings screen was captured under a pause-screen name)
for round in $(seq 1 4); do
  touch "$GAMEDIR/apex-next"
  for i in $(seq 1 15); do
    if grep -q "\[apex-layout\]" "$LOG"; then DRAWN=1; break; fi
    sleep 1
  done
  [ "$DRAWN" = "1" ] && break
done

# 3. stills. A single grab can land before the client has painted (a black root),
#    so take several and keep the one with the most content.
GEOM=""
W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
if [ -n "$W" ]; then
  eval "$(xdotool getwindowgeometry --shell "$W" 2>/dev/null)"
  GEOM="$X,$Y,$WIDTH,$HEIGHT"
  echo "game window $W geometry $GEOM"
  xdotool windowfocus "$W" 2>/dev/null || true
fi
sleep 2
BEST=""; BESTMEAN=-1
for k in $(seq 1 8); do
  F="$SHOTS/pause-$LABEL-$k.png"
  if [ -n "$GEOM" ]; then scrot -o -a "$GEOM" "$F" 2>/dev/null || scrot -o "$F"; else scrot -o "$F"; fi
  sleep 1
  M=$(identify -format "%[mean]" "$F" 2>/dev/null | cut -d. -f1)
  echo "frame $k mean=$M"
  M=${M:-0}
  if [ "$M" -gt "$BESTMEAN" ]; then BESTMEAN=$M; BEST=$F; fi
done
FRAME="$BEST"
echo "best frame $FRAME mean=$BESTMEAN"
echo "----- apex lines"
grep -E "apex-forge|apex-neo|apex-verify|apex-layout|apex-click" "$LOG" | tail -30 || true
echo "----- log tail"
tail -30 "$LOG" || true

if [ -z "$FRAME" ] || [ "$BESTMEAN" -lt 1 ]; then
  echo "::error::the captured frames are blank (mean $BESTMEAN)"
  exit 1
fi
if ! grep -q "\[apex-layout\]" "$LOG"; then
  echo "::error::the APEX layout never reported itself drawn"
  exit 1
fi
echo "frame: $FRAME"
