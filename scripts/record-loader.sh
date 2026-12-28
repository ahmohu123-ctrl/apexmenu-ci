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
# The HUD as the frame should show it: the size the workflow asked for, and either
# where the player left it or moved across the screen, so a frame proves the settings
# file is what the overlay obeys.
if [ -n "${APEX_HUD_SCALE:-}" ] || [ "${APEX_HUD_MOVED:-0}" = "1" ]; then
  mkdir -p "$GAMEDIR/config"
  SCALE="${APEX_HUD_SCALE:-100}"
  if [ "${APEX_HUD_MOVED:-0}" = "1" ]; then
    FX=60; FY=8; PX=60; PY=20; CX=60; CY=32
  else
    FX=1; FY=1; PX=1; PY=9; CX=1; CY=17
  fi
  cat > "$GAMEDIR/config/apexmenu.json" <<JSON
{"values":{"hud.fps":"true","hud.fps.x":"$FX","hud.fps.y":"$FY","hud.fps.scale":"$SCALE","hud.fpsstyle":"Boxed","hud.ping":"true","hud.ping.x":"$PX","hud.ping.y":"$PY","hud.ping.scale":"$SCALE","hud.coords":"true","hud.coords.x":"$CX","hud.coords.y":"$CY","hud.coords.scale":"$SCALE","hud.background":"true","hud.keystrokes":"true","keys.show":"true","keys.size":"$SCALE"}}
JSON
  echo "hud: scale $SCALE, moved=$([ "${APEX_HUD_MOVED:-0}" = "1" ] && echo yes || echo no)"
fi
echo "save: $SAVE (level.dat $(stat -c%s "$SAVE/level.dat" 2>/dev/null || echo '?') bytes, $(find "$SAVE" -name '*.mca' 2>/dev/null | wc -l) chunk files, $(du -sh "$SAVE" 2>/dev/null | cut -f1))"
SHOTS="$PWD/shots"
SUF="${APEX_SHOT_SUFFIX:-}"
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
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true${APEX_HUD_WIDE:+ -Dapexmenu.hud.wide=true}"
mkdir -p /tmp/xdg

# a plain Xvfb screen, exactly as the fabric rows run it. The GLX extension is on
# by default; forcing it with +extension GLX, or forcing MESA_GL_VERSION_OVERRIDE,
# is what produced "Couldn't find matching GLX visual" on 26.x in the first place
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
  if grep -qiE "Missing or unsupported mandatory dependencies|Mixin apply failed|Mixin config .* failed|Failed to load mod|Mod file .* failed to load|Incompatible mods found|Critical injection failure|Injection failure:.*apexmenu\.mixins\.json" "$LOG"; then
    echo "::error::the loader rejected the mod (see the log lines above)"
    grep -iE -A2 "Missing or unsupported|Mixin apply failed|Failed to load mod|Incompatible mods|Critical injection failure|Injection failure" "$LOG" | head -20
    break
  fi
  sleep 1
done
# where the row actually got to. Two failures that both read "no pause screen"
# are how an hour gets spent on the wrong one: a client with no renderer, a
# client on the title screen and a client in a world with a silent hook are three
# different problems, and each one names itself here.
phase_report() {
  local L="$1"
  if grep -qa "Using graphics backend" "$L"; then
    echo "row phase: renderer up - $(grep -ao 'Using graphics backend.*' "$L" | tail -1 | cut -c1-120)"
  elif grep -qaE "Failed to create backend|BackendCreationException|Couldn't find matching GLX" "$L"; then
    echo "row phase: no renderer - $(grep -aoE 'BackendCreationException: [^\r]{0,110}' "$L" | tail -1)"
  elif grep -qa "Setting user" "$L"; then
    echo "row phase: client started, no renderer line"
  else
    echo "row phase: client never started"
  fi
  if grep -qa "Time elapsed" "$L"; then echo "row phase: world loaded"; else echo "row phase: no world"; fi
}
echo "verify stage 0 after $(( $(date +%s) - t0 ))s (ok=$OK)"
grep -E "apex-forge|apex-neo|apex-verify" "$LOG" | head -20 || true
if [ "$OK" = "0" ]; then
  # a row that never entered a world must say that, not fail later on the same
  # missing-layout grep as a row whose mod is broken
  if grep -q "no save under" "$LOG"; then
    phase_report "$LOG"
    echo "::error::$LABEL: the client never entered a world - the verify hook found no save under $GAMEDIR/saves, so it stayed on the title screen and the pause screen could never open. That is the harness, not the mod."
  else
    phase_report "$LOG"
    echo "::error::$LABEL: the client never reached the verify hook's stage 0, so no world was entered and the pause screen could not open. Last 25 lines:"
    tail -25 "$LOG" || true
  fi
  exit 1
fi

# 2. the window first, so the world frame and the screen frame are the same
#    rectangle taken the same way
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
grab() { if [ -n "$GEOM" ]; then scrot -o -a "$GEOM" "$1" 2>/dev/null || scrot -o "$1"; else scrot -o "$1"; fi; }

