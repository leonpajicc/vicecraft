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

The build produces a remapped Fabric mod JAR and a sources JAR under `build/libs/`. GitHub Actions runs the same build and a dedicated-server startup smoke test for changes in the pull request.

## Validation status

The recovered code has passed:
- Java compilation of all 116 recovered classes
- resource processing and normal JAR packaging
- sources JAR packaging
- Loom `remapJar`
- dedicated-server startup on Minecraft 1.21.11 with Fabric Loader 0.18.6
- Fabric Loader discovery of 43 mods, including the ViceCraft/Vice modules
- VICE Core, Mobile, Economy, Identity, Tax, Shops, Property, Justice, Protection, and Stock main entrypoint initialization
- Minecraft server ready state: `Done (4.760s)!`

Still pending:
- client launch and runtime verification of the mobile inventory screen mixin
- regression testing against a disposable copy of an existing 0.7.2-beta world/save
- end-to-end feature tests across the mod systems

## Compatibility policy

The recovered JAR still uses the legacy Fabric mod ID/name `vice` / `VICE`, and the existing Java packages and resource namespaces still use `vice`. This is intentional for now. Changing mod IDs, registry identifiers, network channels, or saved-data keys can break existing worlds and clients. The identity migration will be handled separately after save compatibility is mapped and tested.

## Recovery caveat

This is decompiled Java-like source, not the original authored source. Comments, formatting, and some local names cannot be recovered from bytecode. Compilation and dedicated-server startup are verified, but a real client and existing-world regression test have not yet been performed.

## Original artifact integrity

- SHA-256: `6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
- Original compiled classes: 412
- Original archive entries: 1,226

See [recovery/BASELINE.md](recovery/BASELINE.md) and [recovery/BUILD-STRATEGY.md](recovery/BUILD-STRATEGY.md) for implementation and validation details.
