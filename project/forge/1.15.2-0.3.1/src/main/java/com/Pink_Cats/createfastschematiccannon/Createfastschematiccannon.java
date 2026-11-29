package com.Pink_Cats.createfastschematiccannon;

import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(Createfastschematiccannon.MODID)
public class Createfastschematiccannon {
    public static final String MODID = "createfastschematiccannon";
    public static final Logger LOGGER = LogManager.getLogger();

    public Createfastschematiccannon() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        MinecraftForge.EVENT_BUS.register(this);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
    @SubscribeEvent
    public void registerCommands(FMLServerStartingEvent event) {
        CfcReloadCommand.register(event.getCommandDispatcher(), source -> source.hasPermissionLevel(2),
                FMLPaths.CONFIGDIR.get(), Config::isValidSetting,
                (source, message) -> source.sendFeedback(new StringTextComponent(message), false));
    }
}
