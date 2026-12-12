package com.abyssaltech.client;

import com.abyssaltech.AbyssalTech;
import com.abyssaltech.entity.LeviathanEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Files used: geo/entity/leviathan.geo.json, textures/entity/leviathan_glowmask.png, animations/entity/leviathan.animation.json, textures/entity/leviathan.png */
public class LeviathanRenderer extends GeoEntityRenderer<LeviathanEntity> {

    public LeviathanRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(AbyssalTech.id("leviathan")));
        this.shadowRadius = 0.0F;
        // eyes: textures/entity/leviathan_glowmask.png (opaque pixels glow in the dark)
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
