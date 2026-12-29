package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.Trailer;
import com.irondrone.entity.WheeledVehicle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class WheeledRenderer<T extends WheeledVehicle & GeoEntity> extends GeoEntityRenderer<T> {
    private String bakedName;
    private ResourceLocation bakedTexture;
    private boolean glowing;

    public WheeledRenderer(Context context, WheeledRenderer.Model<T> model) {
        super(context, model);
        this.shadowRadius = 2.2F;
        this.addRenderLayer(new WheeledRenderer.WreckGlow<T>(this));
        this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(MeshLayer.unbaked(this));
    }

    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.bakedName = ((WheeledRenderer.Model)this.getGeoModel()).name(entity);
        this.bakedTexture = this.getTextureLocation(entity);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        T animatable,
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
                BakedModels.drawBone(this, this.bakedName, bone, poseStack, this.bakedTexture, packedLight);
            } else if (this.glowing) {
                LampLayers.renderLit(this, poseStack, bone, buffer, packedLight, packedOverlay, colour);
            } else {
                super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
            }
        }
    }

    protected void applyRotations(T entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
        float roll = Mth.rotLerp(partialTick, entity.rollO, entity.roll);
        if (entity.suspension.rolls) {
            poseStack.translate(0.0, entity.suspension.massHeight, 0.0);
            poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
            poseStack.translate(0.0, -entity.suspension.massHeight, 0.0);
        } else {
            poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        }
    }

    private static float turned(float angle, double arm, double right) {
        if (!(Math.abs(angle) < 0.001) && !(arm <= 0.0)) {
            double radius = arm / Math.tan(angle);
            return Math.abs(radius) < 2.0 * Math.abs(right) ? angle : (float)Math.atan(arm / (radius + right));
        } else {
            return angle;
        }
    }

    public static class Model<T extends WheeledVehicle & GeoEntity> extends GeoModel<T> {
        private static final double TRAILER_WHEEL_R = 11.0;
        private static final String[] WIPERS = new String[]{"wiper_l", "wiper_r", "wiper_tilt_l", "wiper_tilt_r"};
        private final Function<T, String> name;
        private final ResourceLocation animations;
        private final WheeledRenderer.Rig rig;

        public Model(Function<T, String> name, String family, WheeledRenderer.Rig rig) {
            this.name = name;
            this.animations = IronDrone.id("animations/entity/" + family + ".animation.json");
            this.rig = rig;
        }

        public String name(T entity) {
            return entity.isWreck() ? this.name.apply(entity) + "_wreck" : this.name.apply(entity);
        }

        public ResourceLocation getModelResource(T entity) {
            return IronDrone.id("geo/entity/" + this.name(entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(T entity) {
            return IronDrone.id("textures/entity/" + this.name(entity) + ".png");
        }

        public ResourceLocation getAnimationResource(T entity) {
            return this.animations;
        }

        public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
            super.setCustomAnimations(entity, instanceId, state);
            NetCloth.pose(this, entity);

            for (String wiper : WIPERS) {
                this.getBone(wiper).ifPresent(b -> b.setHidden(true));
            }

            if (entity.isWreck()) {
                for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
                    if (bone.getName().startsWith("fx_")) {
                        bone.setTrackingMatrices(true);
                    }
                }
            } else {
                float pt = state.getPartialTick();
                WheeledVehicle.Axles axles = entity.axles;
                float spinLeft = (float)(-Mth.lerp(pt, entity.rolledLO, entity.rolledL) / axles.wheelRadius());
                float spinRight = (float)(-Mth.lerp(pt, entity.rolledRO, entity.rolledR) / axles.wheelRadius());
                float steer = Mth.lerp(pt, entity.steerShownO, entity.steerShown) * axles.lock() * (float) (Math.PI / 180.0);

                for (int i = 0; i < this.rig.axles().length && i < axles.forward().length; i++) {
                    float travel = Mth.lerp(pt, entity.axleTravelO[i], entity.axleTravel[i]);
                    float tilt = Mth.lerp(pt, entity.axleTiltO[i], entity.axleTilt[i]);
                    this.getBone(this.rig.axles()[i]).ifPresent(b -> {
                        b.setPosY(travel);
                        b.setRotZ(-tilt);
                    });
                    this.getBone(this.rig.wheelsLeft()[i]).ifPresent(b -> b.setRotX(spinLeft));
                    this.getBone(this.rig.wheelsRight()[i]).ifPresent(b -> b.setRotX(spinRight));
                    float angle = (float)(steer * axles.steer()[i]);
                    if (angle != 0.0F || axles.steer()[i] != 0.0) {
                        double arm = axles.wheelbase() - (axles.forward()[0] - axles.forward()[i]);
                        float left = WheeledRenderer.turned(angle, arm, -axles.halfTrack());
                        float right = WheeledRenderer.turned(angle, arm, axles.halfTrack());
                        this.getBone(this.rig.steerLeft()[i]).ifPresent(b -> b.setRotY(left));
                        this.getBone(this.rig.steerRight()[i]).ifPresent(b -> b.setRotY(right));
                    }
                }

                this.getBone("steering_wheel").ifPresent(b -> b.setRotY(steer * 8.0F));
                if (entity instanceof Trailer.Carrier carrier) {
                    Trailer t = carrier.trailer();
                    float bend = t.bend(pt);
                    float pitch = t.pitch(pt);
                    this.getBone("trailer").ifPresent(b -> {
                        b.setRotY(-bend * (float) (Math.PI / 180.0));
                        b.setRotX(-pitch * (float) (Math.PI / 180.0));
                    });
                    float roll = (float)(-Mth.lerp(pt, t.runO, t.run) * 16.0 / 11.0);

                    for (String side : new String[]{"L", "R"}) {
                        for (int k = 1; k <= 3; k++) {
                            this.getBone("wheel2_" + side + k).ifPresent(b -> b.setRotX(roll));
                        }
                    }
                }

                if (entity instanceof RadarTruckEntity radar) {
                    float yaw = radar.antennaYaw(pt) * (float) (Math.PI / 180.0);
                    this.getBone("antenna_mount").ifPresent(b -> b.setRotY(yaw));
                }
            }
        }
    }

    public record Rig(String[] axles, String[] wheelsLeft, String[] wheelsRight, String[] steerLeft, String[] steerRight) {
        public static final WheeledRenderer.Rig KAMAZ = new WheeledRenderer.Rig(
            new String[]{"axle_f", "axle_m", "axle_r"},
            new String[]{"wheel_fl", "wheel_ml", "wheel_rl"},
            new String[]{"wheel_fr", "wheel_mr", "wheel_rr"},
            new String[]{"steer_fl", "", ""},
            new String[]{"steer_fr", "", ""}
        );
        public static final WheeledRenderer.Rig CAR = new WheeledRenderer.Rig(
            new String[]{"axle_f", "axle_r"},
            new String[]{"wheel_fl", "wheel_rl"},
            new String[]{"wheel_fr", "wheel_rr"},
            new String[]{"steer_fl", ""},
            new String[]{"steer_fr", ""}
        );

        public static WheeledRenderer.Rig numbered(int axles) {
            String[] a = new String[axles];
            String[] wl = new String[axles];
            String[] wr = new String[axles];
            String[] sl = new String[axles];
            String[] sr = new String[axles];

            for (int i = 0; i < axles; i++) {
                a[i] = "axle_" + (i + 1);
                wl[i] = "wheel_" + (i + 1) + "l";
                wr[i] = "wheel_" + (i + 1) + "r";
                sl[i] = "steer_" + (i + 1) + "l";
                sr[i] = "steer_" + (i + 1) + "r";
            }

            return new WheeledRenderer.Rig(a, wl, wr, sl, sr);
        }
    }

    private static class WreckGlow<T extends WheeledVehicle & GeoEntity> extends AutoGlowingGeoLayer<T> {
        private final WheeledRenderer<T> renderer;

        WreckGlow(WheeledRenderer<T> renderer) {
            super(renderer);
            this.renderer = renderer;
        }

        public void render(
            PoseStack poseStack,
            T animatable,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay
        ) {
            if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                this.renderer.glowing = true;
                super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                this.renderer.glowing = false;
            }
        }
    }
}
