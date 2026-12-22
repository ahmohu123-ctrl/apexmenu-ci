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

## Version audit, 22 Dec 2026: which tree builds what

Declared Minecraft version, read from each tree's manifest, against the folder name:

| tree | manifest says | folder says | match |
|---|---|---|---|
| fabric-1.21.1 | ~1.21.1 | 1.21.1 | yes |
| fabric-1.21.11 | ~1.21.11 | 1.21.11 | yes |
| fabric-26.1.2 | ~26.1.2 | 26.1.2 | yes |
| fabric-26.3 | ~26.3 | 26.3 | yes |
| fabric-26.4.1 | ~26.4.1 | 26.4.1 | yes |
| forge-1.21.1 | [52,) | 1.21.1 | yes |
| forge-1.21.11 | [61,) | 1.21.11 | yes |
| forge-26.1.2 | [64,) | 26.1.2 | yes |
| forge-26.3 | [66,) | 26.3 | yes |
| forge-26.4.1 | [68,) | 26.4.1 | yes |
| neoforge-1.21.1 | [21.1.0,) | 1.21.1 | yes |
| neoforge-1.21.11 | [21.11.0,) | 1.21.11 | yes |
| neoforge-26.1.2 | [26.1.2,) | 26.1.2 | yes |
| neoforge-26.3 | [26.3,) | 26.3 | yes |
| neoforge-26.4.1 | [26.4.1,) | 26.4.1 | yes |
| fabric-1.20.1 | - | 1.20.1 | not built, not shipped |
| forge-1.20.1 | - | 1.20.1 | not built, not shipped |

Every shipped tree declares the Minecraft version its folder names. The problem is
one level down, in the local gradle files of three trees:

- `fabric-26.1.2/build.gradle` and `fabric-26.3/build.gradle` both declare
  `com.mojang:minecraft:26.4.1`, and `forge-26.3/build.gradle` declares
  `net.minecraftforge:forge:26.4.1-68.0.1`. A local `gradle build` in any of those
  three produces a jar compiled against 26.4.1 under a 26.1.2 or 26.3 name.
- Changing the coordinates does not fix it here: `fabric-26.3` with 26.3 fails at
  "Failed to remap minecraft" (the identity mapping in that tree only works for the
  unobfuscated 26.4.1 client), and `forge-26.3` with 26.3-66.1.13 fails in the
  Forge mavenizer step. Both need a working mappings setup that this box does not
  have.
- What ships is unaffected: `build.yml` builds every loader tree through
  `runtime-loader.py` + `build-loader.sh` with the matrix version (26.1.2 -> forge
  64.1.8 / neoforge 26.1.2.130, 26.3 -> forge 66.1.13 / neoforge 26.3.0.119), so the
  released jar is built against the right Minecraft version. The gradle files are a
  local-dev path only, and today that path lies about the version in those three trees.

Rule that follows: do not judge a loader tree by a local `gradle build`. The CI path
is the one that produces a release, and its version comes from the matrix.

## The three trees with no local gradle build

`fabric-26.1.2`, `fabric-26.3` and `forge-26.3` have no `build.gradle` by design.
Their local gradle files compiled against Minecraft 26.4.1 while the trees are named
26.1.2 and 26.3, so a local build produced a wrong-version jar under a good name.
They were deleted rather than annotated. Releases for these trees come from CI
through the runtime path (`build.yml` -> `runtime-loader.py` + `build-loader.sh`).
Anyone who needs a local build generates a correct one; nobody inherits a wrong one.
