package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.FlightTrace;
import com.irondrone.entity.ManpadsMissileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class ManpadsRenderers {
    private static final float SCALE = 0.4F;
    private static final float AVENGER_SHOWN = 0.8F;

    private ManpadsRenderers() {
    }

    public static class Missile extends GeoEntityRenderer<ManpadsMissileEntity> {
        public Missile(Context context) {
            super(context, new ManpadsRenderers.Model());
            this.withScale(0.4F);
            this.shadowRadius = 0.0F;
            final GeoRenderer<ManpadsMissileEntity> self = this;
            this.addRenderLayer(
                new GeoRenderLayer<ManpadsMissileEntity>(this) {
                    private final Map<String, MeshLayer<ManpadsMissileEntity>> byModel = new HashMap<>();

                    public void renderForBone(
                        PoseStack poseStack,
                        ManpadsMissileEntity animatable,
                        GeoBone bone,
                        RenderType renderType,
                        MultiBufferSource bufferSource,
                        VertexConsumer buffer,
                        float partialTick,
                        int packedLight,
                        int packedOverlay
                    ) {
                        this.byModel
                            .computeIfAbsent(animatable.kind.model, model -> new MeshLayer(self, model))
                            .renderForBone(poseStack, animatable, bone, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                    }
                }
            );
        }

        public boolean shouldRender(ManpadsMissileEntity entity, Frustum frustum, double camX, double camY, double camZ) {
            return !FarDrones.drawnFar(entity, camX, camY, camZ) && super.shouldRender(entity, frustum, camX, camY, camZ);
        }

        public void render(
            ManpadsMissileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight
        ) {
            if (FlightTrace.ON && entity.tickCount <= 900) {
                Vec3 at = entity.getPosition(partialTick);
                FlightTrace.line(
                    String.format(
                        Locale.ROOT,
                        "MR %4d #%d t=%d p=%.2f x=%.2f y=%.2f z=%.2f yaw=%.1f pitch=%.1f",
                        entity.tickCount,
                        entity.getId(),
                        System.nanoTime() / 1000000L % 10000000L,
                        partialTick,
                        at.x,
                        at.y,
                        at.z,
                        Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()),
                        Mth.lerp(partialTick, entity.xRotO, entity.getXRot())
                    )
                );
            }

            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }

        protected void applyRotations(
            ManpadsMissileEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale
        ) {
            float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
            float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            poseStack.translate(0.0F, 0.125F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
            float shown = entity.kind == ManpadsMissileEntity.Kind.AVENGER ? 0.8F : entity.kind.drawn;
            poseStack.scale(shown, shown, shown);
        }
    }

    private static class Model extends GeoModel<ManpadsMissileEntity> {
        public ResourceLocation getModelResource(ManpadsMissileEntity entity) {
            return IronDrone.id("geo/entity/" + entity.kind.model + ".geo.json");
        }

        public ResourceLocation getTextureResource(ManpadsMissileEntity entity) {
            return IronDrone.id("textures/entity/" + entity.kind.model + ".png");
        }

        public ResourceLocation getAnimationResource(ManpadsMissileEntity entity) {
            return IronDrone.id("animations/entity/" + entity.kind.model + ".animation.json");
        }
    }
}
