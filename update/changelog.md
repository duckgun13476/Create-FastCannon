#### V2.6.2-beta
1. Add a per-cannon 20 ms default soft work budget between accelerated virtual ticks, with automatic slow-tick backoff and recovery. A single virtual tick may exceed the budget.
2. Extend the combined build and release matrix to 12 maintained Forge, Fabric, and NeoForge targets while preserving the complete cannon tick and material-conservation behavior.
3. Rebuild legacy Forge artifacts when version or target properties change, preventing stale embedded metadata from being reused.
4. Add Fabric TOML configuration with legacy properties migration, reload integration, and the project mod icon, adapted from zjh252177's Fabric contribution in issue #1. Existing cannon safety and acceleration logic are unchanged.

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
