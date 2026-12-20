#!/bin/bash
# Records a short video of the APEX screens on a headless runner.
#
#   bash scripts/record-client.sh <project-dir> [run-task] [mc-version]
#
# Everything here is mechanical: pin the GUI size, write a world, send the game
# audio to a wav through OpenAL's wave writer, grab frames with scrot, mux with
# ffmpeg. It never fails the job - whatever was captured is uploaded, and a
# warning names each step that did not happen.
set -uo pipefail
PROJ="$(cd "${1:?project dir}" && pwd)"
RUN_TASK="${2:-runClient}"
MCVER="${3:-1.20.1}"
cd "$PROJ" || exit 0

export DISPLAY=:99
export LIBGL_ALWAYS_SOFTWARE=1
export JAVA_TOOL_OPTIONS="-Dapexmenu.verify=true"
LOG=/tmp/client.log
FRAMES=/tmp/frames
SHOTS="$PWD/shots"
WAV=/tmp/apex-audio.wav
OUT=/tmp/apex-record.mp4
mkdir -p "$FRAMES" "$SHOTS" run
if [ "${APEX_SEED_MODS:-0}" -gt 0 ]; then
  mkdir -p run/mods
  for i in $(seq 1 "$APEX_SEED_MODS"); do
    printf 'PK\005\006%s' "$i" > "run/mods/seed-mod-$i.jar"
  done
  echo "seeded $APEX_SEED_MODS jars into run/mods"
