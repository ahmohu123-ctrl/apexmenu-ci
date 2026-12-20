#!/bin/bash
# Builds a Forge/NeoForge tree with javac against an assembled loader runtime.
#
#   bash scripts/build-loader.sh <tree> <runtime-workdir> [outdir]
#
# ForgeGradle 6.0.54 cannot emit the mapped artifact for 1.21.11 (it dies on a
# duplicate mcp/client/Start.class entry while writing the mapped jar), and the
# 26.x trees need moddev's own levers. Both loaders run Minecraft under official
# names, so the tree compiles straight against the runtime jars the installer
# produced - the same way the fabric trees are built here.
set -euo pipefail
TREE="${1:?tree}"
WORK="${2:?runtime workdir}"
OUT="${3:-$TREE/build/libs}"
CP=$(find "$WORK/libraries" -name "*.jar" | grep -v -- "-shim.jar" | tr '\n' ':')
CLS=/tmp/build-$(basename "$TREE")
rm -rf "$CLS"; mkdir -p "$CLS" "$OUT"
javac --release 21 -nowarn -proc:none -d "$CLS" -cp "$CP" $(find "$TREE/src/main/java" -name "*.java")
cp -r "$TREE/src/main/resources/." "$CLS/"
# one number: read it, never type it
VER=$(tr -d ' \n\r' < "$(dirname "$0")/../version.txt")
JAR="$OUT/$(basename "$TREE")-$VER.jar"
MF=/tmp/manifest-$(basename "$TREE").mf
printf 'Manifest-Version: 1.0\n' > "$MF"
# Forge reads the mixin config list from the manifest; NeoForge reads the toml
if [ -f "$TREE/src/main/resources/apexmenu.mixins.json" ]; then
  printf 'MixinConfigs: apexmenu.mixins.json\n' >> "$MF"
fi
printf '\n' >> "$MF"
jar cfm "$JAR" "$MF" -C "$CLS" .
echo "built $JAR"
