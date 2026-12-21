#!/bin/bash
# Puts a flat world where the client looks for it, the way the Fabric capture has
# always done it: generate one with the version's own server jar.
#
#   bash scripts/make-verify-world.sh <mcver> <game-dir>
#
# Writes <game-dir>/saves/apex-verify and prints what it found. Exit 0 when the
# save is there, 1 when it could not be made; the caller decides whether that
# fails the row or is only a warning.
#
# The pause screen cannot open from the title screen, so a row with no world
# proves nothing about the mod no matter what else its log says.
set -uo pipefail
MCVER="${1:?mcver}"
GAME="${2:?game dir}"
SAVE="$GAME/saves/apex-verify"

if [ -f "$SAVE/level.dat" ]; then
  echo "save ready: $SAVE ($(find "$SAVE" -name '*.mca' 2>/dev/null | wc -l) chunk files, $(du -sh "$SAVE" 2>/dev/null | cut -f1))"
  exit 0
fi

echo "no bundled save, generating one with the $MCVER server"
SRV=/tmp/apex-srv
rm -rf "$SRV" && mkdir -p "$SRV" || exit 1
VURL=$(curl -s https://launchermeta.mojang.com/mc/game/version_manifest_v2.json | jq -r --arg v "$MCVER" '.versions[]|select(.id==$v)|.url')
if [ -z "${VURL:-}" ]; then
  echo "::warning::$MCVER is not in Mojang's version manifest, so no world can be generated"
  exit 1
fi
SURL=$(curl -s "$VURL" | jq -r '.downloads.server.url // empty')
if [ -z "$SURL" ]; then
  echo "::warning::Mojang publishes no server jar for $MCVER, so no world can be generated"
  exit 1
fi

curl -s -o "$SRV/server.jar" "$SURL"
echo "eula=true" > "$SRV/eula.txt"
printf 'level-name=world\nlevel-type=minecraft\\:flat\nlevel-seed=1\nonline-mode=false\nview-distance=4\nspawn-protection=0\nmax-players=1\nmotd=apex\n' > "$SRV/server.properties"
rm -f /tmp/srvin && mkfifo /tmp/srvin
( sleep 600 > /tmp/srvin ) &
HOLD=$!
( cd "$SRV" && java -Xms512M -Xmx1200M -jar server.jar nogui < /tmp/srvin > /tmp/server.log 2>&1 ) &
SPID=$!
for i in $(seq 1 90); do grep -q 'Done (' /tmp/server.log 2>/dev/null && break; sleep 2; done
# a fresh server writes level.dat before it writes any chunk: force the spawn
# area to disk, or the save has no region files and the client has to generate
# the world itself on load (26.x does not pre-generate the way 1.21.x did)
printf 'forceload add -32 -32 32 32\n' > /tmp/srvin 2>/dev/null
sleep 8
printf 'save-all\n' > /tmp/srvin 2>/dev/null
sleep 4
echo stop > /tmp/srvin 2>/dev/null
for i in $(seq 1 30); do kill -0 $SPID 2>/dev/null || break; sleep 2; done
kill $SPID $HOLD 2>/dev/null
wait $SPID 2>/dev/null

if [ ! -f "$SRV/world/level.dat" ]; then
  echo "::warning::the $MCVER server did not produce a world; last lines of its log:"
  tail -20 /tmp/server.log 2>/dev/null || true
  exit 1
fi

mkdir -p "$GAME/saves"
rm -rf "$SAVE"
cp -r "$SRV/world" "$SAVE"
echo "world generated: $(du -sh "$SAVE" | cut -f1), chunk files: $(find "$SAVE" -name '*.mca' 2>/dev/null | wc -l) (26.x keeps them under dimensions/, 1.21.x under region/)"
[ -f "$SAVE/level.dat" ] && exit 0
echo "::warning::the world was copied but $SAVE/level.dat is missing"
exit 1
