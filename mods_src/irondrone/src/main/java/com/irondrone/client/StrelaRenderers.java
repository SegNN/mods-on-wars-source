package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

public final class StrelaRenderers {
    private StrelaRenderers() {
    }

    public static class Missile extends GeoEntityRenderer<StrelaMissileEntity> {
        private static final float AXIS_Y = 0.125F;

        public Missile(Context context) {
            super(context, new DefaultedEntityGeoModel(IronDrone.id("strela_missile")));
            this.shadowRadius = 0.0F;
            this.addRenderLayer(new MeshLayer(this, "strela_missile"));
        }

        public boolean shouldRender(StrelaMissileEntity entity, Frustum frustum, double camX, double camY, double camZ) {
            return !FarDrones.drawnFar(entity, camX, camY, camZ) && super.shouldRender(entity, frustum, camX, camY, camZ);
        }

        public ResourceLocation getTextureLocation(StrelaMissileEntity entity) {
            return ThermalSight.signature(entity) ? ThermalSight.BLANK : super.getTextureLocation(entity);
        }

        public Color getRenderColor(StrelaMissileEntity entity, float partialTick, int packedLight) {
            return ThermalSight.signature(entity) ? new Color(-65281) : super.getRenderColor(entity, partialTick, packedLight);
        }

        public void render(StrelaMissileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, ThermalSight.signature(entity) ? 15728880 : packedLight);
        }

        protected void applyRotations(
            StrelaMissileEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale
        ) {
            float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
            float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            poseStack.translate(0.0F, 0.125F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        }
    }

    public static class Vehicle extends GeoEntityRenderer<Strela10Entity> {
        private static final double WHEEL_Y = 6.5;
        private static final double WHEEL_R = 5.5;
        private static final double END_Y = 11.0;
        private static final double END_R = 4.4;
        private static final double SPROCKET_Z = -43.0;
        private static final double IDLER_Z = 41.0;
        private static final double BELT_WHEEL = 6.0;
        private static final double BELT_END = 5.3;
        private static final float TRACK_X = 21.0F;
        private static final float TRACK_HALF = 3.0F;
        private static final TrackLinks.Skin TRACK = new TrackLinks.Skin(1.0, 4.0, 512, 576, 151.0F, 0.0F, 159.0F, 4.0F, 85.0F, 200.0F, 89.0F, 201.0F);
        private ResourceLocation bakedTexture;
        private String bakedModel;
        private Strela10Entity current;
        private float partialTick;
        private boolean glowing;

        public Vehicle(Context context) {
            super(context, new StrelaRenderers.VehicleModel());
            this.shadowRadius = 1.6F;
            this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
            this.addRenderLayer(new MarkingLayer(this));
            this.addRenderLayer(MeshLayer.unbaked(this));
            this.addRenderLayer(
                new AutoGlowingGeoLayer<Strela10Entity>(this) {
                    public void render(
                        PoseStack poseStack,
                        Strela10Entity animatable,
                        BakedGeoModel bakedModel,
                        RenderType renderType,
                        MultiBufferSource bufferSource,
                        VertexConsumer buffer,
                        float partialTick,
                        int packedLight,
                        int packedOverlay
                    ) {
                        if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                            Vehicle.this.glowing = true;
                            super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                            Vehicle.this.glowing = false;
                        }
                    }
                }
            );
        }

        public void render(Strela10Entity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
            this.bakedTexture = this.getTextureLocation(entity);
            this.bakedModel = entity.isWreck() ? "strela10_wreck" : "strela10";
            this.current = entity;
            this.partialTick = partialTick;
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }

