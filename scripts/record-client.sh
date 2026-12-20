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
rm -f "$FRAMES"/*.png "$WAV" "$OUT"

# ---------------------------------------------------------------- 1. GUI size
seed='version:3955
guiScale:1
overrideWidth:854
overrideHeight:480
onboardAccessibility:false
tutorialStep:none
skipMultiplayerWarning:true
narrator:0
pauseOnLostFocus:false'
for d in run runs/client run-client; do
  mkdir -p "$d"
  printf '%s\n' "$seed" > "$d/options.txt"
done
echo "options.txt pinned to 854x480 guiScale 1"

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
Xvfb :99 -screen 0 1280x800x24 > /tmp/xvfb.log 2>&1 &
XPID=$!
sleep 3
: > "$LOG"
QPLAY=""
[ -f "$SAVE/level.dat" ] && QPLAY="--quickPlaySingleplayer apex-verify"
echo "launching: gradle $RUN_TASK --args=\"$QPLAY\""
gradle --no-daemon "$RUN_TASK" --args="$QPLAY" > "$LOG" 2>&1 &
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

# wait for the audio device, which is also the moment the mix starts
AUDIO_AT=""
for i in $(seq 1 120); do
  if grep -qi "OpenAL initialized" "$LOG"; then AUDIO_AT=$(date +%s.%N); break; fi
  sleep 1
done
if [ -n "$AUDIO_AT" ]; then echo "audio device up at $AUDIO_AT"; else echo "::warning::OpenAL never initialized - the video will be silent"; fi

# wait for the world (quickPlay logs "Time elapsed" only when it really loaded)
IN_WORLD=0
for i in $(seq 1 120); do
  if grep -qi "Time elapsed" "$LOG"; then IN_WORLD=1; break; fi
  sleep 1
done
echo "in world: $IN_WORLD"

# no window manager on the runner: windowactivate fails, so give the window the
# input focus directly (XSetInputFocus works without a WM) before any event.
xdotool windowfocus "$W" 2>/dev/null; sleep 1
eval "$(xdotool getwindowgeometry --shell "$W")"
GEOM="$X,$Y,$WIDTH,$HEIGHT"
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
scrot -o -a "$GEOM" "$SHOTS/still-pause.png" 2>/dev/null || true

# target: the green APEX CLIENT SETTINGS button, window-relative 427,217
# (854x480, guiScale 1, measured on still-pause.png)
CLICK_X=427; CLICK_Y=217

# (1) focused window + absolute pointer
xdotool windowfocus "$W" 2>/dev/null; sleep 1
xdotool mousemove $((X+CLICK_X)) $((Y+CLICK_Y)); sleep 0.3
xdotool click 1; sleep 4
scrot -o -a "$GEOM" "$SHOTS/still-settings-abs.png" 2>/dev/null || true

# (2) window-addressed (XSendEvent, needs no WM and no focus)
xdotool mousemove --window "$W" $CLICK_X $CLICK_Y; sleep 0.3
xdotool click --window "$W" 1 2>/dev/null || xdotool click 1; sleep 4
scrot -o -a "$GEOM" "$SHOTS/still-settings-win.png" 2>/dev/null || true

# (3) keyboard, as a last resort on the same frame
xdotool key Tab; sleep 1
xdotool key Tab; sleep 2
xdotool key Return; sleep 5
scrot -o -a "$GEOM" "$SHOTS/still-settings.png" 2>/dev/null || true

xdotool key Escape; sleep 1
kill $FPID 2>/dev/null
sleep 0.5

# did any of the three change the picture?
for f in still-settings-abs still-settings-win still-settings; do
  if [ -f "$SHOTS/$f.png" ] && [ -f "$SHOTS/still-pause.png" ]; then
    if cmp -s "$SHOTS/$f.png" "$SHOTS/still-pause.png"; then echo "$f: identical to pause"; else echo "$f: DIFFERS from pause"; fi
  fi
done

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
