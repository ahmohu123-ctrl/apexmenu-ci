#!/bin/bash
# Records the APEX pause screen on a loader tree (Forge / NeoForge).
#
#   bash scripts/record-loader.sh <launch-script> <label> <game-dir> [mcver]
#
# The client is started from an assembled runtime (scripts/runtime-loader.py),
# not from gradle: 26.x has no Gradle run task for these loaders here. The job
# fails when no frame is produced, because a build with no frame proves nothing.
set -uo pipefail
LAUNCH="${1:?launch script}"
LABEL="${2:?label}"
GAMEDIR="${3:?game dir}"
MCVER="${4:-${LABEL#*-}}"
LOG="/tmp/client-$LABEL.log"
echo "----- mods in the game dir"
ls -l "$GAMEDIR/mods" 2>/dev/null || echo "no mods dir at $GAMEDIR/mods"

# 0. a world first. The pause screen cannot open from the title screen, so a row
#    with no save would fail on a missing layout no matter how healthy the mod
#    is - and the log would blame the mod. Same generator the fabric capture
#    uses, not a second one.
SAVE="$GAMEDIR/saves/apex-verify"
if ! bash "$(dirname "$0")/make-verify-world.sh" "$MCVER" "$GAMEDIR"; then
  echo "::error::$LABEL: no world to open. The $MCVER world could not be generated, and without it the client stays on the title screen where the pause screen cannot open - this row proves nothing about the mod until a save exists. The generator's own lines above say why it failed."
  exit 1
fi
echo "save: $SAVE (level.dat $(stat -c%s "$SAVE/level.dat" 2>/dev/null || echo '?') bytes, $(find "$SAVE" -name '*.mca' 2>/dev/null | wc -l) chunk files, $(du -sh "$SAVE" 2>/dev/null | cut -f1))"
SHOTS="$PWD/shots"
mkdir -p "$SHOTS"
rm -f "$LOG"

export DISPLAY=:99
# exactly what the fabric rows do, because they get through: software GL and a
# plain Xvfb screen. Forcing MESA_GL_VERSION_OVERRIDE=4.6 and +extension GLX was
# a second answer to a problem the fabric path had already solved, and on 26.x it
# produced "Couldn't find matching GLX visual" - the client asked for a 4.6 core
# context the forced visual could not match.
export LIBGL_ALWAYS_SOFTWARE=1
export XDG_RUNTIME_DIR=/tmp/xdg
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
mkdir -p /tmp/xdg

# 26.x renders through its own backend and asks for a GLX visual that a bare
# Xvfb screen does not offer ("Couldn't find matching GLX visual"), so the GLX
# extension and a software driver are both forced on
Xvfb :99 -screen 0 "${APEX_W:-1280}x${APEX_H:-800}x24" > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
trap 'kill $CPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

t0=$(date +%s)
QPLAY=""
[ -f "$SAVE/level.dat" ] && QPLAY="--quickPlaySingleplayer apex-verify"
echo "launching: $LAUNCH $QPLAY"
bash "$LAUNCH" $QPLAY > "$LOG" 2>&1 &
CPID=$!
echo "launched $LAUNCH $QPLAY (pid $CPID)"

# 1. the mod's own verify thread has to speak before anything else counts: it
#    only runs when the mod loaded, and it only gets to a world when the client
#    really started.
OK=0
for i in $(seq 1 900); do
  if grep -q "apex-verify\] stage 0" "$LOG"; then OK=1; break; fi
  if grep -q "Game crashed" "$LOG"; then echo "::error::the client crashed"; break; fi
  # a loader that rejected the jar never reaches the hook: say so now instead of
  # sitting out the whole 15 minutes and then reporting "no layout"
  if grep -qiE "Missing or unsupported mandatory dependencies|Mixin apply failed|Mixin config .* failed|Failed to load mod|Mod file .* failed to load|Incompatible mods found" "$LOG"; then
    echo "::error::the loader rejected the mod (see the log lines above)"
    grep -iE -A2 "Missing or unsupported|Mixin apply failed|Failed to load mod|Incompatible mods" "$LOG" | head -20
    break
  fi
  sleep 1
done
echo "verify stage 0 after $(( $(date +%s) - t0 ))s (ok=$OK)"
grep -E "apex-forge|apex-neo|apex-verify" "$LOG" | head -20 || true
if [ "$OK" = "0" ]; then
  # a row that never entered a world must say that, not fail later on the same
  # missing-layout grep as a row whose mod is broken
  if grep -q "no save under" "$LOG"; then
    echo "::error::$LABEL: the client never entered a world - the verify hook found no save under $GAMEDIR/saves, so it stayed on the title screen and the pause screen could never open. That is the harness, not the mod."
  else
    echo "::error::$LABEL: the client never reached the verify hook's stage 0, so no world was entered and the pause screen could not open. Last 25 lines:"
    tail -25 "$LOG" || true
  fi
  exit 1
