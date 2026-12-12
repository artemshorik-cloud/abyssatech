package com.abyssaltech.client;

import com.abyssaltech.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class AbyssalTechClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.LEVIATHAN, LeviathanRenderer::new);
    }
}
