package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.AvengerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class AvengerRenderer extends GeoEntityRenderer<AvengerEntity> {
    private ResourceLocation bakedTexture;
    private String bakedModel;
    private boolean glowing;

    public AvengerRenderer(Context context) {
        super(context, new AvengerRenderer.Model());
        this.shadowRadius = 1.6F;
        this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(MeshLayer.unbaked(this));
        this.addRenderLayer(
            new AutoGlowingGeoLayer<AvengerEntity>(this) {
                public void render(
                    PoseStack poseStack,
                    AvengerEntity animatable,
                    BakedGeoModel bakedModel,
                    RenderType renderType,
                    MultiBufferSource bufferSource,
                    VertexConsumer buffer,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
                ) {
                    if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                        AvengerRenderer.this.glowing = true;
                        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                        AvengerRenderer.this.glowing = false;
                    }
                }
            }
        );
    }

    public void render(AvengerEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.bakedTexture = this.getTextureLocation(entity);
        this.bakedModel = AvengerRenderer.Model.name(entity);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        AvengerEntity animatable,
        BakedGeoModel model,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        int colour
    ) {
        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        BakedModels.flush();
    }

    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        if (this.glowing || !NetCloth.draw(this, bone, poseStack, buffer, packedLight, packedOverlay, colour)) {
            if (!this.glowing && BakedModels.available()) {
                BakedModels.drawBone(this, this.bakedModel, bone, poseStack, this.bakedTexture, packedLight);
            } else if (this.glowing) {
                LampLayers.renderLit(this, poseStack, bone, buffer, packedLight, packedOverlay, colour);
            } else {
                super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
            }
        }
    }

    protected void applyRotations(AvengerEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.rollO, entity.roll)));
    }

    static class Model extends GeoModel<AvengerEntity> {
        private static final ResourceLocation ANIMATIONS = IronDrone.id("animations/entity/avenger.animation.json");

        static String name(AvengerEntity entity) {
            return entity.isWreck() ? "avenger_wreck" : "avenger";
        }

        public ResourceLocation getModelResource(AvengerEntity entity) {
            return IronDrone.id("geo/entity/" + name(entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(AvengerEntity entity) {
            return IronDrone.id("textures/entity/" + name(entity) + ".png");
        }

        public ResourceLocation getAnimationResource(AvengerEntity entity) {
            return ANIMATIONS;
        }

        public void setCustomAnimations(AvengerEntity entity, long instanceId, AnimationState<AvengerEntity> state) {
            super.setCustomAnimations(entity, instanceId, state);
            NetCloth.pose(this, entity);
            if (entity.isWreck()) {
                for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
                    if (bone.getName().startsWith("fx_")) {
                        bone.setTrackingMatrices(true);
                    }
                }
            } else {
                float pt = state.getPartialTick();
                this.getBone("turret").ifPresent(b -> b.setRotY(-entity.turretShown(pt) * (float) (Math.PI / 180.0)));
                float e = Mth.lerp(pt, entity.launcherO, entity.launcher) * (float) (Math.PI / 180.0);
                this.getBone("pod_l").ifPresent(b -> b.setRotX(e));
                this.getBone("pod_r").ifPresent(b -> b.setRotX(e));
                int gone = 8 - entity.ammo();

                for (int i = 0; i < AvengerEntity.ORDER.length; i++) {
                    boolean fired = i < gone;
                    this.getBone("cap_" + AvengerEntity.ORDER[i]).ifPresent(b -> b.setHidden(fired));
                }

                float left = (float)(-Mth.lerp(pt, entity.trackPosLO, entity.trackPosL) / 0.46875);
                float right = (float)(-Mth.lerp(pt, entity.trackPosRO, entity.trackPosR) / 0.46875);
                this.getBone("wheel_fl").ifPresent(b -> b.setRotX(left));
                this.getBone("wheel_rl").ifPresent(b -> b.setRotX(left));
                this.getBone("wheel_fr").ifPresent(b -> b.setRotX(right));
                this.getBone("wheel_rr").ifPresent(b -> b.setRotX(right));
                float steer = Mth.lerp(pt, entity.steerShownO, entity.steerShown) * 32.0F * (float) (Math.PI / 180.0);
                this.getBone("steer_fl").ifPresent(b -> b.setRotY(steer));
                this.getBone("steer_fr").ifPresent(b -> b.setRotY(steer));
                this.getBone("steering_wheel").ifPresent(b -> b.setRotY(steer * 8.0F));
                String[] axles = new String[]{"axle_f", "axle_r"};

                for (int i = 0; i < axles.length; i++) {
                    float l = Mth.lerp(pt, entity.wheelLO[i], entity.wheelL[i]);
                    float r = Mth.lerp(pt, entity.wheelRO[i], entity.wheelR[i]);
                    float tilt = (float)Math.atan2((l - r) / 16.0F, 1.875);
                    this.getBone(axles[i]).ifPresent(b -> {
                        b.setPosY((l + r) / 2.0F);
                        b.setRotZ(-tilt);
                    });
                }
            }
        }
    }
}
