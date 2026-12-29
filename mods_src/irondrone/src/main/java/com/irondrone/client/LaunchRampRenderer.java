package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.LaunchRampEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LaunchRampRenderer extends GeoEntityRenderer<LaunchRampEntity> {
    public LaunchRampRenderer(Context context) {
        this(context, 0.8F);
    }

    public LaunchRampRenderer(Context context, float shadow) {
        super(context, new LaunchRampRenderer.Model());
        this.shadowRadius = shadow;
    }

    protected void applyRotations(LaunchRampEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
    }

    static class Model extends GeoModel<LaunchRampEntity> {
        public ResourceLocation getModelResource(LaunchRampEntity e) {
            return IronDrone.id("geo/entity/" + e.kind().id() + ".geo.json");
        }

        public ResourceLocation getTextureResource(LaunchRampEntity e) {
            return IronDrone.id("textures/entity/" + e.kind().id() + ".png");
        }

        public ResourceLocation getAnimationResource(LaunchRampEntity e) {
            return IronDrone.id("animations/entity/" + e.kind().id() + ".animation.json");
        }
    }
}
