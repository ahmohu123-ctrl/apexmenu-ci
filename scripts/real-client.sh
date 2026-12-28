#!/bin/bash
# Install a real Fabric client - the official 1.21.11 jar with the real loader, not loom's
# development runtime - and launch it with our mod and real third-party mods in mods/.
#
# Why: the development runtime rejects every third-party jar (Sodium, Lithium, even Fabric
# API) because of how loom declares the game, so a frame of the mods panel taken there can
# only ever show an empty grid. A real client with a real loader accepts them, which is the
# picture a launcher-made instance gives.
#
# Usage: bash scripts/real-client.sh /tmp/real-client
set -euo pipefail

MC="${MC:-1.21.11}"
LOADER="${LOADER:-0.17.3}"
DIR="${1:-/tmp/real-client}"
MODS_DIR="${MODS_DIR:-}"

mkdir -p "$DIR/libraries" "$DIR/mods" "$DIR/assets" "$DIR/natives"
cd "$DIR"

echo "== version manifest"
curl -sf https://piston-meta.mojang.com/mc/game/version_manifest_v2.json -o manifest.json
url=$(jq -r --arg v "$MC" '.versions[] | select(.id == $v) | .url' manifest.json)
test -n "$url" || { echo "no such version: $MC"; exit 1; }
curl -sf "$url" -o version.json
asset_index=$(jq -r '.assetIndex.id' version.json)
echo "asset index: $asset_index"

echo "== client jar"
curl -sf "$(jq -r '.downloads.client.url' version.json)" -o client.jar

echo "== libraries"
jq -r '.libraries[] | select(.downloads.artifact) | "\(.downloads.artifact.path) \(.downloads.artifact.url)"' version.json > libs.txt
while read -r path u; do
   mkdir -p "libraries/$(dirname "$path")"
   [ -f "libraries/$path" ] || curl -sf "$u" -o "libraries/$path"
done < libs.txt

echo "== natives for this platform"
jq -r '.libraries[] | select(.downloads.classifiers) | .downloads.classifiers
       | to_entries[] | select(.key | test("natives-linux")) | "\(.value.path) \(.value.url)"' version.json > natives.txt
while read -r path u; do
   mkdir -p "libraries/$(dirname "$path")"
   [ -f "libraries/$path" ] || curl -sf "$u" -o "libraries/$path"
done < natives.txt

echo "== asset index (the client starts without every object, but the index is required)"
mkdir -p "assets/indexes"
[ -f "assets/indexes/$asset_index.json" ] || \
   curl -sf "$(jq -r '.assetIndex.url' version.json)" -o "assets/indexes/$asset_index.json"

echo "== assets (the client will not reach its title screen without them)"
export ASSET_INDEX="$asset_index"
python3 - <<'PYX'
import concurrent.futures, json, os, urllib.request
index = json.load(open(f"assets/indexes/{os.environ['ASSET_INDEX']}.json"))
objects = list(index["objects"].values())

def fetch(entry):
    h = entry["hash"]
    path = f"assets/objects/{h[:2]}/{h}"
    if os.path.exists(path):
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    urllib.request.urlretrieve(f"https://resources.download.minecraft.net/{h[:2]}/{h}", path)

with concurrent.futures.ThreadPoolExecutor(16) as pool:
    list(pool.map(fetch, objects))
print("assets:", len(objects))
PYX

echo "== fabric loader $LOADER"
[ -f fabric-installer.jar ] || curl -sf -o fabric-installer.jar \
   https://maven.fabricmc.net/net/fabricmc/fabric-installer/1.0.1/fabric-installer-1.0.1.jar
java -jar fabric-installer.jar client -dir "$DIR" -mcversion "$MC" -loader "$LOADER" -noprofile

echo "== our mod, plus whatever real jars the caller staged"
if [ -n "$MODS_DIR" ] && [ -d "$MODS_DIR" ]; then
   cp "$MODS_DIR"/*.jar mods/ 2>/dev/null || true
fi

CP="$(find libraries -name '*.jar' | tr '\n' ':')client.jar"
echo "== launching"
exec java -Xmx1G \
   -Djava.library.path="$DIR/natives" \
   -Dfabric.gameJarPath="$DIR/client.jar" \
   -cp "$CP" \
   net.fabricmc.loader.impl.launch.knot.KnotClient \
   --gameDir "$DIR" --assetsDir "$DIR/assets" --assetIndex "$asset_index" \
   --version "$MC" --accessToken 0 --username Player
