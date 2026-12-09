# Vendored artifacts for the Soong build

SmartIsland upstream builds with Gradle. For the vili ROM it is instead built
natively by Soong (`../Android.bp`), using the platform's prebuilt AndroidX /
Compose / Hilt modules. The three artifacts below have no counterpart in the
AOSP tree, so they are vendored here, byte-identical to Maven Central
(checksums in `SHA256SUMS`):

| File | Coordinate | Upstream |
|---|---|---|
| `shizuku-api-13.1.5.aar` | `dev.rikka.shizuku:api:13.1.5` | https://github.com/RikkaApps/Shizuku |
| `shizuku-provider-13.1.5.aar` | `dev.rikka.shizuku:provider:13.1.5` | https://github.com/RikkaApps/Shizuku |
| `hiddenapibypass-6.1.aar` | `org.lsposed.hiddenapibypass:hiddenapibypass:6.1` | https://github.com/LSPosed/HiddenApiBypass |

When upstream bumps these versions in `build.gradle.kts`, refresh the files
and `SHA256SUMS` together. All three are pure-Java AARs (no native code).
