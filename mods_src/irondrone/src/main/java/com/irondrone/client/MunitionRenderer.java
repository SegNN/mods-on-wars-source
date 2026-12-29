package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.Fp2Entity;
import com.irondrone.entity.GuidedMunition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

public class MunitionRenderer<T extends GuidedMunition> extends GeoEntityRenderer<T> {
    private final String name;

    public MunitionRenderer(Context context, String name, boolean animatedDamage) {
        super(context, new MunitionRenderer.MunitionModel(name, animatedDamage));
        this.name = name;
        this.shadowRadius = 0.4F;
        this.addRenderLayer(new MeshLayer(this, name));
    }

    public String model() {
        return this.name;
    }

    public boolean shouldRender(T entity, Frustum frustum, double camX, double camY, double camZ) {
        if (entity.getState() == GuidedMunition.State.DETONATED || DroneWrecks.broken(entity) || entity.orphaned()) {
            return false;
        } else {
            return FarDrones.drawnFar(entity, camX, camY, camZ) ? false : super.shouldRender(entity, frustum, camX, camY, camZ);
        }
    }

    public ResourceLocation getTextureLocation(T entity) {
        return ThermalSight.signature(entity) ? ThermalSight.BLANK : super.getTextureLocation(entity);
    }

    public Color getRenderColor(T entity, float partialTick, int packedLight) {
        return ThermalSight.signature(entity) ? new Color(-65281) : super.getRenderColor(entity, partialTick, packedLight);
    }

    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        Vec3 off = entity.drawnOffset(partialTick);
        poseStack.pushPose();
        poseStack.translate(off.x, off.y, off.z);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, ThermalSight.signature(entity) ? 15728880 : packedLight);
        poseStack.popPose();
    }

    protected void applyRotations(T entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = entity.drawnPitch(partialTick);
        float cy = (float)entity.spec().centerY();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.translate(0.0F, cy, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-entity.getRoll(partialTick)));
        Quaternionf tumble = DroneWrecks.tumble(entity, partialTick);
        if (tumble != null) {
            poseStack.mulPose(tumble);
        }

        poseStack.translate(0.0F, -cy, 0.0F);
    }

    static class MunitionModel<T extends GuidedMunition> extends DefaultedEntityGeoModel<T> {
        MunitionModel(String name, boolean animatedDamage) {
            super(IronDrone.id(name));
        }

        public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
            super.setCustomAnimations(entity, instanceId, state);
            if (entity instanceof Fp2Entity fp2) {
                this.getBone("booster").ifPresent(b -> b.setHidden(!fp2.boosterShown()));
            }

            this.getBone("wing_right").ifPresent(b -> b.setHidden(DroneWrecks.wingGone(entity, GuidedMunition.PartKind.WING_RIGHT)));
            this.getBone("wing_left").ifPresent(b -> b.setHidden(DroneWrecks.wingGone(entity, GuidedMunition.PartKind.WING_LEFT)));
        }
    }
}
