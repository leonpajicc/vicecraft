# ViceCraft

ViceCraft is the continuation of the original VICE Minecraft mod. It is maintained separately from the VICE game engine.

## Current recovered development baseline

The original `0.7.2-beta` Fabric JAR has been decompiled and reconstructed into a reproducible Gradle project.

- Original binary: `artifacts/vice-beta-0.7.2-auth-callback-fix.jar`
- Raw Vineflower recovery: `recovery/decompiled/` (Intermediary namespace)
- Migrated Java source: `recovery/mojang-migrated/` (official Mojang mappings)
- Recovered Java files: 116
- Recovered JSON resources: 416
- Recovered PNG resources: 297

The raw Intermediary source and original JAR are retained unchanged as recovery references.

## Build configuration

| Component | Version |
|---|---|
| Minecraft | 1.21.11 |
| Java | 21 |
| Gradle | 9.2.1 |
| Fabric Loom Remap | 1.14.10 |
| Fabric Loader | 0.18.6 |
| Fabric API | 0.141.7+1.21.11 |
| Mappings | Official Mojang mappings |

Build locally with:

```bash
gradle --no-daemon clean build
```

The build produces a remapped Fabric mod JAR and a sources JAR under `build/libs/`. GitHub Actions runs the same build for changes in the pull request. A dedicated-server startup smoke test is being added as the next validation gate.

## Compatibility policy

The recovered JAR still uses the legacy Fabric mod ID/name `vice` / `VICE`, and the existing Java packages and resource namespaces still use `vice`. This is intentional for now. Changing mod IDs, registry identifiers, network channels, or saved-data keys can break existing worlds and clients. The identity migration will be handled separately after save compatibility is mapped and tested.

## Recovery caveat

This is decompiled Java-like source, not the original authored source. Comments, formatting, and some local names cannot be recovered from bytecode. The reconstructed project has passed compilation and JAR remapping, but it still needs in-game regression testing against a disposable copy of an existing 0.7.2-beta world.

## Original artifact integrity

- SHA-256: `6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
- Original compiled classes: 412
- Original archive entries: 1,226

See [recovery/BASELINE.md](recovery/BASELINE.md) and [recovery/BUILD-STRATEGY.md](recovery/BUILD-STRATEGY.md) for implementation and validation details.
