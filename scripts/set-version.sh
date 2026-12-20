#!/usr/bin/env bash
# One version number for the whole product, stamped from version.txt into every
# place that carries it: the manifest the loader reads, the mod's own VERSION, the
# gradle build, the mods.toml, and the jar name the build script writes.
# CI runs this before every build, so the number can never drift from the file.
set -euo pipefail
cd "$(dirname "$0")/.."
VER=$(tr -d ' \n\r' < version.txt)
[ -n "$VER" ] || { echo "::error::version.txt is empty"; exit 1; }

for tree in fabric-* forge-* neoforge-*; do
  [ -d "$tree" ] || continue
  # the Minecraft version this tree is built against: fabric-26.4.1 -> 26.4.1
  MCVER="${tree#*-}"

  fmj="$tree/src/main/resources/fabric.mod.json"
  [ -f "$fmj" ] && sed -i -E "s/(\"version\"[[:space:]]*:[[:space:]]*\")[^\"]*(\")/\1$VER\2/" "$fmj"

  mt="$tree/src/main/resources/META-INF/mods.toml"
  [ -f "$mt" ] && sed -i -E "s/^version=\"[^\"]*\"/version=\"$VER\"/" "$mt"

  mt2="$tree/src/main/resources/META-INF/neoforge.mods.toml"
  [ -f "$mt2" ] && sed -i -E "s/^version=\"[^\"]*\"/version=\"$VER\"/" "$mt2"

  g="$tree/build.gradle"
  [ -f "$g" ] && sed -i -E "s/^version = '[^']*'/version = '$VER'/" "$g"

  am="$tree/src/main/java/com/apex/menu/ApexMenu.java"
  if [ -f "$am" ]; then
    sed -i -E "s/(public static final String VERSION = \")[^\"]*(\";)/\1$VER\2/" "$am"
    sed -i -E "s/(public static final String MC = \")[^\"]*(\";)/\1$MCVER\2/" "$am"
    # one number only: no second product version beside it
    sed -i -E "/public static final String PRODUCT = /d" "$am"
    sed -i -E "s/ApexMenu\.PRODUCT/ApexMenu.VERSION/g" "$am"
    for f in "$tree/src/main/java/com/apex/menu"/*.java; do
      sed -i -E "s/ApexMenu\.PRODUCT/ApexMenu.VERSION/g" "$f"
    done
  fi
done

# the jar name the 26.x build script writes
sed -i -E "s/apexmenu-\\\$MCVER-[0-9][^.\"]*\\.jar/apexmenu-\$MCVER-$VER.jar/" scripts/build-2641.sh || true
echo "stamped version $VER"
