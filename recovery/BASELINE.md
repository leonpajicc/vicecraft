# ViceCraft 0.7.2-beta recovery baseline

## Original artifact

- Uploaded artifact: `vice-beta-0.7.2-auth-callback-fix.jar`
- SHA-256: `6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
- Archive entries: 1,226
- Compiled `.class` files: 412
- Java source files in original JAR: 0
- Minecraft: 1.21.11
- Fabric Loader: >=0.18.6
- Java: >=21
- Legacy Fabric mod ID/name: `vice` / `VICE`

## Recovered entrypoints

Main:
- `com.leon.vicecore.ViceCoreMod`
- `com.leon.vicemobile.MobileOperatorsMod`
- `com.leon.viceeconomy.MonetarySystemMod`
- `com.leon.viceidentity.IdentitySystemMod`
- `com.leon.vicetax.TaxAuthorityAddon`
- `com.leon.viceshops.ChestShopAddonMod`
- `com.leon.viceproperty.PropertyAddon`
- `com.leon.vicejustice.JusticeAddon`
- `com.leon.viceprotection.ProtectionAddon`
- `com.leon.vicestock.StockMarketMod`

Client:
- `com.leon.vicecore.client.ViceAuthClient`
- `com.leon.viceidentity.IdentitySystemClient`
- `com.leon.vicemobile.client.MobileClientStatus`
- `com.leon.vicemobile.client.ViceMusicClient`

## Recovery inventory

Vineflower 1.12.0 decompilation completed successfully in GitHub Actions.

| Item | Count |
|---|---:|
| Java source files | 116 |
| JSON resources | 416 |
| PNG resources | 297 |
| Original compiled classes | 412 |
| Original archive entries | 1,226 |

The decompiler combines many inner/anonymous compiled classes into their enclosing Java source files, so the Java source count is lower than the class-file count.

### Source trees

- `recovery/decompiled/`: raw Vineflower output in Fabric Intermediary names; retained unchanged.
- `recovery/mojang-migrated/`: Java source migrated by Loom to official Mojang mappings for Minecraft 1.21.11.
- Resources remain under `recovery/decompiled/` and are packaged from there.

The original JAR is retained in `artifacts/`.

## Reconstructed Gradle build

| Component | Version |
|---|---|
| Minecraft | 1.21.11 |
| Java | 21 |
| Gradle | 9.2.1 |
| Fabric Loom Remap | 1.14.10 |
| Fabric Loader | 0.18.6 |
| Fabric API | 0.141.7+1.21.11 |
| Mappings | Official Mojang mappings |

The recovered source compiled and the mod JAR was remapped successfully in GitHub Actions. The output contains 412 class files and 1,226 total archive entries. The built distribution retains the original `vice` mod ID and `VICE` display name.

## Runtime validation

A dedicated-server smoke test passed on the Mojang-mapped build.

- Minecraft 1.21.11
- Fabric Loader 0.18.6
- Fabric API 0.141.7+1.21.11
- Fabric Loader discovered 43 mods
- All 10 VICE main entrypoints logged successful initialization
- Minecraft reached ready state: `Done (4.760s)!`

This confirms the recovered main entrypoints can initialize on a dedicated server. It does not test the client-only mobile inventory mixin or existing world-save compatibility.

## Mixin migration

The recovered mobile inventory mixin was migrated from intermediary names to Mojang-mapped types:
- `class_437` -> `Screen`
- `class_332` -> `GuiGraphics`
- `method_25394` -> `render`
- `class_490` and `class_481` -> `InventoryScreen` and `CreativeModeInventoryScreen`

The legacy explicit refmap entry was removed from `vice-mobile.mixins.json`; Loom 1.14's normal Mixin remapping is used.

## Limitations

- Decompilation cannot restore original comments, formatting, or local names absent from bytecode.
- Package names and VICE internal identifiers remain unchanged.
- The client launch and GUI mixin still need runtime testing.
- Existing world/save compatibility has not been tested against a user world; test only on a disposable copy.
- No changes have been made to `main`.

## Next validation steps

1. Launch a client and verify the mobile inventory status mixin.
2. Load a disposable copy of a 0.7.2-beta world and inspect registry/data compatibility.
3. Exercise key features across the core, economy, mobile, identity, tax, shops, property, justice, protection, and stock systems.
4. Only then plan a separate VICE-to-ViceCraft identifier migration.
