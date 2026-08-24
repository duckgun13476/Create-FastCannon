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
