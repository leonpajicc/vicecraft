# Recovered source build strategy

## Recovery and mapping layout

The supplied Fabric JAR was compiled in Fabric's Intermediary namespace. Vineflower 1.12.0 reconstructed Java source that refers to names such as `net.minecraft.class_2960`, `method_60655`, and `field_...`.

Two source trees are intentionally retained:
- `recovery/decompiled/`: raw Intermediary decompiler output; preserved as the recovery reference.
- `recovery/mojang-migrated/`: Java source migrated by Fabric Loom to official Mojang mappings for the same Minecraft version.

Resources remain under `recovery/decompiled/`, and Gradle compiles Java files from the migrated source tree.

## Pinned build baseline

- Minecraft: 1.21.11
- Java: 21
- Gradle: 9.2.1
- Fabric Loom Remap: 1.14.10
- Fabric Loader: 0.18.6
- Fabric API: 0.141.7+1.21.11
- Mappings: `loom.officialMojangMappings()`

## Build validation

The following stages passed in GitHub Actions:
- Java compilation of all recovered Java sources
- Resource processing
- normal JAR creation
- source JAR creation
- Loom `remapJar` packaging

The output distribution retained the original `vice` mod ID and legacy resources. A dedicated-server startup smoke test is the next validation stage; compile success alone does not prove every runtime entrypoint or mixin is sound.

## Mixin handling

The recovered mobile inventory mixin was migrated to Mojang types and method names:
- `Screen` target class
- `render` tail injection
- `GuiGraphics` render context
- inventory and creative inventory screen type checks

The obsolete explicit refmap entry was removed. Loom 1.14's default Mixin remapping is used during the remap task. Client runtime behavior still needs an actual client test.

## Compatibility policy

Do not rename the mod ID from `vice` or any `vice-*` resource namespaces yet. Namespaces can affect world data, registries, packet channels, and saved identifiers. The VICE-to-ViceCraft identity migration is a separate compatibility project and should follow testing on a copy of a real 0.7.2-beta save.

## Future Minecraft upgrade

Keep Minecraft at 1.21.11 until the recovered 0.7.2 behavior and save compatibility are validated. Later upgrades should be isolated from the decompilation and mapping recovery work.
