#!/usr/bin/env bash
# Refuses to release a jar that is not the build of the commit being released.
#
#   bash scripts/release-check.sh <dir-with-jars> [expected-commit]
#
# Every jar carries apex-build.properties, written by scripts/set-version.sh before
# anything is stamped: version, minecraft, commit, dirty. A release that ships a
# jar from another commit, an older version, or a working copy with edits in it is
# the same wrong artifact with a green tick, so this fails closed and names what it
# found. The expected commit defaults to HEAD.
set -uo pipefail
cd "$(dirname "$0")/.."
DIR="${1:?directory holding the jars to release}"
WANT_COMMIT="${2:-$(git rev-parse HEAD 2>/dev/null || echo unknown)}"
VER=$(tr -d ' \n\r' < version.txt)
fail=0
shopt -s nullglob
jars=("$DIR"/*.jar)
if [ ${#jars[@]} -eq 0 ]; then
  echo "::error::no jar in $DIR, so there is nothing to release"
  exit 1
fi
for jar in "${jars[@]}"; do
  name=$(basename "$jar")
  props=$(unzip -p "$jar" apex-build.properties 2>/dev/null)
  if [ -z "$props" ]; then
    echo "::error::$name carries no apex-build.properties, so it cannot say which commit it is"; fail=1; continue
  fi
  jver=$(printf '%s\n' "$props" | sed -n 's/^version=//p')
  jcommit=$(printf '%s\n' "$props" | sed -n 's/^commit=//p')
  jdirty=$(printf '%s\n' "$props" | sed -n 's/^dirty=//p')
  if [ "$jver" != "$VER" ]; then
    echo "::error::$name says version $jver, version.txt says $VER"; fail=1
  fi
  if [ "$jcommit" != "$WANT_COMMIT" ]; then
    echo "::error::$name was built from $jcommit, this release is $WANT_COMMIT"; fail=1
  fi
  if [ "$jdirty" != "false" ]; then
    echo "::error::$name was built from a working copy with edits in it (dirty=$jdirty)"; fail=1
  fi
  [ "$fail" = 0 ] && echo "ok $name: version $jver, commit $jcommit, clean"
done
[ "$fail" = 0 ] || { echo "::error::the release was refused - the jars above are not this commit's build"; exit 1; }
echo "all ${#jars[@]} jars are the build of $WANT_COMMIT at version $VER"
