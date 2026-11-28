package com.Pink_Cats.createfastschematiccannon;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;

import java.io.StringReader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Dependency-free executable regression, run against each version's actual config API. */
public final class FabricConfigRegression {
    public static void main(String[] args) throws Exception {
        // Config API 4+ consults Fabric's environment even outside Minecraft. Supply only
        // that launcher identity; all parsing/spec/cache behavior below is the real library.
        Class<?> launcherType = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncher");
        Class<?> launcherBase = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncherBase");
        if (launcherBase.getMethod("getLauncher").invoke(null) == null) {
            Object launcher = java.lang.reflect.Proxy.newProxyInstance(launcherType.getClassLoader(),
                    new Class<?>[]{launcherType}, (proxy, method, arguments) -> {
                        if (method.getName().equals("isDevelopment")) return false;
                        throw new UnsupportedOperationException("Unexpected launcher dependency: " + method);
                    });
            Method setLauncher = launcherBase.getDeclaredMethod("setLauncher", launcherType);
            setLauncher.setAccessible(true);
            setLauncher.invoke(null, launcher);
        }
        Path root = Files.createTempDirectory("cfc-fabric-config-test-");
        LegacyConfigMigration.migrate(root);
        require(!Files.exists(root.resolve(LegacyConfigMigration.TOML)), "No legacy: registration owns defaults");

        String legacy = "EnableCannonSpeedUp=false\nSpeedupPerTick=321\nMaxCannonWorkMillisPerTick=17\nlazyTick=9\n"
                + "EnableCannonTickProtection=false\nblocks_unbreak=minecraft:stone,create:blaze_burner\ndebug=false\ngunpowder_blocks_compat=true\n";
        Files.writeString(root.resolve(LegacyConfigMigration.PROPERTIES), legacy);
        LegacyConfigMigration.migrate(root);
        Path toml = root.resolve(LegacyConfigMigration.TOML);
        String migrated = Files.readString(toml);
        CommentedConfig data = parse(migrated);
        require(Boolean.FALSE.equals(data.get("EnableCannonSpeedUp")), "enable preserved");
        require(Integer.valueOf(321).equals(data.get("SpeedupPerTick")), "speed preserved");
        require(Integer.valueOf(17).equals(data.get("MaxCannonWorkMillisPerTick")), "budget preserved");
        require(Boolean.FALSE.equals(data.get("EnableCannonTickProtection")), "explicit tick protection setting preserved");
        require(Integer.valueOf(9).equals(data.get("lazyTick")), "lazy preserved");
        require(List.of("minecraft:stone", "create:blaze_burner").equals(data.get("blocks_unbreak")), "list preserved");
        require(Boolean.FALSE.equals(data.get("debug")), "debug preserved");
        require(Boolean.TRUE.equals(data.get("gunpowder_blocks_compat")), "compat preserved");
        require(legacy.equals(Files.readString(root.resolve(LegacyConfigMigration.PROPERTIES))), "legacy untouched");
        LegacyConfigMigration.migrate(root);
        require(migrated.equals(Files.readString(toml)), "idempotent");
        Files.writeString(root.resolve(LegacyConfigMigration.PROPERTIES), "SpeedupPerTick=invalid\n");
        LegacyConfigMigration.migrate(root);
        require(migrated.equals(Files.readString(toml)), "existing TOML wins even over invalid legacy");

        Path invalid = Files.createDirectory(root.resolve("invalid"));
        Files.writeString(invalid.resolve(LegacyConfigMigration.PROPERTIES), "SpeedupPerTick=401\n");
        try { LegacyConfigMigration.migrate(invalid); throw new AssertionError("invalid range accepted"); }
        catch (IllegalArgumentException expected) { require(!Files.exists(invalid.resolve(LegacyConfigMigration.TOML)), "no partial TOML"); }
        Files.writeString(invalid.resolve(LegacyConfigMigration.PROPERTIES), "debug=perhaps\n");
        try { LegacyConfigMigration.migrate(invalid); throw new AssertionError("invalid boolean accepted"); }
        catch (IllegalArgumentException expected) { require(!Files.exists(invalid.resolve(LegacyConfigMigration.TOML)), "no partial TOML"); }

        Path old = Files.createDirectory(root.resolve("old"));
        Files.writeString(old.resolve(LegacyConfigMigration.PROPERTIES), "SpeedupPerTick=400\nblocks_unbreak=\n");
        LegacyConfigMigration.migrate(old);
        CommentedConfig migratedOld = parse(Files.readString(old.resolve(LegacyConfigMigration.TOML)));
        require(Integer.valueOf(20).equals(migratedOld.get("MaxCannonWorkMillisPerTick")), "pre-budget default");
        require(Boolean.TRUE.equals(migratedOld.get("EnableCannonTickProtection")), "old properties retain tick protection");

        // Actual ForgeConfigSpec round trip and application, not a parallel mock parser.
        Config.SPEC.setConfig(data);
        Method apply = Config.class.getDeclaredMethod("apply");
        apply.setAccessible(true);
        apply.invoke(null);
        require(!Config.enable_CFC && Config.SchematicSpeedupPerTick == 321 && Config.maxCannonWorkMillisPerTick == 17
                && Config.lazyTick == 9 && !Config.enable_debug && Config.enable_gunpowder_blocks_compat
                && Config.blocks_unbreak.size() == 2 && !Config.enableCannonTickProtection, "all eight effective settings");
        data.set("SpeedupPerTick", 7);
        data.set("MaxCannonWorkMillisPerTick", 20);
        data.set("EnableCannonTickProtection", true);
        Config.SPEC.afterReload();
        apply.invoke(null);
        require(Config.SchematicSpeedupPerTick == 7 && Config.maxCannonWorkMillisPerTick == 20
                && Config.enableCannonTickProtection, "reload refreshes spec cache");
        data.remove("EnableCannonTickProtection");
        Config.SPEC.correct(data);
        require(Boolean.TRUE.equals(data.get("EnableCannonTickProtection"))
                && Integer.valueOf(7).equals(data.get("SpeedupPerTick")), "old TOML adds the enabled default without changing speed");
        CommentedConfig defaults = CommentedConfig.inMemory();
        Config.SPEC.correct(defaults);
        Config.SPEC.setConfig(defaults);
        apply.invoke(null);
        require(Config.enable_CFC && Config.SchematicSpeedupPerTick == 20 && Config.maxCannonWorkMillisPerTick == 20
                && Config.enableCannonTickProtection
                && Config.lazyTick == 5 && Config.enable_debug && !Config.enable_gunpowder_blocks_compat
                && Config.blocks_unbreak.equals(java.util.Set.of("create:blaze_burner")), "fresh install defaults");
        System.out.println("PASS Fabric migration, TOML authority, defaults, invalid input, round trip and reload application: " + root);
    }

    private static CommentedConfig parse(String text) { return new TomlParser().parse(new StringReader(text)); }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
