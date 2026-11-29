package com.Pink_Cats.createfastschematiccannon;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.ModConfigEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collections;
import java.util.List;

@Mod.EventBusSubscriber(modid = Createfastschematiccannon.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config extends CfcRuntimeConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.BooleanValue ENABLE_CFC = BUILDER.define("EnableCannonSpeedUp", true);
    private static final ForgeConfigSpec.IntValue SPEEDUP = BUILDER.defineInRange("SpeedupPerTick", 20, 1, 400);
    private static final ForgeConfigSpec.BooleanValue TICK_PROTECTION = BUILDER
            .comment("Enable the per-cannon work budget and slow-server-tick backoff. Does not affect material or fuel protections.")
            .define("EnableCannonTickProtection", true);
    private static final ForgeConfigSpec.IntValue MAX_TICK_WORK_MILLIS = BUILDER.defineInRange("MaxCannonWorkMillisPerTick", 20, 1, 50);
    private static final ForgeConfigSpec.IntValue LAZY_TICK = BUILDER.defineInRange("lazyTick", 5, 1, 200);
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCKS_UNBREAK = BUILDER
            .defineList("blocks_unbreak", Collections.singletonList("create:blaze_burner"), Config::validBlockId);
    private static final ForgeConfigSpec.BooleanValue DEBUG = BUILDER.define("debug", true);
    private static final ForgeConfigSpec.BooleanValue GUNPOWDER_BLOCKS = BUILDER.define("gunpowder_blocks_compat", false);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    private static boolean validBlockId(Object value) {
        return value instanceof String && ForgeRegistries.BLOCKS.containsKey(new ResourceLocation((String) value));
    }

    @SubscribeEvent
    static synchronized void onConfig(final ModConfigEvent event) {
        applySettings(ENABLE_CFC.get(), SPEEDUP.get(), MAX_TICK_WORK_MILLIS.get(), TICK_PROTECTION.get(),
                LAZY_TICK.get(), BLOCKS_UNBREAK.get(), DEBUG.get(), GUNPOWDER_BLOCKS.get());
    }

    static boolean isValidSetting(String key, Object value) {
        ForgeConfigSpec.ValueSpec setting = SPEC.getSpec().get(key);
        return setting != null && setting.test(value);
    }
}
