# What this box can and cannot build

Measured 22 Dec 2026, on the build box, not on the player's machine.

## NeoForge trees: not buildable here

`neoforge-1.21.11` is a tree that has produced a jar before. Built untouched today,
it fails before compiling anything:

    Execution failed for task ':createMinecraftArtifacts'
    > Process 'command '/tmp/jdk21/bin/java'' finished with non-zero exit value 1

`neoforge-26.3` fails the same way. `createMinecraftArtifacts` is the NeoForge
Gradle plugin fetching and decompiling Minecraft; it needs network and a long
first run, and it is not a source problem. So: **NeoForge builds happen in CI.**
This box is only used for the trees it can already handle (Fabric, Forge).

## forge-26.3 does not build what its name says

`forge-26.3/build.gradle` depends on `net.minecraftforge:forge:26.4.1-68.0.1`.
The tree named 26.3 builds a 26.4.1 mod. Copying it into another tree would
produce a jar for the wrong Minecraft version under the right name, which is worse
than having no jar.

## Trees with no build files at all

`forge-26.1.2` and `neoforge-26.1.2` contain `src/` and nothing else: no
`build.gradle`, no `settings.gradle`, no `gradle.properties`. They cannot be built
or booted by any change to their resources. Recreating them needs the exact Forge
and NeoForge artifact versions for Minecraft 26.1.2, which are not recorded
anywhere in this repo.
