package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.TunguskaEntity;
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

public class GepardRenderer extends GeoEntityRenderer<GepardEntity> {
    public static final GepardRenderer.Build GEPARD = new GepardRenderer.Build(
        "gepard_new",
        8.0,
        5.5,
        39.0,
        13.0,
        5.0,
        -49.5,
        13.5,
        4.5,
        new double[]{32.0, 10.0, -12.0, -34.0},
        16.5,
        1.5,
        1.25,
        4.5F,
        new TrackLinks.Skin(2.5, 4.0, 512, 576, 264.0F, 0.0F, 276.0F, 4.0F, 416.0F, 195.0F, 420.0F, 196.0F),
        "radar_spin"
    );
    public static final GepardRenderer.Build SHILKA = new GepardRenderer.Build(
        "shilka",
        6.4,
        5.67,
        43.2,
        9.3,
        4.8,
        -45.8,
        10.6,
        4.2,
        new double[0],
        0.0,
        0.0,
        0.45,
        2.95F,
        new TrackLinks.Skin(0.9, 4.0, 512, 576, 98.0F, 0.0F, 106.0F, 4.0F, 122.0F, 205.0F, 126.0F, 206.0F),
        "search_radar"
    );
    public static final GepardRenderer.Build TUNGUSKA = new GepardRenderer.Build(
        "tunguska",
        5.6,
        4.6,
        46.6,
        12.4,
        4.4,
        -48.0,
        12.4,
        4.4,
        new double[]{29.8, 1.4, -28.0},
        15.2,
        1.6,
        0.5,
        3.6F,
        new TrackLinks.Skin(1.0, 4.0, 512, 640, 193.0F, 0.0F, 202.0F, 4.0F, 113.0F, 239.0F, 117.0F, 240.0F),
        "search_radar",
        new String[]{"gun_l", "gun_r"},
        new String[]{"missiles_l", "missiles_r"},
        "track_radar"
    );
    private final GepardRenderer.Build build;
    private ResourceLocation bakedTexture;
    private String bakedModel;
    private GepardEntity current;
    private float partialTick;
    private boolean glowing;

    public GepardRenderer(Context context) {
        this(context, GEPARD);
    }

