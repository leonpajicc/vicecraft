# ViceCraft 0.7.2-beta recovery baseline

## Artifact identity

- Uploaded artifact: `vice-beta-0.7.2-auth-callback-fix.jar`
- SHA-256: `6150dc0912c5f122b47735d0f2683dfa62e1a9e722bd5c7af56ffd592955fcde`
- Archive entries: 1,226
- Compiled `.class` files: 412
- Other archive entries: 814
- Java source files inside JAR: 0

## Fabric metadata observed

- `id`: `vice`
- `name`: `VICE`
- `version`: `0.7.2-beta`
- Minecraft dependency: `1.21.11`
- Fabric Loader dependency: `>=0.18.6`
- Java dependency: `>=21`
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

## Top-level compiled package inventory

Counts include nested/inner class files.

| Package | Class files |
|---|---:|
| `com.leon.vicecore` | 198 |
| `com.leon.viceeconomy` | 43 |
| `com.leon.vicemobile` | 47 |
| `com.leon.viceidentity` | 20 |
| `com.leon.vicetax` | 17 |
| `com.leon.viceshops` | 12 |
| `com.leon.viceproperty` | 29 |
| `com.leon.vicejustice` | 21 |
| `com.leon.viceprotection` | 3 |
| `com.leon.vicestock` | 22 |

## Important recovery observations

- The JAR contains no `.java` source files and no Gradle build files.
- The package names and some class names still use the legacy `vice` identity.
- The JAR's class files were compiled in the Fabric intermediary mapping namespace.
- A decompiler can recover Java-like source, but it cannot restore original comments, exact local names where debug data is absent, or original formatting.
- Minecraft intermediary references must be remapped using the correct Yarn mappings before the project can be expected to compile cleanly.
- The provided artifact must remain unchanged while source recovery and compatibility work proceed.

## Next steps

1. Add the original JAR at `artifacts/vice-beta-0.7.2-auth-callback-fix.jar`.
2. Run `scripts/decompile-0.7.2.sh` (or the GitHub Actions workflow).
3. Review all recovered classes and remap Minecraft intermediary names.
4. Reconstruct the Loom build using the exact Fabric API/Yarn versions.
5. Verify behavior and world-save compatibility before changing the mod ID from `vice` to `vicecraft`.
