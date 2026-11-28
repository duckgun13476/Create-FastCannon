package com.Pink_Cats.createfastschematiccannon;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.common.ForgeConfigSpec;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * Fabric TOML/reload integration inspired by zjh252177's contribution:
 * https://github.com/duckgun13476/Create-FastCannon/issues/1
 * Migrate legacy properties before registration.
 */
public final class Config {
    private Config() {}

    public static volatile boolean enable_CFC = true;
    public static volatile int lazyTick = 5;
    public static volatile int SchematicSpeedupPerTick = 20;
    public static volatile int maxCannonWorkMillisPerTick = 20;
    public static volatile boolean enableCannonTickProtection = true;
    public static volatile Set<String> blocks_unbreak = Set.of("create:blaze_burner");
    public static volatile boolean enable_debug = true;
    public static volatile boolean enable_gunpowder_blocks_compat = false;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.BooleanValue ENABLE = BUILDER
            .comment("Enable schematic cannon acceleration. / 启用蓝图炮加速")
            .define("EnableCannonSpeedUp", true);
    private static final ForgeConfigSpec.IntValue SPEED = BUILDER
            .comment("Maximum virtual ticks per game tick. / 每游戏刻最大虚拟刻数")
            .defineInRange("SpeedupPerTick", 20, 1, 400);
    private static final ForgeConfigSpec.IntValue BUDGET = BUILDER
            .comment("Soft per-cannon budget in milliseconds; one virtual tick is never interrupted. / 单炮软预算毫秒")
            .defineInRange("MaxCannonWorkMillisPerTick", 20, 1, 50);
    private static final ForgeConfigSpec.BooleanValue TICK_PROTECTION = BUILDER
            .comment("Enable the per-cannon work budget and slow-server-tick backoff. Does not affect material or fuel protections.")
            .define("EnableCannonTickProtection", true);
    private static final ForgeConfigSpec.IntValue LAZY = BUILDER
            .comment("Retry interval while unable to print. / 无法打印时的重试间隔")
            .defineInRange("lazyTick", 5, 1, 200);
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> PROTECTED = BUILDER
            .comment("Block IDs protected from replacement. / 不被替换的方块 ID")
            .defineListAllowEmpty(List.of("blocks_unbreak"), () -> List.of("create:blaze_burner"),
                    value -> value instanceof String);
    private static final ForgeConfigSpec.BooleanValue DEBUG = BUILDER.define("debug", true);
    private static final ForgeConfigSpec.BooleanValue GUNPOWDER = BUILDER.define("gunpowder_blocks_compat", false);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public static void load() {
        try {
            LegacyConfigMigration.migrate(FabricLoader.getInstance().getConfigDir());
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot migrate CFC legacy configuration", exception);
        }
        // Registration loads COMMON synchronously: listeners must already be installed.
        FabricConfigPlatform.register(SPEC, Config::apply);
    }

    private static void apply() {
        // Read/validate the complete new configuration before publishing any setting.
        boolean enable = ENABLE.get();
        int speed = SPEED.get();
        int budget = BUDGET.get();
        boolean tickProtection = TICK_PROTECTION.get();
        int lazy = LAZY.get();
        Set<String> protectedBlocks = Set.copyOf(PROTECTED.get());
        boolean debug = DEBUG.get();
        boolean gunpowder = GUNPOWDER.get();
        enable_CFC = enable;
        SchematicSpeedupPerTick = speed;
        maxCannonWorkMillisPerTick = budget;
        enableCannonTickProtection = tickProtection;
        lazyTick = lazy;
        blocks_unbreak = protectedBlocks;
        enable_debug = debug;
        enable_gunpowder_blocks_compat = gunpowder;
    }
}
