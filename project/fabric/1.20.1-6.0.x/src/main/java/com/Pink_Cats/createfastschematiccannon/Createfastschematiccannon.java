package com.Pink_Cats.createfastschematiccannon;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Createfastschematiccannon implements ModInitializer {
    public static final String MODID = "createfastschematiccannon";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    @Override
    public void onInitialize() {
        Config.load();
        LOGGER.info("Create: Fast Schematic Cannon speed multiplier: {}", Config.SchematicSpeedupPerTick);
    }
}
