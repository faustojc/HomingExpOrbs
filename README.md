# Homing Exp Orbs
A Minecraft mod which makes experience orbs fly towards you, for Forge 1.20.1 (47.x).
https://www.curseforge.com/minecraft/mc-mods/homing-exp-orbs

The Forge 1.12.2 version is in the git history before the 1.20.1 port.

## Building
Requires JDK 17 (point `JAVA_HOME` at it; Gradle 8.8 does not run on newer JDKs).

    ./gradlew build

The jar is written to `build/libs/HomingExpOrbs-1.20.1-<version>.jar`.

## Notes
* Experience orbs that were already saved in the world before the mod was installed stay vanilla orbs.
* `/summon minecraft:experience_orb` reports a failure although the homing orb is spawned, because the vanilla orb is replaced.

Changelog 1.20.1 port
* Ported to Forge 1.20.1 (ForgeGradle 6, Java 17, official mappings)
* Orb merging and Mending work as in vanilla 1.20
* Fixed orb position becoming invalid when spawning directly above the player

Changelog v1.1
* Bugfixes:
   * Particle spawnrate is now fps independent
   * Fixed orb trajectory launch angle
   * Fixed boundingboxes offset

* Cosmetics:
   * Shorter particle trail
   * Increased maximal orb speed from 1 to 1.5
   * Reduced orb light level from 8 to 3
   * Changed particle starting frame
