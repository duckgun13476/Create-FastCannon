# Create Fast Schematic Cannon

This is the combined maintenance workspace for the supported Create Fast Schematic Cannon targets.

| Gradle project | Minecraft | Loader | Create line | Imported source ref |
| --- | --- | --- | --- | --- |
| `forge-1.19.2-0.5.1i` | 1.19.2 | Forge | 0.5.1.i | `0a769ff` |
| `forge-1.20.1-0.5.1j` | 1.20.1 | Forge | 0.5.1.j | `a5c5884` |
| `forge-1.20.1-6.0.x` | 1.20.1 | Forge | 6.0.x | `d83fc7c` |
| `neoforge-1.21.1-6.0.x` | 1.21.1 | NeoForge | 6.0.x | `adb89e1` |

The first combined baseline preserves the imported runtime behavior. Version-specific Mixin and loader code stays under its target project; only code proven independent of the Minecraft/Create API may move into a shared module later.

## Fabric configuration and contribution credits

Fabric uses `config/createfastschematiccannon-common.toml`, with live reload through Forge Config API Port. On the first launch without TOML, the seven existing settings are imported from `createfastschematiccannon.properties`; the old file is preserved. Once TOML exists it is authoritative. Invalid legacy values abort migration without creating a partial TOML.

`EnableCannonTickProtection` defaults to `true` on all loaders. Set it to `false` to disable both the per-cannon work budget and slow-server-tick backoff while keeping acceleration, missing-material and fuel checks, and material conservation intact. The default budget is 20 ms per cannon, checked between complete virtual ticks. Disabling protection can make server ticks longer.

### Reloading CFC on a running server

After saving the server's `config/createfastschematiccannon-common.toml`, run `/cfc reload` as an operator (permission level 2) or enter `cfc reload` in the server console. This reloads only CFC on Forge, NeoForge and Fabric, including when the file watcher misses an atomic save. It does not restart the server, reload datapacks, or write the configuration file. A failed command leaves the active CFC settings unchanged; fix the reported setting or TOML syntax and retry.

The Fabric TOML/reload integration and mod-icon hookup were adapted from the port contributed by [zjh252177 in issue #1](https://github.com/duckgun13476/Create-FastCannon/issues/1). The icon itself is the existing project artwork. The current cannon acceleration, conservation protections and adaptive soft budget are retained; the contributor's older cannon loop and local-only build scripts were not imported.

Use `gradlew.bat compileAllVersions` to compile all targets, `gradlew.bat packageAllVersions` to package them, and `gradlew.bat verifyPublishArtifacts` to validate the resulting jars.

## Development build

Use `build.cmd` on Windows or `build.sh` on Linux/macOS to package all maintained versions (`packageAllVersions`). For an owner-local Nexus cache, create `%USERPROFILE%\.gradle\nexus-build.properties` (or `$HOME/.gradle/nexus-build.properties`) with `baseUrl=https://nexus.example.org/repository`. Without this file the launcher uses the project's official repositories. A dependency transport failure may trigger one official-online retry; compilation errors and missing artifacts do not. Explicit `--offline` never retries online. Run tests, game clients, and publishing tasks through the native Gradle wrapper instead.
