#!/bin/bash
# APEX MENU restore: reinstalls the build toolchain and unzips this source tree.
set -e
mkdir -p /tmp/tc && cd /tmp/tc
[ -x /tmp/tc/jdk25/bin/javac ] || { curl -sL -o jdk25.tar.gz "https://api.adoptium.net/v3/binary/latest/25/ga/linux/x64/jdk/hotspot/normal/eclipse"; mkdir -p jdk25; tar xzf jdk25.tar.gz -C jdk25 --strip-components=1; }
[ -x /tmp/tc/jdk21/bin/javac ] || { curl -sL -o jdk21.tar.gz "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"; mkdir -p jdk21; tar xzf jdk21.tar.gz -C jdk21 --strip-components=1; }
[ -x /tmp/tc/gradle-9.9.4/bin/gradle ] || { curl -sL -o gradle.zip "https://services.gradle.org/distributions/gradle-9.9.4-bin.zip"; unzip -oq gradle.zip; }
echo "toolchain ready. build with:"
echo "  cd <this dir> && JAVA_HOME=/tmp/tc/jdk25 PATH=/tmp/tc/jdk25/bin:\$PATH /tmp/tc/gradle-9.9.4/bin/gradle --no-daemon -Dorg.gradle.workers.max=1 build"
