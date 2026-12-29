package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.JammerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JammerRenderer extends GeoEntityRenderer<JammerEntity> {
    public JammerRenderer(Context context) {
        super(context, new JammerRenderer.Model());
        this.shadowRadius = 0.6F;
    }

    static class Model extends GeoModel<JammerEntity> {
        private static String name(JammerEntity e) {
            return e.isWreck() && e.kind.wreckModel ? e.kind.model + "_wreck" : e.kind.model;
        }

        public ResourceLocation getModelResource(JammerEntity e) {
            return IronDrone.id("geo/entity/" + name(e) + ".geo.json");
        }

        public ResourceLocation getTextureResource(JammerEntity e) {
            return IronDrone.id("textures/entity/" + name(e) + ".png");
        }

        public ResourceLocation getAnimationResource(JammerEntity e) {
            return IronDrone.id("animations/entity/" + e.kind.model + ".animation.json");
        }
    }
}
