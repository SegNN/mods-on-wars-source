package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.ShellEntity;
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
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class HowitzerRenderer extends GeoEntityRenderer<HowitzerEntity> {
    static final HowitzerRenderer.Gear AKATSIYA = new HowitzerRenderer.Gear(
        6.0,
        5.1,
        -49.0,
        11.0,
        4.4,
        51.6,
        11.3,
        4.2,
        new double[]{30.4, 4.4, -12.6, -30.6},
        13.7,
        1.6,
        0.45,
        3.85F,
        new TrackLinks.Skin(0.9, 4.0, 512, 640, 206.0F, 0.0F, 216.0F, 4.0F, 309.0F, 231.0F, 313.0F, 232.0F)
    );
    static final HowitzerRenderer.Gear M109 = new HowitzerRenderer.Gear(
        6.3,
        5.3,
        -46.5,
        9.6,
        3.9,
        44.0,
        10.4,
        3.6,
        new double[0],
        0.0,
        0.0,
        0.5,
        3.3F,
        new TrackLinks.Skin(1.0, 4.0, 512, 768, 83.0F, 0.0F, 92.0F, 4.0F, 218.0F, 230.0F, 222.0F, 231.0F)
    );
    static final HowitzerRenderer.Gear PZH2000 = new HowitzerRenderer.Gear(
        6.65,
        5.85,
        -55.9,
        13.5,
        5.35,
        50.0,
        14.05,
        5.15,
        new double[]{29.0, 16.5, -11.5, -36.0},
        16.8,
        1.0,
        0.4,
        4.7F,
        new TrackLinks.Skin(0.8, 4.0, 512, 768, 49.0F, 0.0F, 61.0F, 4.0F, 138.0F, 249.0F, 142.0F, 250.0F)
    );
    private final HowitzerRenderer.Gear gear;
    private ResourceLocation bakedTexture;
    private String bakedModel;
    private HowitzerEntity current;
    private float partialTick;
    private boolean glowing;

    public HowitzerRenderer(Context context, HowitzerRenderer.Gear gear) {
        super(context, new HowitzerRenderer.Model(gear));
        this.gear = gear;
        this.shadowRadius = 2.0F;
        this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(MeshLayer.unbaked(this));
        this.addRenderLayer(
            new AutoGlowingGeoLayer<HowitzerEntity>(this) {
                public void render(
                    PoseStack poseStack,
                    HowitzerEntity animatable,
                    BakedGeoModel bakedModel,
                    RenderType renderType,
                    MultiBufferSource bufferSource,
                    VertexConsumer buffer,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
                ) {
                    if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                        HowitzerRenderer.this.glowing = true;
                        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                        HowitzerRenderer.this.glowing = false;
                    }
                }
            }
        );
    }

    public void render(HowitzerEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.bakedTexture = this.getTextureLocation(entity);
        this.bakedModel = HowitzerRenderer.Model.name(entity);
        this.current = entity;
        this.partialTick = partialTick;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        HowitzerEntity animatable,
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
            } else if (!NetCloth.draw(this, bone, poseStack, buffer, packedLight, packedOverlay, colour)) {
                if (BakedModels.available()) {
                    BakedModels.drawBone(this, this.bakedModel, bone, poseStack, this.bakedTexture, packedLight);
                } else {
                    super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
                }
            }
        }
    }

    private List<TrackLinks.Wheel> belt(HowitzerEntity e, boolean right) {
        float[] now = right ? e.wheelR : e.wheelL;
        float[] before = right ? e.wheelRO : e.wheelLO;
        double[] z = e.gun.wheelZ;
        List<TrackLinks.Wheel> wheels = new ArrayList<>();

        for (int i = 0; i < z.length; i++) {
            wheels.add(
                new TrackLinks.Wheel(
                    z[i], this.gear.wheelY() + Mth.lerp(this.partialTick, before[i], now[i]), this.gear.wheelY() - this.gear.halfThick(), this.gear.wheelY()
                )
            );
        }

        wheels.add(new TrackLinks.Wheel(this.gear.rearZ(), this.gear.rearY(), this.gear.rearR() + this.gear.halfThick()));
        if (this.gear.rollerZ().length > 0) {
            for (double rz : this.gear.rollerZ()) {
                wheels.add(new TrackLinks.Wheel(rz, this.gear.rollerY(), this.gear.rollerR() + this.gear.halfThick()));
            }
        } else {
            for (int i = z.length - 1; i >= 0; i--) {
                wheels.add(
                    new TrackLinks.Wheel(
                        z[i],
                        this.gear.wheelY() + Mth.lerp(this.partialTick, before[i], now[i]),
                        this.gear.wheelR() + this.gear.halfThick(),
                        this.gear.wheelY()
                    )
                );
            }
        }

        wheels.add(new TrackLinks.Wheel(this.gear.frontZ(), this.gear.frontY(), this.gear.frontR() + this.gear.halfThick()));
        return wheels;
    }

    protected void applyRotations(HowitzerEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.rollO, entity.roll)));
    }

    record Gear(
        double wheelY,
        double wheelR,
        double frontZ,
        double frontY,
        double frontR,
        double rearZ,
        double rearY,
        double rearR,
        double[] rollerZ,
        double rollerY,
        double rollerR,
        double halfThick,
        float halfWidth,
        TrackLinks.Skin skin
    ) {
    }

    static class Model extends GeoModel<HowitzerEntity> {
        private final HowitzerRenderer.Gear gear;

        Model(HowitzerRenderer.Gear gear) {
            this.gear = gear;
        }

        static String name(HowitzerEntity entity) {
            return entity.isWreck() ? entity.gun.model + "_wreck" : entity.gun.model;
        }

        public ResourceLocation getModelResource(HowitzerEntity entity) {
            return IronDrone.id("geo/entity/" + name(entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(HowitzerEntity entity) {
            return IronDrone.id("textures/entity/" + name(entity) + ".png");
        }

        public ResourceLocation getAnimationResource(HowitzerEntity entity) {
            return IronDrone.id("animations/entity/" + entity.gun.model + ".animation.json");
        }

        public void setCustomAnimations(HowitzerEntity entity, long instanceId, AnimationState<HowitzerEntity> state) {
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
                if (entity.stance() == HowitzerEntity.Stance.DEPLOYED) {
                    float[] laid = entity.laidOnHull(
                        Mth.rotLerp(pt, entity.yRotO, entity.getYRot()) + Mth.rotLerp(pt, entity.turretO, entity.turret),
                        Mth.lerp(pt, entity.gunO, entity.gunShown)
                    );
                    this.getBone("turret").ifPresent(b -> b.setRotY(-laid[0] * (float) (Math.PI / 180.0)));
                    this.getBone("gun").ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
                } else {
                    float yaw = Mth.rotLerp(pt, entity.turretO, entity.turret);
                    this.getBone("turret").ifPresent(b -> b.setRotY(-yaw * (float) (Math.PI / 180.0)));
                    if (entity.stance() == HowitzerEntity.Stance.STOWED) {
                        this.getBone("gun").ifPresent(BoneRest::rest);
                    }
                }

                this.runningGear(entity, pt, "R", entity.trackPosRO, entity.trackPosR, entity.wheelRO, entity.wheelR);
                this.runningGear(entity, pt, "L", entity.trackPosLO, entity.trackPosL, entity.wheelLO, entity.wheelL);
            }
        }

        private void runningGear(HowitzerEntity e, float pt, String side, double runO, double run, float[] travelO, float[] travel) {
            double px = Mth.lerp(pt, runO, run) * 16.0;

            for (int i = 0; i < e.gun.wheelZ.length; i++) {
                float t = Mth.lerp(pt, travelO[i], travel[i]);
                this.getBone("wheel_" + side + (i + 1)).ifPresent(b -> {
                    b.setRotX((float)(-px / this.gear.wheelR()));
                    b.setPosY(t);
                });
            }

            for (int i = 1; i <= this.gear.rollerZ().length; i++) {
                this.getBone("roller_" + side + i).ifPresent(b -> b.setRotX((float)(-px / this.gear.rollerR())));
            }

            this.getBone("sprocket_" + side).ifPresent(b -> b.setRotX((float)(-px / this.gear.frontR())));
            this.getBone("idler_" + side).ifPresent(b -> b.setRotX((float)(-px / this.gear.rearR())));
        }
    }

    static class Shell extends GeoEntityRenderer<ShellEntity> {
        Shell(Context context, String model) {
            super(context, new DefaultedEntityGeoModel(IronDrone.id(model)));
            this.shadowRadius = 0.0F;
        }

        protected void applyRotations(ShellEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
            float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
            float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        }
    }
}
