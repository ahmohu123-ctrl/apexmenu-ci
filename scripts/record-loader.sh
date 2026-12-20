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
export XDG_RUNTIME_DIR=/tmp/xdg
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
mkdir -p /tmp/xdg

Xvfb :99 -screen 0 1280x800x24 > /tmp/xvfb.log 2>&1 &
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
FRAME=""
for round in $(seq 1 3); do
  for i in $(seq 1 40); do
    touch "$GAMEDIR/apex-next"
    if grep -q "\[apex-layout\]" "$LOG"; then break; fi
    sleep 1
  done
  sleep 2
  scrot -o "$SHOTS/pause-$LABEL-r$round.png" 2>/dev/null || true
  [ -f "$SHOTS/pause-$LABEL-r$round.png" ] && FRAME="$SHOTS/pause-$LABEL-r$round.png"
  grep -q "\[apex-layout\]" "$LOG" && break
done

echo "----- apex lines"
grep -E "apex-forge|apex-neo|apex-verify|apex-layout|apex-click" "$LOG" | tail -30 || true
echo "----- log tail"
tail -30 "$LOG" || true

if [ -z "$FRAME" ]; then
  echo "::error::no frame was captured"
  exit 1
fi
if ! grep -q "\[apex-layout\]" "$LOG"; then
  echo "::error::the APEX layout never reported itself drawn"
  exit 1
fi
echo "frame: $FRAME"
