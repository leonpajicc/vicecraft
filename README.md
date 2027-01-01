# ViceCraft

ViceCraft is the continuation of the original VICE Minecraft mod. It is maintained separately from the VICE game engine.

## Recovery status

The 0.7.2-beta binary has been decompiled with Vineflower 1.12.0. The recovered output is committed under [`recovery/decompiled/`](recovery/decompiled/).

Recovered output currently includes:
- 116 Java source files (inner and anonymous classes are generally reconstructed inside their enclosing source files)
- 416 JSON resource files
- 297 PNG resource files
- Fabric metadata and mixin configuration

The original JAR is preserved at `artifacts/vice-beta-0.7.2-auth-callback-fix.jar`.

## Important build limitation

This is a best-effort decompilation, not the original authored source. Minecraft references remain in the intermediary namespace (for example, `net.minecraft.class_2960`), and the original Gradle/Loom build files were not present in the JAR. The recovered files are therefore **not yet a verified, buildable source project**.

Next engineering steps:
1. Remap intermediary Minecraft symbols against the exact 1.21.11 Yarn mappings.
2. Reconstruct Gradle + Fabric Loom configuration and exact dependencies.
3. Compile the recovered code and resolve decompiler/remapping issues.
4. Test the mod against a disposable copy of a 0.7.2-beta world.
5. Only then migrate identifiers and namespaces from legacy VICE to ViceCraft, preserving save compatibility.

## Verified baseline

- Artifact version: `0.7.2-beta`
- Minecraft: `1.21.11`
- Fabric Loader: `0.18.6+`
- Java: `21+`
- Compiled class files in original JAR: `412`
- Original JAR archive entries: `1,226`
- Original JAR SHA-256: `6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
- Legacy Fabric mod ID/name in the artifact: `vice` / `VICE`

See [recovery/BASELINE.md](recovery/BASELINE.md) for the inspected metadata and package inventory.

## Project rules

- Keep ViceCraft independent from the VICE game engine.
- Preserve the original 0.7.2-beta artifact as an immutable recovery baseline.
- Do not change the mod ID or resource namespaces until compatibility implications for existing worlds and saves are understood.
- Treat decompiler output as recovered source requiring review and validation, not as the original authored source.
