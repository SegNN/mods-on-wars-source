package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.JetOrdnanceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JetOrdnanceRenderer extends GeoEntityRenderer<JetOrdnanceEntity> {
    public JetOrdnanceRenderer(Context context) {
        super(context, new JetOrdnanceRenderer.Model());
        this.shadowRadius = 0.0F;
    }

    protected void applyRotations(JetOrdnanceEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
    }

    private static class Model extends GeoModel<JetOrdnanceEntity> {
        public ResourceLocation getModelResource(JetOrdnanceEntity entity) {
            return IronDrone.id("geo/entity/" + entity.kind.model + ".geo.json");
        }

        public ResourceLocation getTextureResource(JetOrdnanceEntity entity) {
            return IronDrone.id("textures/entity/" + entity.kind.model + ".png");
        }

        public ResourceLocation getAnimationResource(JetOrdnanceEntity entity) {
            return IronDrone.id("animations/entity/" + entity.kind.model + ".animation.json");
        }
    }
}
