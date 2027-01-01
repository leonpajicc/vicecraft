# ViceCraft

ViceCraft is the continuation of the original VICE Minecraft mod. It is a separate project from the VICE game engine.

## Recovery status

This repository currently contains the recovery tooling and verified baseline notes. It does **not** yet contain recovered Java source. The supplied 0.7.2-beta artifact is a compiled Fabric JAR, not a source project.

The original JAR must be placed at:

`artifacts/vice-beta-0.7.2-auth-callback-fix.jar`

Then run:

```bash
./scripts/decompile-0.7.2.sh
```

The script uses Vineflower to produce a first-pass Java reconstruction in `recovery/decompiled/`. Decompiled output is a best-effort reconstruction: names, comments, formatting, and some source-level constructs may differ from the original. It must be reviewed, mapped from Minecraft intermediary names, and tested before it becomes the maintained source tree.

## Verified baseline

- Artifact version: `0.7.2-beta`
- Minecraft: `1.21.11`
- Fabric Loader: `0.18.6+`
- Java: `21+`
- Compiled classes: `412`
- Archive entries: `1,226`
- Legacy Fabric mod ID/name in the artifact: `vice` / `VICE`

See [recovery/BASELINE.md](recovery/BASELINE.md) for the inspected metadata and package inventory.

## Project rules

- Keep ViceCraft independent from the VICE game engine.
- Preserve the original 0.7.2-beta artifact as an immutable recovery baseline.
- Do not change the mod ID or resource namespaces until compatibility implications for existing worlds and saves are understood.
- Treat decompiler output as recovered source requiring verification, not as the original authored source.
