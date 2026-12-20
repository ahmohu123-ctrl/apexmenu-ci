# APEX Menu - loader builds

Source for the APEX MENU client mod, packaged as two Gradle projects so GitHub Actions can build them on a runner with enough memory.

- neoforge-1.21.1: NeoForge 21.1.80 for Minecraft 1.21.1 (moddev plugin)
- forge-1.20.1: Forge 47.2.20 for Minecraft 1.20.1 (ForgeGradle 6, official mappings)

Push to a repo and the `build` workflow produces both jars as artifacts.
