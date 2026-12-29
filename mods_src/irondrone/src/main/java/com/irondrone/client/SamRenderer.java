package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.CanisterCovers;
import com.irondrone.entity.OsaEntity;
import com.irondrone.entity.PantsirSaEntity;
import com.irondrone.entity.PatriotEntity;
import com.irondrone.entity.RolandEntity;
import com.irondrone.entity.SamVehicle;
import com.irondrone.entity.Trailer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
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

public class SamRenderer extends GeoEntityRenderer<SamVehicle> {
    static final HowitzerRenderer.Gear TOR = new HowitzerRenderer.Gear(
        5.5,
        4.5,
        -44.0,
        8.75,
        4.0,
        47.0,
        8.75,
        4.0,
        new double[]{29.5, 2.5, -25.5},
        11.5,
        1.25,
        0.5,
        4.0F,
        new TrackLinks.Skin(1.0, 4.0, 512, 896, 217.0F, 0.0F, 227.0F, 4.0F, 214.0F, 268.0F, 218.0F, 269.0F)
    );
    static final HowitzerRenderer.Gear ROLAND = new HowitzerRenderer.Gear(
        11.0,
        11.0,
        -47.0,
        11.0,
        11.0,
        50.0,
        11.0,
        11.0,
        new double[0],
        0.0,
        1.0,
        0.5,
        4.0F,
        new TrackLinks.Skin(1.0, 3.0, 512, 1088, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)
    );
    static final HowitzerRenderer.Gear OSA = new HowitzerRenderer.Gear(
        11.2,
        11.2,
        -52.8,
        11.2,
        11.2,
        59.2,
        11.2,
        11.2,
        new double[0],
        0.0,
        1.0,
        0.5,
        4.0F,
        new TrackLinks.Skin(1.0, 3.0, 512, 1152, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)
    );
    static final HowitzerRenderer.Gear TOR_M2KM = new HowitzerRenderer.Gear(
        10.0,
        10.0,
        -54.0,
        10.0,
        10.0,
        53.0,
        10.0,
        10.0,
        new double[0],
        0.0,
        1.0,
        0.5,
        3.5F,
        new TrackLinks.Skin(1.0, 3.0, 512, 512, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)
    );
    static final HowitzerRenderer.Gear IRIS_T = new HowitzerRenderer.Gear(
        11.0,
        11.0,
        -58.0,
        11.0,
        11.0,
        52.0,
        11.0,
        11.0,
        new double[0],
        0.0,
        1.0,
        0.5,
        3.5F,
        new TrackLinks.Skin(1.0, 3.0, 512, 1024, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)
    );
    static final HowitzerRenderer.Gear S300 = new HowitzerRenderer.Gear(
        12.5,
        12.5,
        -56.0,
        12.5,
        12.5,
        66.0,
        12.5,
        12.5,
        new double[0],
        0.0,
        1.0,
        0.5,
        3.5F,
        new TrackLinks.Skin(1.0, 3.0, 512, 1152, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)
    );
    static final HowitzerRenderer.Gear PATRIOT = new HowitzerRenderer.Gear(
        11.0,
        11.0,
        -47.0,
        11.0,
        11.0,
        50.0,
        11.0,
        11.0,
        new double[0],
        0.0,
        1.0,
        0.5,
        4.0F,
        new TrackLinks.Skin(1.0, 3.0, 512, 1024, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)
    );
    static final HowitzerRenderer.Gear TOR_M2DT = new HowitzerRenderer.Gear(
        6.8,
        6.3,
        -51.0,
        10.0,
        4.5,
        48.5,
        9.5,
        4.2,
        new double[0],
        0.0,
        1.0,
        0.5,
        6.0F,
        new TrackLinks.Skin(1.0, 4.0, 1024, 1024, 376.0F, 0.0F, 391.0F, 4.0F, 918.0F, 277.0F, 922.0F, 278.0F)
    );
    static final HowitzerRenderer.Gear PANTSIR_SA = new HowitzerRenderer.Gear(
        6.8,
        6.3,
        -51.0,
        10.0,
        4.5,
        48.5,
        9.5,
        4.2,
        new double[0],
        0.0,
        1.0,
        0.5,
        6.0F,
        new TrackLinks.Skin(1.0, 4.0, 1024, 960, 376.0F, 0.0F, 391.0F, 4.0F, 312.0F, 275.0F, 316.0F, 276.0F)
    );
    static final HowitzerRenderer.Gear BUK = new HowitzerRenderer.Gear(
        6.0,
        5.1,
        -37.0,
        11.5,
        4.4,
        47.0,
        11.5,
        4.6,
        new double[]{31.0, 5.0, -21.0},
        14.5,
        1.5,
        0.5,
        3.7F,
        new TrackLinks.Skin(1.0, 4.0, 512, 960, 471.0F, 0.0F, 481.0F, 4.0F, 98.0F, 328.0F, 102.0F, 329.0F)
    );
    static final HowitzerRenderer.Gear BUK_M3 = new HowitzerRenderer.Gear(
        6.0,
        5.0,
        -59.0,
        12.0,
        4.4,
        47.0,
        11.5,
        5.0,
        new double[]{28.0, 1.0, -12.0, -39.0},
        14.5,
        1.5,
        0.5,
        4.0F,
        new TrackLinks.Skin(1.0, 4.0, 512, 1088, 371.0F, 0.0F, 381.0F, 4.0F, 381.0F, 379.0F, 385.0F, 380.0F)
    );
    private static final double[] TRAILER_WHEEL_Z = new double[]{98.0, 112.6, 127.2, 141.8, 156.4, 171.0};
    private static final double TRAILER_FRONT_Z = 83.0;
    private static final double TRAILER_REAR_Z = 182.0;
    private static final float WHEEL_LOCK = 32.0F;
    private final HowitzerRenderer.Gear gear;
    private final double[] wheelZ;
    private ResourceLocation bakedTexture;
    private String bakedModel;
    private SamVehicle current;
    private float partialTick;
    private boolean glowing;

