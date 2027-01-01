# ViceCraft 0.7.2-beta recovery baseline

## Artifact identity

- Uploaded artifact: `vice-beta-0.7.2-auth-callback-fix.jar`
- SHA-256: `6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
- Archive entries: 1,226
- Compiled `.class` files: 412
- Java source files in original JAR: 0
- Minecraft version: 1.21.11
- Fabric Loader: >=0.18.6
- Java: >=21

## Fabric metadata observed

- `id`: `vice`
- `name`: `VICE`
- `version`: `0.7.2-beta`
- Fabric API dependency: `*`
- Environment: `*`
- Mixin config: `vice-mobile.mixins.json`

## Main entrypoints observed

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

## Recovered source inventory

Vineflower 1.12.0 completed successfully in GitHub Actions on 2027-01-01.

- Java source files committed: 116
- JSON resources committed: 416
- PNG resources committed: 297
- Compiled classes in original JAR: 412
- Decompiled output path: `recovery/decompiled/`

The decompiler combines many inner/anonymous compiled classes into their enclosing Java source files, so the number of `.java` files is expected to be lower than the number of compiled `.class` files.

### Java files by package

| Package | Decompiled Java files |
|---|---:|
| `com.leon.vicecore` | 62 |
| `com.leon.viceeconomy` | 16 |
| `com.leon.vicemobile` | 21 |
| `com.leon.viceidentity` | 2 |
| `com.leon.vicetax` | 1 |
| `com.leon.viceshops` | 1 |
| `com.leon.viceproperty` | 5 |
| `com.leon.vicejustice` | 2 |
| `com.leon.viceprotection` | 2 |
| `com.leon.vicestock` | 4 |

## Recovery observations and limitations

- The original JAR contained no `.java` source files and no Gradle build files.
- The original package names and some class names still use the legacy `vice` identity.
- Decompiled Minecraft references are in Fabric's intermediary namespace (for example `net.minecraft.class_2960`).
- Vineflower reconstructs Java-like source, but cannot restore original comments, exact formatting, or local names unavailable in bytecode/debug information.
- The exact Gradle, Fabric Loom, Yarn mappings, and Fabric API dependency versions are not yet reconstructed.
- The recovered code has not yet passed a full source compilation or in-game regression test.
- The original JAR is preserved unchanged as the baseline.

## Next steps

1. Identify the exact 1.21.11 Yarn mapping artifact and remap intermediary symbols.
2. Reconstruct Gradle + Fabric Loom and pin exact dependency versions.
3. Compile all recovered Java files and resolve decompiler/remapping issues.
4. Run a client/server smoke test and test on a copy of a 0.7.2-beta world.
5. Migrate VICE identifiers to ViceCraft only after confirming world and network compatibility.
