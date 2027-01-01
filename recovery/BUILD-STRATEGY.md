# Recovered source build strategy

## Why the first build uses intermediary mappings

Vineflower reconstructed the Java source from a JAR whose Fabric manifest declared the `intermediary` mapping namespace. The source therefore references Minecraft symbols such as `net.minecraft.class_2960`, `method_60655`, and `field_...`.

The first build uses the official Fabric intermediary mapping artifact for Minecraft 1.21.11, so the source and Minecraft compile classpath use the same names. This avoids text-based replacement of overloaded method IDs, which would be unsafe.

## Pinned build baseline

- Minecraft: 1.21.11
- Java: 21
- Gradle: 9.2.1
- Fabric Loom Remap: 1.14.10
- Fabric Loader: 0.18.6
- Fabric API: 0.141.7+1.21.11
- Mappings: `net.fabricmc:intermediary:1.21.11:v2`

Loom 1.14 is the recommended line for the 1.21.11 generation. The original mod's manifest also records Fabric Loader 0.18.6+, Java 21+, Minecraft 1.21.11, Fabric Loom 1.14.10, and Gradle 9.2.1.

## Source-set layout

The initial project compiles Java files in `recovery/decompiled/` and packages non-Java resources from the same tree. This deliberately preserves the untouched decompiler output while validation is underway.

After the first successful compile, the project can be normalized into:
- `src/main/java/`
- `src/main/resources/`

The raw recovery tree should remain archived for provenance until the normalized source has been diffed and verified.

## Mixin handling

The recovered mixin targets use intermediary names. The Loom build emits a refmap named `vice-mobile.refmap.json` and applies modern Tiny Remapper-based Mixin remapping. The Mixin target and injector must still be runtime-tested in a real client.

## Mapping migration plan

After the intermediary build is green:
1. Make a complete branch snapshot and keep the 1.21.11 dependency fixed.
2. Use Loom's `migrateMappings` task to move the source to official Mojang mappings for 1.21.11.
3. Review Mixin targets, reflective lookups, string-based class/member names, and any missed references.
4. Compile the Mojang-mapped project and run client/server smoke tests.
5. Only after that consider Minecraft 26.1 or later.

Do not rename the mod ID from `vice` or any `vice-*` resource namespaces in this phase. Namespace changes can affect existing world data, packet channels, registries, and saved identifiers.
