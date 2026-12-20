#!/bin/bash
# Builds a 26.x tree with javac alone.
#
# 26.x is unobfuscated and Fabric Loom has no mappings for it, so the tree is
# compiled straight against the Mojang client jar with the loader and mixin on
# the classpath. No remapping step: the jar the game gets is already in the
# names the game uses.
#
#   bash scripts/build-2641.sh [version] [tree]
set -euo pipefail
MCVER="${1:-26.4.1}"
TREE="${2:-fabric-$MCVER}"
WORK=/tmp/apex-build-$MCVER
mkdir -p "$WORK/libs" "$WORK/out" "$TREE/build/libs"

say() { echo "[build $MCVER] $*"; }

VURL=$(curl -s https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | jq -r --arg v "$MCVER" '.versions[]|select(.id==$v)|.url')
if [ -z "$VURL" ] || [ "$VURL" = "null" ]; then echo "::error::no such Minecraft version: $MCVER"; exit 1; fi
curl -s "$VURL" -o "$WORK/$MCVER.json"
CLIENT_URL=$(jq -r '.downloads.client.url' "$WORK/$MCVER.json")
CLIENT_SIZE=$(jq -r '.downloads.client.size' "$WORK/$MCVER.json")
say "client jar: $CLIENT_SIZE bytes"
curl -s "$CLIENT_URL" -o "$WORK/libs/minecraft-client.jar"
GOT=$(stat -c%s "$WORK/libs/minecraft-client.jar")
[ "$GOT" = "$CLIENT_SIZE" ] || { echo "::error::client jar is $GOT bytes, expected $CLIENT_SIZE"; exit 1; }

get() { # url, target-name, [fallback url]
  if [ -s "$WORK/libs/$2" ]; then return; fi
  for u in "$1" "${3:-}"; do
    [ -n "$u" ] || continue
    for attempt in 1 2 3; do
      if curl -sfL --retry 2 --retry-delay 3 "$u" -o "$WORK/libs/$2" && [ -s "$WORK/libs/$2" ]; then return; fi
      echo "retry $attempt for $2 from $u"
      sleep 3
    done
  done
  echo "::error::could not fetch $2 from $1"
  exit 1
}
get "https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar" fabric-loader.jar
get "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar" sponge-mixin.jar
get "https://maven.fabricmc.net/net/fabricmc/intermediary/0.0.0/intermediary-0.0.0.jar" intermediary.jar
get "https://repo1.maven.org/maven2/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar" asm.jar "https://maven.fabricmc.net/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar"
get "https://repo1.maven.org/maven2/org/ow2/asm/asm-analysis/9.10.1/asm-analysis-9.10.1.jar" asm-analysis.jar "https://maven.fabricmc.net/org/ow2/asm/asm-analysis/9.10.1/asm-analysis-9.10.1.jar"
get "https://repo1.maven.org/maven2/org/ow2/asm/asm-commons/9.10.1/asm-commons-9.10.1.jar" asm-commons.jar "https://maven.fabricmc.net/org/ow2/asm/asm-commons/9.10.1/asm-commons-9.10.1.jar"
get "https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.10.1/asm-tree-9.10.1.jar" asm-tree.jar "https://maven.fabricmc.net/org/ow2/asm/asm-tree/9.10.1/asm-tree-9.10.1.jar"
get "https://repo1.maven.org/maven2/org/ow2/asm/asm-util/9.10.1/asm-util-9.10.1.jar" asm-util.jar "https://maven.fabricmc.net/org/ow2/asm/asm-util/9.10.1/asm-util-9.10.1.jar"
get "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar" gson.jar "https://maven.fabricmc.net/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar"
get "https://repo1.maven.org/maven2/org/joml/joml/1.10.8/joml-1.10.8.jar" joml.jar "https://maven.fabricmc.net/org/joml/joml/1.10.8/joml-1.10.8.jar"
get "https://libraries.minecraft.net/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar" brigadier.jar
get "https://repo1.maven.org/maven2/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar" jspecify.jar "https://maven.fabricmc.net/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar"
get "https://repo1.maven.org/maven2/it/unimi/dsi/fastutil/8.5.15/fastutil-8.5.15.jar" fastutil.jar "https://maven.fabricmc.net/it/unimi/dsi/fastutil/8.5.15/fastutil-8.5.15.jar"
get "https://libraries.minecraft.net/com/mojang/datafixerupper/9.0.19/datafixerupper-9.0.19.jar" datafixerupper.jar

rm -rf "$WORK/out"; mkdir -p "$WORK/out"
say "compiling $(find "$TREE/src/main/java" -name '*.java' | wc -l) source files"
javac --release 25 -encoding UTF-8 -nowarn -d "$WORK/out" -cp "$WORK/libs/*" $(find "$TREE/src/main/java" -name '*.java')
cp -r "$TREE/src/main/resources/." "$WORK/out/"

# the jar name comes from version.txt, never typed here
VER=$(tr -d ' \n\r' < "$(dirname "$0")/../version.txt")
JAR="$TREE/build/libs/apexmenu-$MCVER-$VER.jar"
( cd "$WORK/out" && jar --create --file "$WORK/apexmenu.jar" . )
cp "$WORK/apexmenu.jar" "$JAR"
say "jar: $JAR ($(stat -c%s "$JAR") bytes)"
unzip -l "$JAR" | tail -3