fi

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
if [ -z "$W" ]; then
  # some versions title the window differently; take the biggest non-root window
  W=$(xwininfo -root -tree 2>/dev/null | awk '/0x[0-9a-f]+/ { for (i=1;i<=NF;i++) if ($i ~ /^[0-9]+x[0-9]+\+/ ) { split($i,a,"+"); split(a[1],b,"x"); if (b[1] >= 400 && b[2] >= 300) { print $1; exit } } }')
  echo "window from xwininfo: ${W:-none}"
fi
if [ -n "$W" ]; then
  eval "$(xdotool getwindowgeometry --shell "$W" 2>/dev/null)"
  GEOM="$X,$Y,$WIDTH,$HEIGHT"
  echo "game window $W geometry $GEOM"
  xdotool windowfocus "$W" 2>/dev/null || true
fi
BEST=""; BESTMEAN=-1
for k in $(seq 1 12); do
  F="$SHOTS/pause-$LABEL-$k.png"
  if [ -n "$GEOM" ]; then scrot -o -a "$GEOM" "$F" 2>/dev/null || scrot -o "$F"; else scrot -o "$F"; fi
  sleep 0.2
  M=$(identify -format "%[mean]" "$F" 2>/dev/null | cut -d. -f1)
  echo "frame $k mean=$M"
  M=${M:-0}
  if [ "$M" -gt "$BESTMEAN" ]; then BESTMEAN=$M; BEST=$F; fi
done
FRAME="$BEST"
echo "best frame $FRAME mean=$BESTMEAN"
# 4. click every button for real, one at a time, and keep what happened: the
#    layout line gives the GUI size and the button rects, the window geometry
#    gives the factor between them, and the screen logs every click it receives.
if [ "${APEX_CLICK:-1}" = "1" ] && [ -n "$GEOM" ]; then
  GW=$(grep -o "pause screen [0-9]*x[0-9]*" "$LOG" | head -1 | awk '{print $3}' | cut -dx -f1)
  GH=$(grep -o "pause screen [0-9]*x[0-9]*" "$LOG" | head -1 | awk '{print $3}' | cut -dx -f2)
  WW=$(echo "$GEOM" | cut -d, -f3); WH=$(echo "$GEOM" | cut -d, -f4)
  OX=$(echo "$GEOM" | cut -d, -f1); OY=$(echo "$GEOM" | cut -d, -f2)
  echo "click pass: gui ${GW}x${GH} window ${WW}x${WH} at ${OX},${OY}"
  n=0
  grep "\[apex-button\]" "$LOG" | sed 's/.*\[apex-button\] //' | while read -r name rect; do
    n=$((n+1))
    bx=$(echo "$rect" | cut -d, -f1); rest=$(echo "$rect" | cut -d, -f2)
    by=$(echo "$rest" | cut -d' ' -f1); bw=$(echo "$rest" | cut -d' ' -f2 | cut -dx -f1); bh=$(echo "$rest" | cut -d' ' -f2 | cut -dx -f2)
    cx=$(( OX + (bx + bw / 2) * WW / GW ))
    cy=$(( OY + (by + bh / 2) * WH / GH ))
    echo "--- click $n: $name at gui $(( bx + bw / 2 )),$(( by + bh / 2 )) -> screen ${cx},${cy}"
    xdotool mousemove "$cx" "$cy"; sleep 0.4; xdotool click 1; sleep 2
    scrot -o "$SHOTS/after-$LABEL-$n.png" 2>/dev/null || true
    grep "\[apex-click\]" "$LOG" | tail -2
    if grep -q "\[apex-layout\]" "$LOG" && [ "$(grep -c "\[apex-layout\]" "$LOG")" -gt 1 ]; then
      echo "screen changed after $name"
      tail -1 "$(grep -l . /dev/null 2>/dev/null || echo /dev/null)" 2>/dev/null || true
    fi
  done
fi

echo "----- apex lines"
grep -E "apex-forge|apex-neo|apex-verify|apex-layout|apex-click" "$LOG" | tail -30 || true
echo "----- log tail"
tail -30 "$LOG" || true

if [ -z "$FRAME" ] || [ "$BESTMEAN" -lt 1 ]; then
  echo "::error::the captured frames are blank (mean $BESTMEAN)"
  exit 1
fi
if ! grep -q "\[apex-layout\]" "$LOG"; then
  # the hook now reports what threw; when it did, that is the failure, not the
  # missing layout line it caused
  if grep -q "\[apex-verify\] stage .* failed:" "$LOG"; then
    echo "::error::the APEX screen never drew, and the hook named why:"
    grep -A9 "\[apex-verify\] stage .* failed:" "$LOG" | head -24
  else
    echo "::error::the APEX layout never reported itself drawn (the hook reported no exception, so the screen either was never requested or opened and drew nothing)"
    grep "\[apex-verify\]" "$LOG" | tail -15 || true
  fi
  exit 1
fi
echo "frame: $FRAME"
