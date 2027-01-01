# ViceCraft

ViceCraft is the continuation of the original VICE Minecraft mod. It is maintained separately from the VICE game engine to avoid the shared name.

## Current baseline

The first supplied build artifact is `artifacts/vice-0.7.2-beta.jar`. Its embedded Fabric metadata identifies it as mod version `0.7.2-beta`, targeting Minecraft `1.21.11`, Fabric Loader `0.18.6+`, Fabric API, and Java 21+.

This JAR is a compiled distribution artifact, not the editable source project. The repository will need the original Gradle/source tree before it can become a complete source repository or support normal code-level development. The current artifact still carries the legacy mod ID/name `vice` / `VICE`; the source migration to `vicecraft` should be made in the source project and then rebuilt.

## Repository direction

- Project name: ViceCraft
- Platform: Minecraft Java Edition
- Mod loader: Fabric
- Current known target: Minecraft 1.21.11
- Current supplied build: 0.7.2-beta
