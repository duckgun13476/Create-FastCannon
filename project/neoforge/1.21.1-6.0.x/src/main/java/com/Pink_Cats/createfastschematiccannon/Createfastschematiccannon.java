package com.Pink_Cats.createfastschematiccannon;

import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(Createfastschematiccannon.MODID)
public class Createfastschematiccannon {

    public static final String MODID = "createfastschematiccannon";
    public static final Logger LOGGER = LogUtils.getLogger();


    public Createfastschematiccannon(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Create:FasterSchematicCannon: SpeedMultiply:" +Config.SchematicSpeedupPerTick );

    }

    public void registerCommands(RegisterCommandsEvent event) {
        CfcReloadCommand.register(event.getDispatcher(), source -> source.hasPermission(2),
                FMLPaths.CONFIGDIR.get(), Config::isValidSetting,
                (source, message) -> source.sendSuccess(() -> Component.literal(message), false));
    }
}