    public GepardRenderer(Context context, GepardRenderer.Build build) {
        super(context, new GepardRenderer.Model(build));
        this.build = build;
        this.shadowRadius = 2.0F;
        this.addRenderLayer(new LampLayers(this, on -> this.glowing = on));
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(MeshLayer.unbaked(this));
        this.addRenderLayer(
            new AutoGlowingGeoLayer<GepardEntity>(this) {
                public void render(
                    PoseStack poseStack,
                    GepardEntity animatable,
                    BakedGeoModel bakedModel,
                    RenderType renderType,
                    MultiBufferSource bufferSource,
                    VertexConsumer buffer,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
                ) {
                    if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                        GepardRenderer.this.glowing = true;
                        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                        GepardRenderer.this.glowing = false;
                    }
                }
            }
        );
    }

    public void render(GepardEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.bakedTexture = this.getTextureLocation(entity);
        this.bakedModel = GepardRenderer.Model.name(this.build, entity);
        this.current = entity;
        this.partialTick = partialTick;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    public void actuallyRender(
        PoseStack poseStack,
        GepardEntity animatable,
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
                    this.build.track(),
                    this.belt(this.current, right),
                    TrackLinks.ground(this.current, right, this.partialTick),
                    x - this.build.halfWidth(),
                    x + this.build.halfWidth(),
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

    private List<TrackLinks.Wheel> belt(GepardEntity e, boolean right) {
        float[] now = right ? e.wheelR : e.wheelL;
        float[] before = right ? e.wheelRO : e.wheelLO;
        double[] z = e.wheelZ();
        double t = this.build.halfThick();
        List<TrackLinks.Wheel> wheels = new ArrayList<>();

        for (int i = 0; i < z.length; i++) {
            wheels.add(
                new TrackLinks.Wheel(z[i], this.build.wheelY() + Mth.lerp(this.partialTick, before[i], now[i]), this.build.wheelR() + t, this.build.wheelY())
            );
        }

        wheels.add(new TrackLinks.Wheel(this.build.sprocketZ(), this.build.sprocketY(), this.build.sprocketR() + t));
        if (this.build.rollerZ().length > 0) {
            for (double rz : this.build.rollerZ()) {
                wheels.add(new TrackLinks.Wheel(rz, this.build.rollerY(), this.build.rollerR() + t));
            }
        } else {
            for (int i = z.length - 1; i >= 0; i--) {
                wheels.add(
                    new TrackLinks.Wheel(
                        z[i], this.build.wheelY() + Mth.lerp(this.partialTick, before[i], now[i]), this.build.wheelR() + t, this.build.wheelY()
                    )
                );
            }
        }

        wheels.add(new TrackLinks.Wheel(this.build.idlerZ(), this.build.idlerY(), this.build.idlerR() + t));
        return wheels;
    }

    protected void applyRotations(GepardEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, entity.heaveOffset(partialTick), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchO, entity.pitch)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.rollO, entity.roll)));
    }

    public record Build(
        String model,
        double wheelY,
        double wheelR,
        double sprocketZ,
        double sprocketY,
        double sprocketR,
        double idlerZ,
        double idlerY,
        double idlerR,
        double[] rollerZ,
        double rollerY,
        double rollerR,
        double halfThick,
        float halfWidth,
        TrackLinks.Skin track,
        String radarBone,
        String[] guns,
        String[] launchers,
        String dish
    ) {
        public Build(
            String model,
            double wheelY,
            double wheelR,
            double sprocketZ,
            double sprocketY,
            double sprocketR,
            double idlerZ,
            double idlerY,
            double idlerR,
            double[] rollerZ,
            double rollerY,
            double rollerR,
            double halfThick,
            float halfWidth,
            TrackLinks.Skin track,
            String radarBone
        ) {
            this(
                model,
                wheelY,
                wheelR,
                sprocketZ,
                sprocketY,
                sprocketR,
                idlerZ,
                idlerY,
                idlerR,
                rollerZ,
                rollerY,
                rollerR,
                halfThick,
                halfWidth,
                track,
                radarBone,
                new String[]{"guns"},
                new String[0],
                null
            );
        }
    }

    static class Model extends GeoModel<GepardEntity> {
        private final GepardRenderer.Build build;
        private final ResourceLocation animations;

        Model(GepardRenderer.Build build) {
            this.build = build;
            this.animations = IronDrone.id("animations/entity/" + build.model() + ".animation.json");
        }

        static String name(GepardRenderer.Build build, GepardEntity entity) {
            return entity.isWreck() ? build.model() + "_wreck" : build.model();
        }

        public ResourceLocation getModelResource(GepardEntity entity) {
            return IronDrone.id("geo/entity/" + name(this.build, entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(GepardEntity entity) {
            return IronDrone.id("textures/entity/" + name(this.build, entity) + ".png");
        }

        public ResourceLocation getAnimationResource(GepardEntity entity) {
            return this.animations;
        }

        public void setCustomAnimations(GepardEntity entity, long instanceId, AnimationState<GepardEntity> state) {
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
                    Mth.rotLerp(pt, entity.yRotO, entity.getYRot()) + Mth.rotLerp(pt, entity.turretO, entity.turret), Mth.lerp(pt, entity.gunsO, entity.guns)
                );
                this.getBone("turret").ifPresent(b -> b.setRotY(-laid[0] * (float) (Math.PI / 180.0)));

                for (String gun : this.build.guns()) {
                    float kick = gun.endsWith("_r")
                        ? entity.recoilRight
                        : (gun.endsWith("_l") ? entity.recoilLeft : Math.max(entity.recoilRight, entity.recoilLeft));
                    this.getBone(gun).ifPresent(b -> {
                        b.setRotX(laid[1] * (float) (Math.PI / 180.0));
                        b.setPosZ(kick * 0.6F);
                    });
                }

                for (String launcher : this.build.launchers()) {
                    this.getBone(launcher).ifPresent(b -> b.setRotX(laid[1] * (float) (Math.PI / 180.0)));
                }

                if (this.build.dish() != null) {
                    this.getBone(this.build.dish()).ifPresent(b -> b.setRotX(laid[1] * 0.5F * (float) (Math.PI / 180.0)));
                }

                if (entity instanceof TunguskaEntity tunguska) {
                    for (int k = 0; k < 8; k++) {
                        boolean gone = tunguska.fired(k);
                        this.getBone("cap_" + k).ifPresent(b -> b.setHidden(gone));
                    }
                }

                if (entity.radarTurnedByCode()) {
                    this.getBone(this.build.radarBone()).ifPresent(b -> b.setRotY(-Mth.lerp(pt, entity.radarO, entity.radar) * (float) (Math.PI / 180.0)));
                } else if (!entity.radarAnimated()) {
                    this.getBone(this.build.radarBone()).ifPresent(BoneRest::rest);
                }

                this.runningGear(entity, pt, "R", entity.trackPosRO, entity.trackPosR, entity.wheelRO, entity.wheelR);
                this.runningGear(entity, pt, "L", entity.trackPosLO, entity.trackPosL, entity.wheelLO, entity.wheelL);
            }
        }

        private void runningGear(GepardEntity e, float pt, String side, double runO, double run, float[] travelO, float[] travel) {
            double px = Mth.lerp(pt, runO, run) * 16.0;

            for (int i = 0; i < e.wheelZ().length; i++) {
                float t = Mth.lerp(pt, travelO[i], travel[i]);
                this.getBone("wheel_" + side + (i + 1)).ifPresent(b -> {
                    b.setRotX((float)(-px / this.build.wheelR()));
                    b.setPosY(t);
                });
            }

            for (int i = 1; i <= this.build.rollerZ().length; i++) {
                this.getBone("roller_" + side + i).ifPresent(b -> b.setRotX((float)(-px / this.build.rollerR())));
            }

            this.getBone("sprocket_" + side).ifPresent(b -> b.setRotX((float)(-px / this.build.sprocketR())));
            this.getBone("idler_" + side).ifPresent(b -> b.setRotX((float)(-px / this.build.idlerR())));
        }
    }
}
