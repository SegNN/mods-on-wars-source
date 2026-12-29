package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.JetWingEntity;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

public class JetWingRenderer extends GeoEntityRenderer<JetWingEntity> {
    public JetWingRenderer(Context context) {
        super(context, new JetWingRenderer.Model());
        this.shadowRadius = 1.5F;
        this.addRenderLayer(new MarkingLayer(this));

        for (final String name : Su24mRenderer.MESHED) {
            if (!name.endsWith("_wreck")) {
                this.addRenderLayer(
                    new MeshLayer<JetWingEntity>(this, name) {
                        public void renderForBone(
                            PoseStack poseStack,
                            JetWingEntity wing,
                            GeoBone bone,
                            RenderType renderType,
                            MultiBufferSource bufferSource,
                            VertexConsumer buffer,
                            float partialTick,
                            int packedLight,
                            int packedOverlay
                        ) {
                            if (name.equals(wing.jet()) && !WingCut.hungOrGear(bone) && WingCut.side(name, bone) == wing.side()) {
                                super.renderForBone(poseStack, wing, bone, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                            }
                        }
                    }
                );
            }
        }
    }

    protected void applyRotations(JetWingEntity wing, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.translate(0.0F, wing.getBbHeight() / 2.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, wing.yawO, wing.yaw)));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, wing.pitchO, wing.pitch)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, wing.bankO, wing.bank)));
        int side = wing.side();
        double sweep = wing.sweep();
        Vec3 mid = wing.mid();
        if (sweep != 0.0) {
            double a = -side * sweep;
            double px = side * Su24mEntity.WING_PIVOT.x;
            double pz = Su24mEntity.WING_PIVOT.z;
            double dx = mid.x - px;
            double dz = mid.z - pz;
            mid = new Vec3(px + dx * Math.cos(a) - dz * Math.sin(a), mid.y, pz + dx * Math.sin(a) + dz * Math.cos(a));
        }

        poseStack.translate(-mid.x, -mid.y, mid.z);
        if (sweep != 0.0) {
            float px = (float)(side * Su24mEntity.WING_PIVOT.x);
            float py = (float)Su24mEntity.WING_PIVOT.y;
            float pz = (float)(-Su24mEntity.WING_PIVOT.z);
            poseStack.translate(px, py, pz);
            poseStack.mulPose(Axis.YP.rotation((float)(-side * sweep)));
            poseStack.translate(-px, -py, -pz);
        }
    }

    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour) {
        JetWingEntity wing = (JetWingEntity)this.getAnimatable();
        if (wing != null && !bone.isHidden() && !WingCut.hungOrGear(bone)) {
            for (GeoCube cube : bone.getCubes()) {
                if (WingCut.side(wing.jet(), bone, cube) == wing.side()) {
                    poseStack.pushPose();
                    this.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, colour);
                    poseStack.popPose();
                }
            }
        }
    }

    static class Model extends GeoModel<JetWingEntity> {
        public ResourceLocation getModelResource(JetWingEntity wing) {
            return IronDrone.id("geo/entity/" + wing.jet() + ".geo.json");
        }

        public ResourceLocation getTextureResource(JetWingEntity wing) {
            return IronDrone.id("textures/entity/" + wing.jet() + ".png");
        }

        public ResourceLocation getAnimationResource(JetWingEntity wing) {
            return IronDrone.id("animations/entity/" + wing.jet() + ".animation.json");
        }

        public void setCustomAnimations(JetWingEntity wing, long instanceId, AnimationState<JetWingEntity> state) {
            super.setCustomAnimations(wing, instanceId, state);

            for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
                BoneRest.rest(bone);
            }
        }
    }
}