# 3. the world before the screen is asked for. This frame is the control: the
#    screen has to change it, or the screen is not on the screen.
BEFORE="$SHOTS/world-$LABEL$SUF.png"
# the hook speaks the moment the world is joined, and the client keeps drawing the
# loading screen for a few seconds after that: the first world frame was a
# "Loading terrain" screen with no HUD on it, which proves nothing about the HUD.
sleep 10
grab "$BEFORE"
echo "world frame $BEFORE mean=$(identify -format '%[mean]' "$BEFORE" 2>/dev/null || echo '?')"
# a second frame later still, so a HUD element that fades in or samples its value
# over half a second is caught after it has settled
sleep 6
HUD="$SHOTS/hud-$LABEL$SUF.png"
grab "$HUD"
echo "hud frame $HUD mean=$(identify -format '%[mean]' "$HUD" 2>/dev/null || echo '?')"

# 4. ask for the pause screen: one touch per stage, because touching again while
#    a screen is still drawing walks past it. Nothing touches apex-next again
#    until the frames below are saved.
DRAWN=0
for round in $(seq 1 3); do
  touch "$GAMEDIR/apex-next"
  for i in $(seq 1 15); do
    if grep -q "\[apex-layout\]" "$LOG"; then DRAWN=1; break; fi
    sleep 1
  done
  [ "$DRAWN" = "1" ] && break
done
echo "layout drawn=$DRAWN"

# 5. the frame, taken now, while the screen is up. A single grab can land before
#    the client has painted (a black root), so take several and keep the one with
#    the most content.
BEST=""; BESTMEAN=-1
for k in $(seq 1 12); do
  F="$SHOTS/pause-$LABEL-$k.png"
  grab "$F"
  sleep 0.2
  M=$(identify -format "%[mean]" "$F" 2>/dev/null | cut -d. -f1)
  echo "frame $k mean=$M"
  M=${M:-0}
  if [ "$M" -gt "$BESTMEAN" ]; then BESTMEAN=$M; BEST=$F; fi
done
FRAME="$BEST"
echo "best frame $FRAME mean=$BESTMEAN"

# 5b. APEX_SETTINGS_SHOT=1 also grabs the settings screen: one more touch walks
#     the hook to stage 3, which is ApexScreen(0) - the MODS tab. Same window, so
#     the shot is the same size as the pause one.
if [ "${APEX_SETTINGS_SHOT:-0}" = "1" ]; then
  touch "$GAMEDIR/apex-next"
  for i in $(seq 1 20); do
    if grep -q "\[apex-screen\] settings screen opened" "$LOG"; then break; fi
    sleep 1
  done
  sleep 2
  SBEST=""; SMAX=-1
  for k in $(seq 1 8); do
    F="$SHOTS/settings-$LABEL-$k.png"
    grab "$F"
    sleep 0.25
    M=$(identify -format "%[mean]" "$F" 2>/dev/null | cut -d. -f1)
    M=${M:-0}
    if [ "$M" -gt "$SMAX" ]; then SMAX=$M; SBEST=$F; fi
  done
  echo "settings frame $SBEST mean=$SMAX"
  if [ -n "$SBEST" ]; then cp "$SBEST" "$SHOTS/settings-$LABEL.png"; fi
fi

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
  phase_report "$LOG"
  echo "::error::the captured frames are blank (mean $BESTMEAN)"
  exit 1
fi
# the screen has to have been asked for, and the request has to have come back
grep -q "advancing to stage 2" "$LOG" \
  || { echo "::error::$LABEL: the hook never asked for the pause screen (no 'advancing to stage 2' in the log)"; exit 1; }
grep -q "stage 2: setScreen returned without throwing" "$LOG" \
  || { echo "::error::$LABEL: the hook's request for the pause screen did not return cleanly"; grep "\[apex-verify\] stage 2" "$LOG" | head -5; exit 1; }
if ! grep -q "\[apex-screen\] pause screen opened" "$LOG"; then
  # the hook now reports what threw; when it did, that is the failure, not the
  # missing layout line it caused
  if grep -q "\[apex-verify\] stage .* failed:" "$LOG"; then
    echo "::error::the APEX screen never drew, and the hook named why:"
    grep -A9 "\[apex-verify\] stage .* failed:" "$LOG" | head -24
  else
    phase_report "$LOG"
    echo "::error::the APEX layout never reported itself drawn (the hook reported no exception, so the screen either was never requested or opened and drew nothing)"
    grep "\[apex-verify\]" "$LOG" | tail -15 || true
  fi
  exit 1
fi
DIFF=$(compare -metric RMSE "$BEFORE" "$FRAME" null: 2>&1 | sed -E 's/ .*//' | cut -d. -f1)
echo "frame difference from the world frame (RMSE 0-65535): ${DIFF:-?}"
case "${DIFF:-}" in
  ''|*[!0-9]*) echo "::error::$LABEL: could not compare the screen frame with the world frame (compare said: ${DIFF:-nothing})"; exit 1;;
esac
if [ "$DIFF" -lt "${APEX_MIN_DIFF:-400}" ]; then
  echo "::error::$LABEL: the pause screen opened and drew its layout, but the captured frame is the same picture as the world frame (RMSE $DIFF), so the screen is not visible in it"
  exit 1
fi
echo "frame: $FRAME (screen up, differs from the world frame by RMSE $DIFF)"
# one line to read in a run log
echo "$LABEL: PASS - pause screen opened, the request returned cleanly, and it is visible in $(basename "$FRAME") (differs from the world frame by RMSE $DIFF)"
