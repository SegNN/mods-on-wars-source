package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.SirenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SirenRenderer extends GeoEntityRenderer<SirenEntity> {
    public SirenRenderer(Context context) {
        super(context, new SirenRenderer.Model());
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new MeshLayer(this, "siren"));
    }

    static class Model extends GeoModel<SirenEntity> {
        public ResourceLocation getModelResource(SirenEntity e) {
            return IronDrone.id("geo/entity/siren.geo.json");
        }

        public ResourceLocation getTextureResource(SirenEntity e) {
            return IronDrone.id("textures/entity/siren.png");
        }

        public ResourceLocation getAnimationResource(SirenEntity e) {
            return IronDrone.id("animations/entity/siren.animation.json");
        }

        public void setCustomAnimations(SirenEntity siren, long instanceId, AnimationState<SirenEntity> state) {
            super.setCustomAnimations(siren, instanceId, state);
            boolean wall = siren.onWall();
            this.getBone("wall").ifPresent(b -> b.setHidden(!wall));
            this.getBone("stand").ifPresent(b -> b.setHidden(wall));
        }
    }
}
