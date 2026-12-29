package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HimarsRocketEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

class HimarsModel extends WheeledRenderer.Model<HimarsEntity> {
    HimarsModel(String name, int axles) {
        super(e -> name, name, WheeledRenderer.Rig.numbered(axles));
    }

    static WheeledRenderer<HimarsEntity> withMissiles(Context context, String name, int axles) {
        return new WheeledRenderer<>(context, new HimarsModel(name, axles));
    }

    public void setCustomAnimations(HimarsEntity entity, long instanceId, AnimationState<HimarsEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        if (!entity.isWreck()) {
            boolean atacms = entity.atacms();

            for (int tube = 0; tube < entity.tubes(); tube++) {
                boolean full = !atacms && (entity.loaded(tube) || entity.awaitingRocket(tube));
                boolean capped = full || !atacms && entity.leavingTube(tube);
                this.getBone("rocket_" + tube).ifPresent(b -> b.setHidden(!full));
                this.getBone("cap_" + tube).ifPresent(b -> b.setHidden(!capped));
                this.getBone("cap_back_" + tube).ifPresent(b -> b.setHidden(!capped));
            }

            boolean lidded = atacms && entity.loaded(0);
            this.getBone("atacms_end").ifPresent(b -> b.setHidden(!atacms));
            this.getBone("atacms_lid").ifPresent(b -> b.setHidden(!lidded));
            this.getBone("atacms_lid_back").ifPresent(b -> b.setHidden(!lidded));
            float yaw = Mth.rotLerp(state.getPartialTick(), entity.launcherO, entity.launcher) * (float) (Math.PI / 180.0);
            this.getBone("launcher").ifPresent(b -> b.setRotY(b.getInitialSnapshot().getRotY() - yaw));
        }
    }

    static class Rocket extends GeoEntityRenderer<HimarsRocketEntity> {
        private static final double GROWS_FROM = 40.0;
        private static final double THIN_FROM = 320.0;
        private static final double THIN_OVER = 1500.0;

        Rocket(Context context, String model) {
            super(context, new DefaultedEntityGeoModel(IronDrone.id(model)));
            this.shadowRadius = 0.0F;
            this.addRenderLayer(new MeshLayer(this, model));
        }

        public void render(HimarsRocketEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            if (!entity.opened()) {
                super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
                if (entity.burning()) {
                    this.glow(entity, partialTick, poseStack, buffer);
                }
            }
        }

        private static float waver(float t) {
            return 0.95F + 0.03F * Mth.sin(t * 0.9F) + 0.02F * Mth.sin(t * 2.3F);
        }

        private void glow(HimarsRocketEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vec3 left = new Vec3(camera.getLeftVector());
            Vec3 up = new Vec3(camera.getUpVector());
            Vec3 back = Vec3.directionFromRotation(
                    Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())
                )
                .scale(-entity.nozzle());
            Vec3 at = back.add(0.0, 0.2, 0.0);
            double d = entity.getPosition(partialTick).add(at).distanceTo(camera.getPosition());
            float grow = (float)Math.max(1.0, Math.pow(d / 40.0, 0.75));
            float thrust = entity.thrust(partialTick);
            if (!(thrust <= 0.01F) && Glows.ready()) {
                float night = SkyGlow.night(partialTick);
                float flicker = waver(entity.tickCount + partialTick + entity.getId() * 3.7F);
                VertexConsumer vc = AfterShaders.buffer(buffer, Glows.SOFT);
                Matrix4f m = poseStack.last().pose();
                if (entity.ballistic()) {
                    Vec3 eye = camera.getPosition().subtract(entity.getPosition(partialTick).add(at));
                    ballisticGlow(
                        vc, m, at, back.normalize(), eye, left, up, grow * entity.glowScale(), thrust, night, flicker, entity.getPosition(partialTick).y
                    );
                } else {
                    float halo = (0.35F + 0.65F * night) * flicker * thrust * thrust;
                    float size = grow * (0.45F + 0.55F * thrust) * entity.glowScale();
                    Glows.oval(vc, m, at, left.scale(9.0F * size), up.scale(9.0F * size), 255, 120, 40, 0.1F * halo);
                    Glows.oval(vc, m, at, left.scale(3.6 * size), up.scale(3.6 * size), 255, 168, 72, 0.28F * halo);
                }
            }
        }

        private static void ballisticGlow(
            VertexConsumer vc, Matrix4f m, Vec3 at, Vec3 aft, Vec3 eye, Vec3 left, Vec3 up, float grow, float heat, float night, float flicker, double y
        ) {
            float thin = (float)Mth.clamp((y - 320.0) / 1500.0, 0.0, 1.0);
            float lit = 0.5F + 0.5F * night;
            float cool = 1.0F - heat;
            float size = grow * (0.6F + 0.4F * heat);
            double r = 5.5 * size * (1.0 + 0.6 * thin);
            Glows.oval(
                vc,
                m,
                at.add(aft.scale(r * 0.35)),
                left.scale(r),
                up.scale(r),
                255,
                mix(160, 90, cool),
                mix(70, 44, cool),
                0.3F * lit * heat * (float)Math.sqrt(heat) * flicker
            );
        }

        private static int mix(int hot, int cold, float cool) {
            return Math.round(hot + (cold - hot) * Mth.clamp(cool, 0.0F, 1.0F));
        }

        protected void applyRotations(HimarsRocketEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
            float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
            float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            poseStack.translate(0.0, 0.2, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
            poseStack.mulPose(Axis.ZP.rotationDegrees(entity.roll(partialTick)));
        }
    }
}