        public void actuallyRender(
            PoseStack poseStack,
            Strela10Entity animatable,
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
                    float x = right ? 21.0F : -21.0F;
                    double run = Mth.lerp(
                            this.partialTick,
                            right ? this.current.trackPosRO : this.current.trackPosLO,
                            right ? this.current.trackPosR : this.current.trackPosL
                        )
                        * 16.0;
                    TrackLinks.draw(
                        poseStack,
                        buffer,
                        TRACK,
                        this.belt(this.current, right),
                        TrackLinks.ground(this.current, right, this.partialTick),
                        x - 3.0F,
                        x + 3.0F,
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

        private List<TrackLinks.Wheel> belt(Strela10Entity e, boolean right) {
            float[] now = right ? e.wheelR : e.wheelL;
            float[] before = right ? e.wheelRO : e.wheelLO;
            int n = Strela10Entity.WHEEL_Z.length;
            double[] y = new double[n];

            for (int i = 0; i < n; i++) {
                y[i] = 6.5 + Mth.lerp(this.partialTick, before[i], now[i]);
            }

            List<TrackLinks.Wheel> wheels = new ArrayList<>();

            for (int i = 0; i < n; i++) {
                wheels.add(new TrackLinks.Wheel(Strela10Entity.WHEEL_Z[i], y[i], 6.0, 6.5));
            }

            wheels.add(new TrackLinks.Wheel(41.0, 11.0, 5.3));

            for (int i = n - 1; i >= 0; i--) {
                wheels.add(new TrackLinks.Wheel(Strela10Entity.WHEEL_Z[i], y[i], 6.0, 6.5));
            }

            wheels.add(new TrackLinks.Wheel(-43.0, 11.0, 5.3));
            return wheels;
        }

        protected void applyRotations(Strela10Entity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
            poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.rollO, entity.roll)));
        }
    }

    static class VehicleModel extends DefaultedEntityGeoModel<Strela10Entity> {
        private static final ResourceLocation WRECK_MODEL = IronDrone.id("geo/entity/strela10_wreck.geo.json");
        private static final ResourceLocation WRECK_TEXTURE = IronDrone.id("textures/entity/strela10_wreck.png");
        private static final float HATCH_OPEN = (float) (Math.PI * 5.0 / 9.0);

        VehicleModel() {
            super(IronDrone.id("strela10"));
        }

        public ResourceLocation getModelResource(Strela10Entity entity) {
            return entity.isWreck() ? WRECK_MODEL : super.getModelResource(entity);
        }

        public ResourceLocation getTextureResource(Strela10Entity entity) {
            return entity.isWreck() ? WRECK_TEXTURE : super.getTextureResource(entity);
        }

        public void setCustomAnimations(Strela10Entity entity, long instanceId, AnimationState<Strela10Entity> state) {
            super.setCustomAnimations(entity, instanceId, state);
            NetCloth.pose(this, entity);
            if (!entity.isWreck()) {
                float pt = state.getPartialTick();
                float turret = Mth.rotLerp(pt, entity.turretO, entity.turret);
                float launcher = Mth.lerp(pt, entity.launcherO, entity.launcher);
                this.getBone("turret").ifPresent(b -> b.setRotY(-turret * (float) (Math.PI / 180.0)));
                this.getBone("launcher").ifPresent(b -> b.setRotX(launcher * (float) (Math.PI / 180.0)));
                this.getBone("driver_hatch").ifPresent(b -> b.setRotX(entity.driver() != null ? (float) (Math.PI * 5.0 / 9.0) : 0.0F));
                this.runningGear(entity, pt, "l", entity.trackPosLO, entity.trackPosL, entity.wheelLO, entity.wheelL);
                this.runningGear(entity, pt, "r", entity.trackPosRO, entity.trackPosR, entity.wheelRO, entity.wheelR);
            }
        }

        private void runningGear(Strela10Entity e, float pt, String side, double runO, double run, float[] travelO, float[] travel) {
            double px = Mth.lerp(pt, runO, run) * 16.0;

            for (int i = 0; i < travel.length; i++) {
                float t = Mth.lerp(pt, travelO[i], travel[i]);
                this.getBone("roadwheel_" + side + (i + 1)).ifPresent(b -> {
                    b.setRotX((float)(-px / 5.5));
                    b.setPosY(t);
                });
            }

            this.getBone("sprocket_" + side).ifPresent(b -> b.setRotX((float)(-px / 4.4)));
            this.getBone("idler_" + side).ifPresent(b -> b.setRotX((float)(-px / 4.4)));
        }
    }
}
