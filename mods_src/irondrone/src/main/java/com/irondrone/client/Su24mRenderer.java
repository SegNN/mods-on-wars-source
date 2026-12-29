package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import com.irondrone.entity.Tu95msEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

public class Su24mRenderer extends GeoEntityRenderer<Su24mEntity> {
    static final String[] MESHED = new String[]{"su24m", "su25", "f16", "mig29", "tu95ms", "su24m_wreck", "su25_wreck", "f16_wreck", "mig29_wreck"};
    private static final float U = 0.54589844F;
    private static final float V = 0.0029296875F;

    public Su24mRenderer(Context context) {
        super(context, new Su24mRenderer.Model());
        this.shadowRadius = 3.0F;
        this.addRenderLayer(new MarkingLayer(this));
        this.addRenderLayer(new AircraftGlassLayer(this));
        this.addRenderLayer(new AircraftDashLayer(this));

        for (final String name : MESHED) {
            this.addRenderLayer(
                new MeshLayer<Su24mEntity>(this, name) {
                    public void renderForBone(
                        PoseStack poseStack,
                        Su24mEntity animatable,
                        GeoBone bone,
                        RenderType renderType,
                        MultiBufferSource bufferSource,
                        VertexConsumer buffer,
                        float partialTick,
                        int packedLight,
                        int packedOverlay
                    ) {
                        if (name.equals(Su24mRenderer.Model.name(animatable))
                            && (animatable.lostWing() == 0 || !WingCut.cut(animatable, WingCut.side(name, bone)))) {
                            super.renderForBone(poseStack, animatable, bone, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                        }
                    }
                }
            );
        }

        this.addRenderLayer(
            new AutoGlowingGeoLayer<Su24mEntity>(this) {
                public void render(
                    PoseStack poseStack,
                    Su24mEntity animatable,
                    BakedGeoModel bakedModel,
                    RenderType renderType,
                    MultiBufferSource bufferSource,
                    VertexConsumer buffer,
                    float partialTick,
                    int packedLight,
                    int packedOverlay
                ) {
                    if (animatable.isWreck() && GlowMasks.lit(this.getTextureResource(animatable))) {
                        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                    }
                }
            }
        );
    }

    public boolean shouldRender(Su24mEntity jet, Frustum frustum, double x, double y, double z) {
        return !FarDrones.drawnFar(jet, x, y, z) && super.shouldRender(jet, frustum, x, y, z);
    }

    static boolean hot(Su24mEntity entity) {
        return ThermalSight.on() && !entity.isWreck() && (entity.flying() || entity.getPassengers().stream().anyMatch(p -> p instanceof Player));
    }

    static int thermalColor(Su24mEntity entity) {
        return ThermalSight.marker(entity.flying() ? 0.8F : 0.35F);
    }

    public ResourceLocation getTextureLocation(Su24mEntity entity) {
        return hot(entity) ? ThermalSight.BLANK : super.getTextureLocation(entity);
    }

    public Color getRenderColor(Su24mEntity entity, float partialTick, int packedLight) {
        return hot(entity) ? new Color(thermalColor(entity)) : super.getRenderColor(entity, partialTick, packedLight);
    }

    public void render(Su24mEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        packedLight = hot(entity) ? 15728880 : packedLight;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        int hung = entity.missiles();
        if (!entity.isWreck() && hung > 0 && entity.airframe().drawnPylons()) {
            this.pylons(
                entity, hung, partialTick, poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(entity))), packedLight
            );
        }
    }

    private void pylons(Su24mEntity entity, int hung, float partialTick, PoseStack poseStack, VertexConsumer vc, int light) {
        poseStack.pushPose();
        this.applyRotations(entity, poseStack, 0.0F, 0.0F, partialTick, 1.0F);
        poseStack.scale(0.0625F, 0.0625F, 0.0625F);
        Pose pose = poseStack.last();
        float top = 42.7F;
        float rackTop = 38.0F;
        float back = rackTop - 1.6F;

        for (int i = 0; i < Math.min(hung, Su24mEntity.PYLONS.length); i++) {
            Vec3 at = Su24mEntity.PYLONS[i];
            float x = (float)at.x * 16.0F;
            float c = (float)(-at.z) * 16.0F;
            float t = 1.0F;
            float[] mid = new float[]{x, (top + rackTop) / 2.0F, c};

            for (float sx : new float[]{-t, t}) {
                poly(
                    pose,
                    vc,
                    light,
                    1.0F,
                    mid,
                    new float[]{x + sx, top, c - 24.0F},
                    new float[]{x + sx, top, c + 19.0F},
                    new float[]{x + sx, rackTop, c + 11.0F},
                    new float[]{x + sx, rackTop, c - 16.0F}
                );
            }

            float[][] front = new float[][]{{x, top, c - 25.4F}, {x, rackTop, c - 17.4F}};
            float[][] rear = new float[][]{{x, top, c + 20.6F}, {x, rackTop, c + 12.6F}};

            for (float sx : new float[]{-t, t}) {
                poly(pose, vc, light, 0.92F, mid, new float[]{x + sx, top, c - 24.0F}, front[0], front[1], new float[]{x + sx, rackTop, c - 16.0F});
                poly(pose, vc, light, 0.8F, mid, new float[]{x + sx, top, c + 19.0F}, rear[0], rear[1], new float[]{x + sx, rackTop, c + 11.0F});
            }

            box(pose, vc, light, 0.82F, x - 1.4F, top - 0.7F, c - 23.0F, x + 1.4F, top, c + 18.0F);

            for (float bz : new float[]{c - 14.0F, c - 2.0F, c + 10.0F}) {
                box(pose, vc, light, 0.38F, x - t - 0.12F, top - 2.0F, bz - 0.35F, x + t + 0.12F, top - 1.3F, bz + 0.35F);
            }

            box(pose, vc, light, 0.56F, x - 1.7F, back, c - 12.0F, x + 1.7F, rackTop, c + 11.0F);
            box(pose, vc, light, 0.5F, x - 1.2F, back + 0.2F, c - 13.2F, x + 1.2F, rackTop - 0.2F, c - 12.0F);
            box(pose, vc, light, 0.5F, x - 1.2F, back + 0.2F, c + 11.0F, x + 1.2F, rackTop - 0.2F, c + 12.2F);

            for (float bz : new float[]{c - 9.0F, c + 8.0F}) {
                for (float sx : new float[]{-1.0F, 1.0F}) {
                    float[] a0 = new float[]{x + sx * 1.7F, rackTop - 0.3F, bz - 0.45F};
                    float[] a1 = new float[]{x + sx * 1.7F, rackTop - 0.3F, bz + 0.45F};
                    float[] b0 = new float[]{x + sx * 3.4F, back - 1.0F, bz - 0.45F};
                    float[] b1 = new float[]{x + sx * 3.4F, back - 1.0F, bz + 0.45F};
                    float[] a2 = new float[]{x + sx * 1.7F, rackTop - 1.1F, bz - 0.45F};
                    float[] a3 = new float[]{x + sx * 1.7F, rackTop - 1.1F, bz + 0.45F};
                    float[] b2 = new float[]{x + sx * 3.4F, back - 1.8F, bz - 0.45F};
                    float[] b3 = new float[]{x + sx * 3.4F, back - 1.8F, bz + 0.45F};
                    float[] m = new float[]{x, back - 1.4F, bz};
                    poly(pose, vc, light, 0.46F, m, a0, b0, b1, a1);
                    poly(pose, vc, light, 0.4F, m, a2, b2, b3, a3);
                    poly(pose, vc, light, 0.42F, m, a0, a2, b2, b0);
                    poly(pose, vc, light, 0.42F, m, a1, a3, b3, b1);
                    float px = x + sx * 3.4F;
                    box(pose, vc, light, 0.34F, px - 0.7F, back - 2.2F, bz - 0.8F, px + 0.7F, back - 1.6F, bz + 0.8F);
                }
            }
        }

        poseStack.popPose();
    }

    private static void box(Pose pose, VertexConsumer vc, int light, float shade, float x0, float y0, float z0, float x1, float y1, float z1) {
        float[] mid = new float[]{(x0 + x1) / 2.0F, (y0 + y1) / 2.0F, (z0 + z1) / 2.0F};
        poly(pose, vc, light, shade, mid, new float[]{x0, y1, z0}, new float[]{x0, y1, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0});
        poly(pose, vc, light, shade * 0.62F, mid, new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x0, y0, z1});
        poly(pose, vc, light, shade * 0.86F, mid, new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, new float[]{x1, y0, z0});
        poly(pose, vc, light, shade * 0.86F, mid, new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1});
        poly(pose, vc, light, shade * 0.76F, mid, new float[]{x0, y0, z0}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x0, y1, z0});
        poly(pose, vc, light, shade * 0.76F, mid, new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, new float[]{x1, y0, z1});
    }

    private static void poly(Pose pose, VertexConsumer vc, int light, float shade, float[] mid, float[]... pts) {
        float ux = pts[1][0] - pts[0][0];
        float uy = pts[1][1] - pts[0][1];
        float uz = pts[1][2] - pts[0][2];
        float vx = pts[3][0] - pts[0][0];
        float vy = pts[3][1] - pts[0][1];
        float vz = pts[3][2] - pts[0][2];
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (!(len < 1.0E-6F)) {
            nx /= len;
            ny /= len;
            nz /= len;
            float cx = 0.0F;
            float cy = 0.0F;
            float cz = 0.0F;

            for (float[] p : pts) {
                cx += p[0] / 4.0F;
                cy += p[1] / 4.0F;
                cz += p[2] / 4.0F;
            }

            if (nx * (cx - mid[0]) + ny * (cy - mid[1]) + nz * (cz - mid[2]) < 0.0F) {
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }

            Matrix4f m = pose.pose();

            for (float[] p : pts) {
                vc.addVertex(m, p[0], p[1], p[2])
                    .setColor(shade, shade, shade, 1.0F)
                    .setUv(0.54589844F, 0.0029296875F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, nx, ny, nz);
            }
        }
    }

    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        Su24mEntity jet = (Su24mEntity)this.getAnimatable();
        if (jet != null && !jet.isWreck() && jet.lostWing() != 0 && !bone.isHidden()) {
            String id = jet.airframe().id();

            for (GeoCube cube : bone.getCubes()) {
                int side = WingCut.side(id, bone, cube);
                if (side == 0 || !jet.wingLost(side)) {
                    poseStack.pushPose();
                    this.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, colour);
                    poseStack.popPose();
                }
            }
        } else {
            super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, colour);
        }
    }

    protected void applyRotations(Su24mEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        if (entity.isWreck()) {
            if (entity.wreckMirrored()) {
                poseStack.last().pose().scale(-1.0F, 1.0F, 1.0F);
                poseStack.last().normal().scale(-1.0F, 1.0F, 1.0F);
            }
        } else {
            float axis = (float)entity.airframe().centerY();
            poseStack.translate(0.0F, axis, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, entity.rollShownO, entity.rollShown)));
            poseStack.translate(0.0F, -axis, 0.0F);
        }
    }

    static class Model extends GeoModel<Su24mEntity> {
        static String name(Su24mEntity entity) {
            return entity.isWreck() ? entity.airframe().id() + "_wreck" : entity.airframe().id();
        }

        public ResourceLocation getModelResource(Su24mEntity entity) {
            return IronDrone.id("geo/entity/" + name(entity) + ".geo.json");
        }

        public ResourceLocation getTextureResource(Su24mEntity entity) {
            return IronDrone.id("textures/entity/" + name(entity) + ".png");
        }

        public ResourceLocation getAnimationResource(Su24mEntity entity) {
            return IronDrone.id("animations/entity/" + entity.airframe().id() + ".animation.json");
        }

        public void setCustomAnimations(Su24mEntity entity, long instanceId, AnimationState<Su24mEntity> state) {
            super.setCustomAnimations(entity, instanceId, state);
            if (entity instanceof Tu95msEntity bear && !entity.isWreck()) {
                float turn = Mth.lerp(state.getPartialTick(), bear.propO, bear.prop) * (float) (Math.PI / 180.0);

                for (int n = 1; n <= 4; n++) {
                    this.getBone("prop_" + n + "f").ifPresent(b -> b.setRotZ(turn));
                    this.getBone("prop_" + n + "r").ifPresent(b -> b.setRotZ(-turn));
                }
            }

            if (entity instanceof Su25Entity armed && !entity.isWreck()) {
                for (int i = 0; i < 8; i++) {
                    Su25Entity.Store hung = armed.shown(i);
                    String pylon = "store_" + (i % 2 == 0 ? "r" : "l") + (i / 2 + 1) + "_";
                    float[] hoist = armed.hoistPose(i, state.getPartialTick());

                    for (Su25Entity.Store s : Su25Entity.Store.ALL) {
                        if (s != Su25Entity.Store.NONE) {
                            this.getBone(pylon + s.bone).ifPresent(b -> {
                                b.setHidden(s != hung);
                                b.setPosY(-hoist[0]);
                                b.setRotZ(hoist[1] * (float) (Math.PI / 180.0));
                            });
                        }
                    }
                }
            }

            if (entity.isWreck()) {
                for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
                    if (bone.getName().startsWith("fx_")) {
                        bone.setTrackingMatrices(true);
                    }
                }
            } else {
                float pt = state.getPartialTick();
                CockpitState.pose(this, entity, pt);
                float pitchAngle = -Mth.lerp(pt, entity.stabPullO, entity.stabPull) * (float) (Math.PI / 180.0);
                float rollAngle = Mth.lerp(pt, entity.stabRollO, entity.stabRoll) * (float) (Math.PI / 180.0);
                float rudder = Mth.lerp(pt, entity.rudderO, entity.rudder);
                String[] pitch = entity.airframe().pitchBones();
                boolean ailerons = entity.airframe().ailerons();
                float split = ailerons ? 0.0F : rollAngle;
                this.getBone(pitch[0]).ifPresent(b -> b.setRotX(pitchAngle + split));
                this.getBone(pitch[1]).ifPresent(b -> b.setRotX(pitchAngle - split));
                if (ailerons) {
                    this.getBone("aileron_l").ifPresent(b -> b.setRotX(rollAngle * 1.3F));
                    this.getBone("aileron_r").ifPresent(b -> b.setRotX(-rollAngle * 1.3F));
                }

                this.getBone("rudder").ifPresent(b -> b.setRotY(rudder * (float) (Math.PI / 180.0)));
                this.getBone("rudder_top").ifPresent(b -> b.setRotY(rudder * (float) (Math.PI / 180.0)));
                this.getBone("rudder_l").ifPresent(b -> b.setRotY(rudder * (float) (Math.PI / 180.0)));
                this.getBone("rudder_r").ifPresent(b -> b.setRotY(rudder * (float) (Math.PI / 180.0)));
            }
        }
    }
}
