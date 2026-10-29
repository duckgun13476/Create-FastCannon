package com.Pink_Cats.createfastschematiccannon;

import net.minecraftforge.api.ModLoadingContext;
import net.minecraftforge.api.fml.event.config.ModConfigEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/** Version-specific adapter for Forge Config API Port's immediate-load lifecycle. */
final class FabricConfigPlatform {
    private FabricConfigPlatform() {}

    static void register(ForgeConfigSpec spec, Runnable apply) {
        String id = Createfastschematiccannon.MODID;
        ModConfigEvent.LOADING.register(config -> { if (config.getSpec() == spec) apply.run(); });
        ModConfigEvent.RELOADING.register(config -> { if (config.getSpec() == spec) apply.run(); });
        ModLoadingContext.registerConfig(id, ModConfig.Type.COMMON, spec);
    }
}
