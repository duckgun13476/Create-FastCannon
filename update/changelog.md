#### v2.6.3
1. Add the default-on `EnableCannonTickProtection` option to disable the cannon work budget and slow-server-tick backoff independently of acceleration and material-conservation safeguards.
2. Add the operator command `/cfc reload` to apply edits to the CFC TOML without restarting. Invalid settings are rejected without applying any of the edits.

#### v2.6.2
1. Add a per-cannon 20 ms default soft work budget between accelerated virtual ticks, with automatic slow-tick backoff and recovery. A single virtual tick may exceed the budget.
2. Extend the combined build and release matrix to 12 maintained Forge, Fabric, and NeoForge targets while preserving the complete cannon tick and material-conservation behavior.
3. Rebuild legacy Forge artifacts when version or target properties change, preventing stale embedded metadata from being reused.
4. Add shared TOML configuration for Fabric 1.18.2, 1.19.2, and 1.20.1. Existing properties are imported automatically when no TOML exists, preserving all seven settings, including the 20 ms soft budget. The original properties file is retained; existing TOML takes precedence.
5. Apply Fabric configuration loading and reload events through version-specific Forge Config API Port adapters. File reload follows the upstream modification watcher; atomic file replacement may require an in-place save or restart.
6. Include the existing project icon in all three Fabric artifacts and validate the declared image during artifact verification. Cannon acceleration and material-conservation logic remain unchanged.

Thanks to [zjh252177](https://github.com/zjh252177) for the Fabric TOML/reload and icon integration reference contributed in [issue #1](https://github.com/duckgun13476/Create-FastCannon/issues/1).

#### V2.6.1-beta
1. Complete the four-version no-progress boundary baseline: unavailable cannon states stop the current accelerated batch without consuming or duplicating material.
2. Restore lazy recovery when fuel, material, or target availability returns.

#### V1.4.1
1. Fix historic problem from old code.

#### V1.3
1. fix a refresh problem.

#### V1.2
1. fix a Create crash problem on remote schematic usage.
   (Highly recommand to update, because this bug will occur crash server.)

#### V1.1
1. Add a delay tick for fix cannon delay from Create itself.
2. Add a blacklist for prevented Create:blaze_burner bug.