fi
rm -f "$FRAMES"/*.png "$WAV" "$OUT"

# ---------------------------------------------------------------- 1. GUI size
GUISCALE="${APEX_GUI_SCALE:-1}"
SUF=""
[ "$GUISCALE" = "1" ] || SUF="-scale$GUISCALE"

seed="version:3955
guiScale:$GUISCALE
overrideWidth:${APEX_WIDTH:-854}
overrideHeight:${APEX_HEIGHT:-480}
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
narrator:0
pauseOnLostFocus:false"
for d in run runs/client run-client; do
  mkdir -p "$d"
  printf '%s\n' "$seed" > "$d/options.txt"
done
echo "options.txt pinned to 854x480 guiScale $GUISCALE"

# ------------------------------------------------------- 1b. runtime mod load
# APEX_HOTLOAD=1 builds a tiny mixin-free mod, leaves it OUTSIDE the game's mods
# folder, and points the client at it. The client is already running when the
# bridge picks it up, so a mod that appears in chat is a mod loaded live.
if [ "${APEX_HOTLOAD:-0}" = "1" ]; then
  rm -rf /tmp/testmod && mkdir -p /tmp/testmod/classes
  cp -r "$PROJ/../scripts/testmod/apexprobe" /tmp/testmod/src 2>/dev/null || cp -r scripts/testmod/apexprobe /tmp/testmod/src
  javac --release 21 -d /tmp/testmod/classes /tmp/testmod/src/Probe.java || echo "::warning::probe mod did not compile"
  cp "$PROJ/../scripts/testmod/fabric.mod.json" /tmp/testmod/ 2>/dev/null || cp scripts/testmod/fabric.mod.json /tmp/testmod/
  ( cd /tmp/testmod && jar --create --file apexprobe.jar fabric.mod.json -C classes . )
  ls -l /tmp/testmod/apexprobe.jar
  echo /tmp/testmod/apexprobe.jar > run/apex-hotload.txt
  echo "hotload request written to run/apex-hotload.txt"
fi

# ------------------------------------------------------------------ 2. audio
cat > /tmp/alsoft.conf <<'ALSOFT'
[general]
drivers = wave
[wave]
file = /tmp/apex-audio.wav
ALSOFT
export ALSOFT_CONF=/tmp/alsoft.conf
echo "ALSOFT_CONF=/tmp/alsoft.conf (wave writer -> $WAV)"

# ------------------------------------------------------------------ 3. world
SAVE=run/saves/apex-verify
if [ ! -f "$SAVE/level.dat" ]; then
  echo "no bundled save, generating one with the $MCVER server"
  rm -rf /tmp/srv && mkdir -p /tmp/srv && cd /tmp/srv || exit 0
  VURL=$(curl -s https://launchermeta.mojang.com/mc/game/version_manifest_v2.json | jq -r --arg v "$MCVER" '.versions[]|select(.id==$v)|.url')
  SURL=$(curl -s "$VURL" | jq -r '.downloads.server.url // empty')
  if [ -z "$SURL" ]; then
    echo "::warning::could not resolve the $MCVER server jar"
  else
    curl -s -o server.jar "$SURL"
    echo "eula=true" > eula.txt
    printf 'level-name=world\nlevel-type=minecraft\\:flat\nlevel-seed=1\nonline-mode=false\nview-distance=4\nspawn-protection=0\nmax-players=1\nmotd=apex\n' > server.properties
    rm -f /tmp/srvin && mkfifo /tmp/srvin
    ( sleep 600 > /tmp/srvin ) &
    HOLD=$!
    java -Xms512M -Xmx1200M -jar server.jar nogui < /tmp/srvin > /tmp/server.log 2>&1 &
    SPID=$!
    for i in $(seq 1 90); do grep -q 'Done (' /tmp/server.log 2>/dev/null && break; sleep 2; done
    echo stop > /tmp/srvin 2>/dev/null
    for i in $(seq 1 30); do kill -0 $SPID 2>/dev/null || break; sleep 2; done
    kill $SPID $HOLD 2>/dev/null
    if [ -f /tmp/srv/world/level.dat ]; then
      mkdir -p "$OLDPWD/run/saves"
      rm -rf "$OLDPWD/run/saves/apex-verify"
      cp -r /tmp/srv/world "$OLDPWD/run/saves/apex-verify"
      echo "world generated: $(du -sh "$OLDPWD/run/saves/apex-verify" | cut -f1), region files: $(ls "$OLDPWD/run/saves/apex-verify/region" 2>/dev/null | wc -l)"
    else
      echo "::warning::the server did not produce a world"
    fi
  fi
  cd "$PROJ" || exit 0
fi
if [ -f "$SAVE/level.dat" ]; then
  echo "save ready: $SAVE (region files: $(ls "$SAVE/region" 2>/dev/null | wc -l))"
else
  echo "::warning::no save, the client will stay on the title screen"
fi

# ------------------------------------------------------------------ 4. client
Xvfb :99 -screen 0 "${APEX_XVFB:-1280x800}"x24 > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
: > "$LOG"
QPLAY=""
[ -f "$SAVE/level.dat" ] && QPLAY="--quickPlaySingleplayer apex-verify"
if [ -n "${APEX_LAUNCH_CMD:-}" ]; then
  # a version with no Loom support is launched from an assembled runtime, not
  # from gradle: same capture, different command
  echo "launching: $APEX_LAUNCH_CMD $QPLAY"
  eval "$APEX_LAUNCH_CMD $QPLAY" > "$LOG" 2>&1 &
else
  echo "launching: gradle $RUN_TASK --args=\"$QPLAY\""
  gradle --no-daemon "$RUN_TASK" --args="$QPLAY" > "$LOG" 2>&1 &
fi
CPID=$!
trap 'kill $CPID 2>/dev/null; kill $XPID 2>/dev/null' EXIT

W=""
if [ "${APEX_GEOM_FALLBACK:-0}" = "1" ]; then
  # this version's window is not discoverable; the world wait below is what
  # tells us the client is up, so skip the window hunt entirely
  GEOM="0,0,${APEX_GEOM_WIDTH:-854},${APEX_GEOM_HEIGHT:-480}"
  X=0; Y=0
  echo "::warning::window discovery skipped; using fixed geometry $GEOM"
fi
for i in $(seq 1 900); do
  [ -n "${GEOM:-}" ] && break
  W=$(xdotool search --name "Minecraft" 2>/dev/null | head -1 || true)
  # some versions title the window differently; fall back to the biggest visible one
  if [ -z "$W" ]; then
    for cand in $(xdotool search --onlyvisible --name "." 2>/dev/null || true); do
      g=$(xdotool getwindowgeometry --shell "$cand" 2>/dev/null | grep -E "^(WIDTH|HEIGHT)=" | tr -d "A-Z=" | paste -sd+ | bc 2>/dev/null)
      [ -n "${g:-}" ] && [ "$g" -gt 600 ] && W="$cand" && break
    done
  fi
  [ -n "$W" ] && break
  sleep 2
done
if [ -z "$W" ] && [ "${APEX_GEOM_FALLBACK:-0}" = "1" ]; then
  # No window is discoverable on this version, but the client is rendering on a
  # dedicated Xvfb screen: pin the geometry to the size the client was told to
  # use and grab that rectangle. Nothing else shares the screen.
  GEOM="0,0,${APEX_GEOM_WIDTH:-854},${APEX_GEOM_HEIGHT:-480}"
  echo "::warning::no window found; using fixed geometry $GEOM"
  xwininfo -root -tree 2>/dev/null | head -40 || true
elif [ -z "$W" ]; then
  echo "::warning::no Minecraft window appeared"
  xwininfo -root -tree 2>/dev/null | head -40 || true
  tail -60 "$LOG" || true
  exit 0
fi
echo "window=$W"

# wait for the audio device, which is also the moment the mix starts
AUDIO_AT=""
for i in $(seq 1 120); do
  if grep -qi "OpenAL initialized" "$LOG"; then AUDIO_AT=$(date +%s.%N); break; fi
  sleep 1
done
if [ -n "$AUDIO_AT" ]; then echo "audio device up at $AUDIO_AT"; else echo "::warning::OpenAL never initialized - the video will be silent"; fi

# wait for the world (quickPlay logs "Time elapsed" only when it really loaded)
IN_WORLD=0
for i in $(seq 1 900); do
  if grep -qi "Time elapsed" "$LOG"; then IN_WORLD=1; break; fi
  sleep 1
done
echo "in world: $IN_WORLD"

# no window manager on the runner: windowactivate fails, so give the window the
# input focus directly (XSetInputFocus works without a WM) before any event.
if [ -z "${GEOM:-}" ]; then
  xdotool windowfocus "$W" 2>/dev/null; sleep 1
  eval "$(xdotool getwindowgeometry --shell "$W")"
  GEOM="$X,$Y,$WIDTH,$HEIGHT"
  X="${GEOM%%,*}"; rest="${GEOM#*,}"; Y="${rest%%,*}"
else
  X=0; Y=0
fi
echo "game window geometry: $GEOM (xvfb screen 1280x800)"

# ------------------------------------------------------------------ 5. frames
(
  i=0
  while :; do
    n=$(printf 'f%04d' "$i")
    scrot -o -a "$GEOM" "$FRAMES/$n.png" 2>/dev/null || break
    i=$((i+1))
    sleep 0.07
  done
) &
FPID=$!
sleep 0.4
FIRST_FRAME=$(date +%s.%N)
echo "first frame at $FIRST_FRAME"

# ------------------------------------------------------------- 6. the walk
sleep 2
# The pause screen. Escape works because the window held focus at launch; the
# clicks below are addressed in three different ways, and each still is kept so
# we can see which one the game actually received.
xdotool key Escape; sleep 6
scrot -o -a "$GEOM" "$SHOTS/still-pause${SUF}.png" 2>/dev/null || true

# The game only takes pointer events: the window must hold input focus
# (windowactivate needs a WM and there is none on the runner) and the click is
# then sent at absolute screen coordinates, window origin + offset.
click_at_raw() { # x y in window pixels, no scale mapping
  [ -n "$W" ] && xdotool windowfocus "$W" 2>/dev/null
  xdotool mousemove $((X + $1)) $((Y + $2))
  sleep 0.3
  xdotool click 1
  sleep 1
}

# The APEX screen draws its own 690x336 virtual layout scaled by its own
# uiScale, which is NOT the GUI scale. Mapping a settings coordinate with the
# GUI-scale formula put the scale-2 tab clicks at y = -4, off the window, which
# is why every scale-2 still was the MODS tab under another name.
#   gui space  : uiScale = min(1, (W/g - 24)/690, (H/g - 16 - 44)/336)
#   virtual vx : px + vx*uiScale  (px centres 690*uiScale in the gui width)
#   window     : gui * g
click_ui() { # vx vy in the 690x336 virtual space
  local vx=$1 vy=$2
  local g=${GUISCALE:-1}
  local w=$(( ${APEX_WIDTH:-854} / g )) h=$(( ${APEX_HEIGHT:-480} / g ))
  # awk, not python: the runner image does not always carry python3 and a
  # missing interpreter killed the whole capture at the first tab click
  local out
  out=$(awk -v vx="$vx" -v vy="$vy" -v w="$w" -v h="$h" -v g="$g" 'BEGIN{
    u = (w-24)/690; if ((h-16-44)/336 < u) u = (h-16-44)/336; if (u > 1) u = 1;
    px = (w/u - 690)/2; py = (h/u - 336)/2;
    printf "%d %d", (px + vx*u)*g + 0.5, (py + vy*u)*g + 0.5
  }')
  local wx=$(echo "$out" | cut -d' ' -f1) wy=$(echo "$out" | cut -d' ' -f2)
  [ -n "$W" ] && xdotool windowfocus "$W" 2>/dev/null
  xdotool mousemove $((X + wx)) $((Y + wy))
  sleep 0.3
  xdotool click 1
  sleep 1
}

click_at() { # x y  (coordinates measured at guiScale 1)
  # The GUI is laid out in a virtual resolution and scaled about the screen
  # centre, so at guiScale 2 a point measured at scale 1 maps to
  # centre + (point - centre) * 2.
  local cx=$1 cy=$2
  if [ "$GUISCALE" = "2" ]; then
    cx=$(( 427 + ($1 - 427) * 2 ))
    cy=$(( 240 + ($2 - 240) * 2 ))
  fi
  [ -n "$W" ] && xdotool windowfocus "$W" 2>/dev/null
  xdotool mousemove $((X + cx)) $((Y + cy))
  sleep 0.3
  xdotool click 1
  sleep 1
}
shot() { scrot -o -a "$GEOM" "$SHOTS/$1${SUF}.png" 2>/dev/null || true; }

# 854x480, guiScale 1, every coordinate measured on the stills
SETTINGS_BTN_X=427; SETTINGS_BTN_Y=217
TAB_Y=118
MODS_X=205; HUD_X=252; PERF_X=326; KEYS_X=391; BINDS_X=509; PROFILES_X=560
FPS_ITEM_X=148; FPS_ITEM_Y=243
BACK_X=708; BACK_Y=387

# pause screen
shot still-pause
# open the APEX settings screen. At guiScale 2 the button sits lower than the
# centre mapping predicts: 222 was measured on the scale-2 pause still.
# 207 is measured off the scale-2 pause still itself: the button's centre sits
# there, and 222 (the previous value) was below its bottom edge, so the click
# landed on nothing and the still below was the pause screen under a settings
# name. Measured, not mapped.
# the pause screen is a vanilla screen, so its button really does follow the GUI
# scale: at guiScale 2 the window is 427x240 in gui units and the button sits at
# 207 window pixels, measured off the scale-2 pause still
if [ "$GUISCALE" = "2" ]; then
  click_at_raw $SETTINGS_BTN_X 207; sleep 3
else
  click_at $SETTINGS_BTN_X $SETTINGS_BTN_Y; sleep 3
fi
# a capture that photographs the wrong screen is worse than no capture: the
# screen must say it opened before anything is shot under its name
if ! grep -q "\[APEX LAYOUT\]" /tmp/client.log 2>/dev/null; then
  click_at $SETTINGS_BTN_X $SETTINGS_BTN_Y; sleep 3
fi
if ! grep -q "\[APEX LAYOUT\]" /tmp/client.log 2>/dev/null; then
  echo "::error:: the settings screen never opened - still-settings would have been a photo of the pause screen"
  tail -20 /tmp/client.log 2>/dev/null || true
  exit 1
fi
grep "\[APEX LAYOUT\]" /tmp/client.log | tail -1
shot still-settings

# the download screen, over the world: this is the frame that shows whether the
# background is painted once (glass ordering fix) instead of twice
click_ui 316 386; sleep 4
shot still-download
xdotool key Escape; sleep 2

# walk the tabs. A click that misses leaves the previous tab on screen and the
# still then lies about what it shows, so every tab click is checked against the
# layout line in the client log and retried a few pixels either side.
click_tab() { # x  tab-name
  local x=$1 name=$2 dx
  for dx in 0 -10 10 -20 20 -30 30; do
    click_ui $(( x + dx )) $TAB_Y; sleep 1
    if grep -q "tab=[0-9](.*$name" /tmp/client.log 2>/dev/null; then
      echo "tab $name reached at x=$(( x + dx ))"
      return 0
    fi
  done
  echo "::warning::tab $name never opened"
  return 1
}
click_tab $HUD_X "HUD OVERLAYS" && shot still-hud
click_tab $PERF_X "PERFORMANCE" && shot still-performance
click_tab $KEYS_X "KEYSTROKES" && shot still-keystrokes
click_tab $BINDS_X "KEYBINDS" && shot still-keybinds
click_tab $MODS_X "MODS" && shot still-mods
# the FPS Counter item in the left column
click_ui $FPS_ITEM_X $FPS_ITEM_Y; sleep 2; shot still-fps
# back to the pause screen, then back into the world
click_ui $BACK_X $BACK_Y; sleep 2; shot still-back
xdotool key Escape; sleep 2

N=$(ls "$FRAMES"/*.png 2>/dev/null | wc -l)
echo "frames captured: $N"

# ------------------------------------------------------------------ 7. mux
if [ "$N" -gt 10 ]; then
  END=$(date +%s.%N)
  DUR=$(echo "$END - $FIRST_FRAME" | bc)
  FPS=$(echo "scale=2; $N / $DUR" | bc)
  OFF=0
  if [ -n "$AUDIO_AT" ]; then OFF=$(echo "$FIRST_FRAME - $AUDIO_AT" | bc); fi
  case "$OFF" in -*) OFF=0 ;; esac
  echo "frames=$N duration=${DUR}s fps=$FPS audio_offset=${OFF}s"
  if [ -f "$WAV" ]; then
    ffmpeg -y -framerate "$FPS" -i "$FRAMES/f%04d.png" -ss "$OFF" -i "$WAV" \
      -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest "$OUT" > /tmp/ffmpeg.log 2>&1
  else
    echo "::warning::no audio was written, muxing a silent video"
    ffmpeg -y -framerate "$FPS" -i "$FRAMES/f%04d.png" -c:v libx264 -pix_fmt yuv420p "$OUT" > /tmp/ffmpeg.log 2>&1
  fi
  if [ -f "$OUT" ]; then
    cp "$OUT" "$SHOTS/apex-record.mp4"
    echo "video: $(du -h "$OUT" | cut -f1)"
    ffprobe -v error -show_entries stream=codec_type,codec_name,width,height,duration -of default=nw=1 "$OUT" || true
  else
    echo "::warning::ffmpeg produced no file"
    tail -20 /tmp/ffmpeg.log || true
  fi
else
  echo "::warning::too few frames ($N) to build a video"
fi
if [ -f "$WAV" ]; then cp "$WAV" "$SHOTS/apex-audio.wav"; echo "audio: $(du -h "$WAV" | cut -f1)"; fi
tail -40 "$LOG" || true
exit 0
