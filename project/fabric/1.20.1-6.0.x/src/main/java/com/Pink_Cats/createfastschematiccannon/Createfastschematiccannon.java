package com.Pink_Cats.createfastschematiccannon;

import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Createfastschematiccannon implements ModInitializer {
    public static final String MODID = "createfastschematiccannon";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    @Override
    public void onInitialize() {
        Config.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                CfcReloadCommand.register(dispatcher, source -> source.hasPermission(2),
                FabricLoader.getInstance().getConfigDir(), Config::isValidSetting,
                (source, message) -> source.sendSystemMessage(Component.literal(message))));
        LOGGER.info("Create: Fast Schematic Cannon speed multiplier: {}", Config.SchematicSpeedupPerTick);
    }
}
