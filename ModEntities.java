package com.abyssaltech.registry;

import com.abyssaltech.AbyssalTech;
import com.abyssaltech.entity.LeviathanEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {

    public static final EntityType<LeviathanEntity> LEVIATHAN = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            AbyssalTech.id("leviathan"),
            EntityType.Builder.of(LeviathanEntity::new, MobCategory.WATER_CREATURE)
                    .sized(8.0F, 5.0F)
                    .clientTrackingRange(16)
                    .build("leviathan"));

    private ModEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(LEVIATHAN, LeviathanEntity.createAttributes());
    }
}
