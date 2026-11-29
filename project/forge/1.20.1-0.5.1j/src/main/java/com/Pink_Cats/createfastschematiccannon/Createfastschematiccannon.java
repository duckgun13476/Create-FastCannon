package com.Pink_Cats.createfastschematiccannon;

import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(Createfastschematiccannon.MODID)
public class Createfastschematiccannon {

    public static final String MODID = "createfastschematiccannon";
    public static final Logger LOGGER = LogUtils.getLogger();


    public Createfastschematiccannon() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Create:FasterSchematicCannon: SpeedMultiply:" +Config.SchematicSpeedupPerTick );

    }

    @SubscribeEvent
    public void registerCommands(RegisterCommandsEvent event) {
        CfcReloadCommand.register(event.getDispatcher(), source -> source.hasPermission(2),
                FMLPaths.CONFIGDIR.get(), Config::isValidSetting,
                (source, message) -> source.sendSuccess(() -> Component.literal(message), false));
    }
}
