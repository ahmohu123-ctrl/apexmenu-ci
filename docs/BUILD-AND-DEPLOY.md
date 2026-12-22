# Building the mod for the client, and the trap that eats an evening

Build one loader:

    cd fabric-1.21.11
    JAVA_HOME=/tmp/jdk PATH=/tmp/jdk/bin:/tmp/gradle/gradle-9.9.4/bin:$PATH \
      gradle --no-daemon --init-script ../scripts/mirror.gradle build -x test \
      -Dorg.gradle.java.installations.paths=/tmp/jdk21,/tmp/jdk

The jar lands in `fabric-1.21.11/build/libs/`.

## The launcher re-installs the mod on every launch

Copying the new jar into the game profile's `mods/` folder is not enough, and it looks like
the build is not taking effect: the launcher restores the mod from its own
`assets/mods/` folder at launch, overwriting whatever was in the profile. Three builds in a
row came out pixel-identical because of this.

Copy into all three places:

1. `assets/mods/apexmenu-<mc>-<version>.jar` in the launcher checkout
2. `assets/mods/index.json` - the entry is nested: `["1.21.11"]["fabric"]["sha1"]` and
   `["1.21.11"]["fabric"]["size"]`. A flat `"1.21.11.fabric.sha1"` key does nothing.
3. the profile's `mods/` folder, for a run that skips the install step

## Tie a screenshot to a build

`ApexMenu.BUILD` is printed with the `[APEX LAYOUT]` line. Bump it on every build, then a
frame is evidence only when the log line next to it carries the same stamp:

    [APEX LAYOUT] screen=480x300 ... build=b2026-12-22-0812 cls=...

Also printed, for judging a frame without guessing:

- `[APEX FOOTER] saveW=104 labelW=47 resetW=70 backW=62 sideW=96`
- `[APEX WIDTH] measured=.. drawn=..` for any Arabic line whose measured width is off
