package com.abyssaltech;

import com.abyssaltech.command.ModCommands;
import com.abyssaltech.config.ModConfig;
import com.abyssaltech.event.DeepOceanEvents;
import com.abyssaltech.registry.ModEntities;
import com.abyssaltech.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AbyssalTech implements ModInitializer {

    public static final String MOD_ID = "abyssaltech";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        // config must load first: entity attributes read from it
        ModConfig.load();
        ModItems.register();
        ModEntities.register();
        DeepOceanEvents.init();
        ModCommands.init();
        LOGGER.info("Abyssal Technomagic loaded");
    }
}
