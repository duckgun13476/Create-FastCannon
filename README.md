# Create Fast Schematic Cannon

This is the combined maintenance workspace for the supported Create Fast Schematic Cannon targets.

| Gradle project | Minecraft | Loader | Create line | Imported source ref |
| --- | --- | --- | --- | --- |
| `forge-1.19.2-0.5.1i` | 1.19.2 | Forge | 0.5.1.i | `0a769ff` |
| `forge-1.20.1-0.5.1j` | 1.20.1 | Forge | 0.5.1.j | `a5c5884` |
| `forge-1.20.1-6.0.x` | 1.20.1 | Forge | 6.0.x | `d83fc7c` |
| `neoforge-1.21.1-6.0.x` | 1.21.1 | NeoForge | 6.0.x | `adb89e1` |

The first combined baseline preserves the imported runtime behavior. Version-specific Mixin and loader code stays under its target project; only code proven independent of the Minecraft/Create API may move into a shared module later.

Use `gradlew.bat compileAllVersions` to compile all targets, `gradlew.bat packageAllVersions` to package them, and `gradlew.bat verifyPublishArtifacts` to validate the resulting jars.

## Development build

Use `build.cmd` on Windows or `build.sh` on Linux/macOS to package all maintained versions (`packageAllVersions`). For an owner-local Nexus cache, create `%USERPROFILE%\.gradle\nexus-build.properties` (or `$HOME/.gradle/nexus-build.properties`) with `baseUrl=https://nexus.example.org/repository`. Without this file the launcher uses the project's official repositories. A dependency transport failure may trigger one official-online retry; compilation errors and missing artifacts do not. Explicit `--offline` never retries online. Run tests, game clients, and publishing tasks through the native Gradle wrapper instead.
