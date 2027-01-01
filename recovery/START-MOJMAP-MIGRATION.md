# Trigger Mojang mapping migration

This marker triggers `.github/workflows/migrate-to-mojmap.yml` on the recovery branch.

The workflow:
- keeps the original intermediary-decompiled tree unchanged;
- migrates a separate copy to official Mojang mappings for Minecraft 1.21.11;
- switches the Gradle source set to the migrated copy;
- compiles and remaps the mod;
- commits the Mojang-mapped tree only if the full build succeeds.

The legacy mod ID and namespaces are intentionally preserved during this migration.
