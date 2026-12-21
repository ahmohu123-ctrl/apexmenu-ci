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
MCVER="${TREE#*-}"
LOADER="${TREE%%-*}"

# The runtime directory also holds the installer's own tooling jars. Their
# shaded com.google.gson.JsonElement (installertools) is older than the one the
# game runs with, and on the classpath it wins: the tree then fails to compile
# against an API nobody will load at runtime. Only the game's libraries belong on
# this classpath.
CP=$(find "$WORK/libraries" -name "*.jar" \
      | grep -v -- "-shim.jar" \
      | grep -v -- "installertools" \
      | grep -v -- "/installer-" \
      | grep -v -- "-fatjar.jar" \
      | tr '\n' ':')

# The 26.x loader client jars are class file 69 (Java 25), and a Java 21 javac
# refuses to read them ("cannot access Minecraft"). javac 25 reads them and still
# writes 21 bytecode, which is what mixin 0.8.7 accepts. Prefer a 25 javac when
# the machine has one; on a runner JAVA_HOME is the setup-java version.
pick_javac() {
  for c in "${JAVA_HOME_25_X64:-}/bin/javac" "${JAVA_HOME:-}/bin/javac" \
           /usr/lib/jvm/temurin-25*/bin/javac /usr/lib/jvm/java-25*/bin/javac; do
    [ -x "$c" ] || continue
    v=$("$c" -version 2>&1 | sed -E 's/.* ([0-9]+).*/\1/')
    [ "${v:-0}" -ge 25 ] && { echo "$c"; return; }
  done
  command -v javac
}
JAVAC=$(pick_javac)
echo "javac: $JAVAC ($("$JAVAC" -version 2>&1))"

CLS=/tmp/build-$(basename "$TREE")
rm -rf "$CLS"; mkdir -p "$CLS" "$OUT"
"$JAVAC" --release 21 -nowarn -proc:none -d "$CLS" -cp "$CP" $(find "$TREE/src/main/java" -name "*.java")
cp -r "$TREE/src/main/resources/." "$CLS/"
# one number: read it, never type it
VER=$(tr -d ' \n\r' < "$(dirname "$0")/../version.txt")
# the name the product uses everywhere else: apexmenu-<mcver>-<loader>-<version>.jar
JAR="$OUT/apexmenu-$MCVER-$LOADER-$VER.jar"
MF=/tmp/manifest-$(basename "$TREE").mf
printf 'Manifest-Version: 1.0\n' > "$MF"
# Forge reads the mixin config list from the manifest; NeoForge reads the toml
if [ -f "$TREE/src/main/resources/apexmenu.mixins.json" ]; then
  printf 'MixinConfigs: apexmenu.mixins.json\n' >> "$MF"
fi
printf '\n' >> "$MF"
rm -f "$OUT"/*.jar
jar cfm "$JAR" "$MF" -C "$CLS" .
echo "built $JAR"
