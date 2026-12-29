package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.DerivatsiyaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

public class DerivatsiyaRenderer extends GeoEntityRenderer<DerivatsiyaEntity> {
    private static final double WHEEL_Y = 6.5;
    private static final double WHEEL_R = 5.0;
    private static final double END_Y = 9.5;
    private static final double END_R = 4.5;
    private static final double SPROCKET_Z = 47.0;
    private static final double IDLER_Z = -45.0;
    private static final double ROLLER_Y = 12.5;
    private static final double BELT_WHEEL = 5.75;
    private static final double BELT_END = 5.25;
    private static final double BELT_ROLLER = 2.23;
    private static final double ROLLER_R = 1.5;
    private static final double[] ROLLER_Z = new double[]{30.0, 4.5, -22.0};
    private static final float TRACK_X = 21.7F;
    private static final float TRACK_HALF = 3.1F;
    private static final TrackLinks.Skin TRACK = new TrackLinks.Skin(1.5, 4.0, 512, 640, 116.0F, 0.0F, 124.0F, 4.0F, 109.0F, 225.0F, 113.0F, 226.0F);
    private ResourceLocation bakedTexture;
    private String bakedModel;
    private DerivatsiyaEntity current;
    private float partialTick;
    private boolean glowing;

    public DerivatsiyaRenderer(Context context) {
        super(context, new DerivatsiyaRenderer.Model());
        this.shadowRadius = 2.0F;
        this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(MeshLayer.unbaked(this));
        this.addRenderLayer(
            new AutoGlowingGeoLayer<DerivatsiyaEntity>(this) {
                public void render(
                    PoseStack poseStack,
                    DerivatsiyaEntity animatable,
                    BakedGeoModel bakedModel,
                    RenderType renderType,
                    MultiBufferSource bufferSource,
                    VertexConsumer buffer,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
                ) {
                    if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                        DerivatsiyaRenderer.this.glowing = true;
                        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                        DerivatsiyaRenderer.this.glowing = false;
                    }
                }
            }
        );
    }

    public void render(DerivatsiyaEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.bakedTexture = this.getTextureLocation(entity);
        this.bakedModel = DerivatsiyaRenderer.Model.name(entity);
        this.current = entity;
        this.partialTick = partialTick;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        DerivatsiyaEntity animatable,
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
        if (this.glowing) {
            LampLayers.renderLit(this, poseStack, bone, buffer, packedLight, packedOverlay, colour);
        } else {
            boolean right = bone.getName().equals("track_r");
            if ((right || bone.getName().equals("track_l")) && this.current != null && !this.current.isWreck() && TrackLinks.near(poseStack)) {
                float x = right ? 21.7F : -21.7F;
                double run = Mth.lerp(
                        this.partialTick, right ? this.current.trackPosRO : this.current.trackPosLO, right ? this.current.trackPosR : this.current.trackPosL
                    )
                    * 16.0;
                TrackLinks.draw(
                    poseStack,
                    buffer,
                    TRACK,
                    this.belt(this.current, right),
                    TrackLinks.ground(this.current, right, this.partialTick),
                    x - 3.1F,
                    x + 3.1F,
                    run,
                    packedLight,
                    packedOverlay
                );
            } else if (!NetCloth.draw(this, bone, poseStack, buffer, packedLight, packedOverlay, colour)) {
                if (BakedModels.available()) {
                    BakedModels.drawBone(this, this.bakedModel, bone, poseStack, this.bakedTexture, packedLight);
                } else {
                    super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
                }
            }
        }
    }

    private List<TrackLinks.Wheel> belt(DerivatsiyaEntity e, boolean right) {
        float[] now = right ? e.wheelR : e.wheelL;
        float[] before = right ? e.wheelRO : e.wheelLO;
        List<TrackLinks.Wheel> wheels = new ArrayList<>();

        for (int i = 0; i < DerivatsiyaEntity.WHEEL_Z.length; i++) {
            wheels.add(new TrackLinks.Wheel(DerivatsiyaEntity.WHEEL_Z[i], 6.5 + Mth.lerp(this.partialTick, before[i], now[i]), 5.75, 6.5));
        }

        wheels.add(new TrackLinks.Wheel(47.0, 9.5, 5.25));

        for (double z : ROLLER_Z) {
            wheels.add(new TrackLinks.Wheel(z, 12.5, 2.23));
        }

        wheels.add(new TrackLinks.Wheel(-45.0, 9.5, 5.25));
        return wheels;
    }

    protected void applyRotations(DerivatsiyaEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.rollO, entity.roll)));
    }

    static class Model extends GeoModel<DerivatsiyaEntity> {
        private static final ResourceLocation ANIMATIONS = IronDrone.id("animations/entity/derivatsiya.animation.json");

        static String name(DerivatsiyaEntity entity) {
            return entity.isWreck() ? "derivatsiya_wreck" : "derivatsiya";
        }

        public ResourceLocation getModelResource(DerivatsiyaEntity entity) {
            return IronDrone.id("geo/entity/" + name(entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(DerivatsiyaEntity entity) {
            return IronDrone.id("textures/entity/" + name(entity) + ".png");
        }

        public ResourceLocation getAnimationResource(DerivatsiyaEntity entity) {
            return ANIMATIONS;
        }

        public void setCustomAnimations(DerivatsiyaEntity entity, long instanceId, AnimationState<DerivatsiyaEntity> state) {
            super.setCustomAnimations(entity, instanceId, state);
            NetCloth.pose(this, entity);
            float pt = state.getPartialTick();
            if (entity.isWreck()) {
                for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
                    if (bone.getName().startsWith("fx_")) {
                        bone.setTrackingMatrices(true);
                    }
                }
            } else {
                float[] laid = entity.laidOnHull(
                    Mth.rotLerp(pt, entity.yRotO, entity.getYRot()) + Mth.rotLerp(pt, entity.turretO, entity.turret), Mth.lerp(pt, entity.gunO, entity.gun)
                );
                this.getBone("turret").ifPresent(b -> b.setRotY(-laid[0] * (float) (Math.PI / 180.0)));
                this.getBone("gun").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
                this.getBone("barrel").ifPresent(b -> b.setPosZ(entity.recoil * 3.0F));
                this.getBone("sensor")
                    .ifPresent(
                        b -> b.setRotY(Mth.sin(Mth.lerp(pt, entity.sensorO, entity.sensor) * (float) (Math.PI / 180.0)) * 25.0F * (float) (Math.PI / 180.0))
                    );
                this.runningGear(entity, pt, "r", entity.trackPosRO, entity.trackPosR, entity.wheelRO, entity.wheelR);
                this.runningGear(entity, pt, "l", entity.trackPosLO, entity.trackPosL, entity.wheelLO, entity.wheelL);
            }
        }

        private void runningGear(DerivatsiyaEntity e, float pt, String side, double runO, double run, float[] travelO, float[] travel) {
            double px = Mth.lerp(pt, runO, run) * 16.0;

            for (int i = 0; i < DerivatsiyaEntity.WHEEL_Z.length; i++) {
                float t = Mth.lerp(pt, travelO[i], travel[i]);
                this.getBone("roadwheel_" + side + (i + 1)).ifPresent(b -> {
                    b.setRotX((float)(-px / 5.0));
                    b.setPosY(t);
                });
            }

            for (int i = 1; i <= DerivatsiyaRenderer.ROLLER_Z.length; i++) {
                this.getBone("roller_" + side.toUpperCase(Locale.ROOT) + i).ifPresent(b -> b.setRotX((float)(-px / 1.5)));
            }

            this.getBone("sprocket_" + side).ifPresent(b -> b.setRotX((float)(-px / 4.5)));
            this.getBone("idler_" + side).ifPresent(b -> b.setRotX((float)(-px / 4.5)));
        }
    }
}