    public SamRenderer(Context context, HowitzerRenderer.Gear gear, String model, double[] wheelZ) {
        super(context, new SamRenderer.Model(gear, model, wheelZ));
        this.gear = gear;
        this.wheelZ = wheelZ;
        this.shadowRadius = 2.0F;
        this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(MeshLayer.unbaked(this));
        this.addRenderLayer(
            new AutoGlowingGeoLayer<SamVehicle>(this) {
                public void render(
                    PoseStack poseStack,
                    SamVehicle animatable,
                    BakedGeoModel bakedModel,
                    RenderType renderType,
                    MultiBufferSource bufferSource,
                    VertexConsumer buffer,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
                ) {
                    if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                        SamRenderer.this.glowing = true;
                        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                        SamRenderer.this.glowing = false;
                    }
                }
            }
        );
    }

    public void render(SamVehicle entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.bakedTexture = this.getTextureLocation(entity);
        this.bakedModel = ((SamRenderer.Model)this.getGeoModel()).name(entity);
        this.current = entity;
        this.partialTick = partialTick;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        SamVehicle animatable,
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
            boolean right = bone.getName().equals("track_R");
            if ((right || bone.getName().equals("track_L")) && this.current != null && !this.current.isWreck() && TrackLinks.near(poseStack)) {
                float x = bone.getPivotX();
                double run = Mth.lerp(
                        this.partialTick, right ? this.current.trackPosRO : this.current.trackPosLO, right ? this.current.trackPosR : this.current.trackPosL
                    )
                    * 16.0;
                TrackLinks.draw(
                    poseStack,
                    buffer,
                    this.gear.skin(),
                    this.belt(this.current, right),
                    TrackLinks.ground(this.current, right, this.partialTick),
                    x - this.gear.halfWidth(),
                    x + this.gear.halfWidth(),
                    run,
                    packedLight,
                    packedOverlay
                );
            } else {
                boolean right2 = bone.getName().equals("track2_R");
                if ((right2 || bone.getName().equals("track2_L"))
                    && this.current instanceof Trailer.Carrier carrier
                    && !this.current.isWreck()
                    && TrackLinks.near(poseStack)) {
                    Trailer t = carrier.trailer();
                    float x = bone.getPivotX();
                    List<TrackLinks.Wheel> wheels = new ArrayList<>();

                    for (double z : TRAILER_WHEEL_Z) {
                        wheels.add(new TrackLinks.Wheel(z, this.gear.wheelY(), this.gear.wheelY() - this.gear.halfThick()));
                    }

                    wheels.add(new TrackLinks.Wheel(182.0, this.gear.rearY(), this.gear.rearR() + this.gear.halfThick()));
                    wheels.add(new TrackLinks.Wheel(83.0, this.gear.frontY(), this.gear.frontR() + this.gear.halfThick()));
                    TrackLinks.draw(
                        poseStack,
                        buffer,
                        this.gear.skin(),
                        wheels,
                        x - this.gear.halfWidth(),
                        x + this.gear.halfWidth(),
                        Mth.lerp(this.partialTick, t.runO, t.run) * 16.0,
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
    }

    private List<TrackLinks.Wheel> belt(SamVehicle e, boolean right) {
        float[] now = right ? e.wheelR : e.wheelL;
        float[] before = right ? e.wheelRO : e.wheelLO;
        List<TrackLinks.Wheel> wheels = new ArrayList<>();

        for (int i = 0; i < this.wheelZ.length; i++) {
            wheels.add(
                new TrackLinks.Wheel(
                    this.wheelZ[i],
                    this.gear.wheelY() + Mth.lerp(this.partialTick, before[i], now[i]),
                    this.gear.wheelY() - this.gear.halfThick(),
                    this.gear.wheelY()
                )
            );
        }

        wheels.add(new TrackLinks.Wheel(this.gear.rearZ(), this.gear.rearY(), this.gear.rearR() + this.gear.halfThick()));

        for (double rz : this.gear.rollerZ()) {
            wheels.add(new TrackLinks.Wheel(rz, this.gear.rollerY(), this.gear.rollerR() + this.gear.halfThick()));
        }

        wheels.add(new TrackLinks.Wheel(this.gear.frontZ(), this.gear.frontY(), this.gear.frontR() + this.gear.halfThick()));
        return wheels;
    }

    protected void applyRotations(SamVehicle entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.rollO, entity.roll)));
    }

    static class Model extends GeoModel<SamVehicle> {
        private final HowitzerRenderer.Gear gear;
        private final String model;
        private final double[] wheelZ;

        Model(HowitzerRenderer.Gear gear, String model, double[] wheelZ) {
            this.gear = gear;
            this.model = model;
            this.wheelZ = wheelZ;
        }

        String name(SamVehicle entity) {
            return entity.isWreck() ? this.model + "_wreck" : this.model;
        }

        public ResourceLocation getModelResource(SamVehicle entity) {
            return IronDrone.id("geo/entity/" + this.name(entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(SamVehicle entity) {
            return IronDrone.id("textures/entity/" + this.name(entity) + ".png");
        }

        public ResourceLocation getAnimationResource(SamVehicle entity) {
            return IronDrone.id("animations/entity/" + this.model + ".animation.json");
        }

        public void setCustomAnimations(SamVehicle entity, long instanceId, AnimationState<SamVehicle> state) {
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
                this.getBone("turret").ifPresent(b -> b.setRotY(-entity.turretShown(pt) * (float) (Math.PI / 180.0)));
                float wheel = Mth.lerp(pt, entity.wheelTurnO, entity.wheelTurn) * 32.0F * (float) (Math.PI / 180.0);
                this.getBone("steering_wheel").ifPresent(b -> b.setRotY(wheel * 8.0F));
                this.getBone("search_radar").ifPresent(b -> b.setRotY(-entity.radarShown(pt) * (float) (Math.PI / 180.0)));
                int ammo = entity.ammo();
                if (entity instanceof PantsirSaEntity sa) {
                    if (sa.launcherUp()) {
                        float e = Mth.lerp(pt, sa.launcherO, sa.launcher) * (float) (Math.PI / 180.0);
                        this.getBone("launcher").ifPresent(b -> b.setRotX(e));
                        this.getBone("track_radar").ifPresent(b -> b.setRotX(e));
                    } else if (sa.stage() == SamVehicle.Stage.DOWN) {
                        this.getBone("launcher").ifPresent(BoneRest::rest);
                        this.getBone("track_radar").ifPresent(BoneRest::rest);
                    }
                }

                if (entity instanceof OsaEntity osa) {
                    float e = (Math.max(23.0F, Mth.lerp(pt, osa.launcherO, osa.launcher)) - 23.0F) * (float) (Math.PI / 180.0);
                    this.getBone("launcher_l").ifPresent(b -> b.setRotX(e));
                    this.getBone("launcher_r").ifPresent(b -> b.setRotX(e));
                }

                if (entity instanceof RolandEntity roland) {
                    if (roland.armsUp()) {
                        float e = Mth.lerp(pt, roland.launcherO, roland.launcher) * (float) (Math.PI / 180.0);
                        this.getBone("launcher_l").ifPresent(b -> b.setRotX(e));
                        this.getBone("launcher_r").ifPresent(b -> b.setRotX(e));
                    }

                    this.loaded("missile_l", ammo >= 1);
                    this.loaded("missile_r", ammo >= 2);
                    this.getBone("container_l_cap").ifPresent(b -> b.setHidden(ammo < 1));
                    this.getBone("container_r_cap").ifPresent(b -> b.setHidden(ammo < 2));
                } else if (entity instanceof CanisterCovers.Holder covered) {
                    for (int k = 0; k < entity.tubes(); k++) {
                        int c = k;
                        if (covered.coverOn(c)) {
                            this.loaded("missile_" + c, true);
                            this.getBone("missile_" + c).ifPresent(BoneRest::rest);
                        } else {
                            this.getBone("missile_" + c).ifPresent(b -> b.setHidden(!covered.coverFlying(c)));
                        }
                    }
                } else {
                    for (int kx = 0; kx < entity.tubes(); kx++) {
                        this.loaded("missile_" + kx, kx < ammo);
                    }
                }

                if (entity instanceof Trailer.Carrier carrier) {
                    Trailer t = carrier.trailer();
                    float bend = t.bend(pt);
                    this.getBone("trailer").ifPresent(b -> {
                        b.setRotY(-bend * (float) (Math.PI / 180.0));
                        b.setRotX(-t.pitch(pt) * (float) (Math.PI / 180.0));
                    });
                    boolean along = entity instanceof PatriotEntity p && p.lowered();
                    this.getBone("turret").ifPresent(b -> b.setRotY(along ? 0.0F : -(entity.turretShown(pt) - bend) * (float) (Math.PI / 180.0)));
                    double px = Mth.lerp(pt, t.runO, t.run) * 16.0;

                    for (String side : new String[]{"L", "R"}) {
                        for (int i = 1; i <= SamRenderer.TRAILER_WHEEL_Z.length; i++) {
                            this.getBone("wheel2_" + side + i).ifPresent(b -> b.setRotX((float)(-px / this.gear.wheelR())));
                        }

                        this.getBone("sprocket2_" + side).ifPresent(b -> b.setRotX((float)(-px / this.gear.frontR())));
                        this.getBone("idler2_" + side).ifPresent(b -> b.setRotX((float)(-px / this.gear.rearR())));
                    }
                }

                this.runningGear(entity, pt, "R", entity.trackPosRO, entity.trackPosR, entity.wheelRO, entity.wheelR);
                this.runningGear(entity, pt, "L", entity.trackPosLO, entity.trackPosL, entity.wheelLO, entity.wheelL);
            }
        }

        private void loaded(String bone, boolean in) {
            this.getBone(bone).ifPresent(b -> {
                b.setHidden(!in);
                if (in) {
                    b.setScaleX(1.0F);
                    b.setScaleY(1.0F);
                    b.setScaleZ(1.0F);
                    b.setPosX(0.0F);
                    b.setPosY(0.0F);
                    b.setPosZ(0.0F);
                }
            });
        }

        private void runningGear(SamVehicle e, float pt, String side, double runO, double run, float[] travelO, float[] travel) {
            double px = Mth.lerp(pt, runO, run) * 16.0;

            for (int i = 0; i < this.wheelZ.length; i++) {
                float t = Mth.lerp(pt, travelO[i], travel[i]);
                this.getBone("wheel_" + side + (i + 1)).ifPresent(b -> {
                    b.setRotX((float)(-px / this.gear.wheelR()));
                    b.setPosY(t);
                });
            }

            for (int i = 1; i <= this.gear.rollerZ().length; i++) {
                this.getBone("roller_" + side + i).ifPresent(b -> b.setRotX((float)(-px / this.gear.rollerR())));
            }

            this.getBone("sprocket_" + side).ifPresent(b -> b.setRotX((float)(-px / this.endR(b))));
            this.getBone("idler_" + side).ifPresent(b -> b.setRotX((float)(-px / this.endR(b))));
        }

        private double endR(GeoBone b) {
            return Math.abs(b.getPivotZ() - this.gear.frontZ()) < Math.abs(b.getPivotZ() - this.gear.rearZ()) ? this.gear.frontR() : this.gear.rearR();
        }
    }
}
