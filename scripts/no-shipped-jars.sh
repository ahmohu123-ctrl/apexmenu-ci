#!/usr/bin/env bash
# A jar committed under build/libs is a jar nobody built in this run. The upload
# glob would ship it next to the fresh one, and whoever downloads the artifact can
# pick up the old build - the same wrong artifact, arriving with a green tick.
# Fail closed, and say which file did it.
set -euo pipefail
cd "$(dirname "$0")/.."
FOUND=$(git ls-files '*build/libs/*.jar' || true)
if [ -n "$FOUND" ]; then
  echo "::error::the checkout carries built jars, so an artifact could ship an old build:"
  echo "$FOUND"
  exit 1
fi
echo "no jar is committed under build/libs"
