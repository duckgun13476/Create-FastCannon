package com.Pink_Cats.createfastschematiccannon;

import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import fuzs.forgeconfigapiport.api.config.v2.ModConfigEvents;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/** Version-specific adapter for Forge Config API Port's immediate-load lifecycle. */
final class FabricConfigPlatform {
    private FabricConfigPlatform() {}

    static void register(ForgeConfigSpec spec, Runnable apply) {
        String id = Createfastschematiccannon.MODID;
        ModConfigEvents.loading(id).register(config -> { if (config.getSpec() == spec) apply.run(); });
        ModConfigEvents.reloading(id).register(config -> { if (config.getSpec() == spec) apply.run(); });
        ForgeConfigRegistry.INSTANCE.register(id, ModConfig.Type.COMMON, spec);
    }
}
