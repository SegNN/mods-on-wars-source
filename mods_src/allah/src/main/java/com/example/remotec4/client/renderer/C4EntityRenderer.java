package com.example.remotec4.client.renderer;

import com.example.remotec4.api.collision.C4OBBAttachmentPose;
import com.example.remotec4.client.model.C4EntityModel;
import com.example.remotec4.entity.C4ChargeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class C4EntityRenderer extends GeoEntityRenderer<C4ChargeEntity> {
    private static final float MODEL_SCALE = 0.6666667F;

    public C4EntityRenderer(Context context) {
        super(context, new C4EntityModel());
    }

    protected int getBlockLightLevel(C4ChargeEntity entity, BlockPos pos) {
        int blockLight = super.getBlockLightLevel(entity, pos);
        return entity.isStuck() && entity.getStuckPitch() > 135.0F ? Math.max(blockLight, 8) : blockLight;
    }

    public Vec3 getRenderOffset(C4ChargeEntity entity, float partialTicks) {
        Vec3 offset = super.getRenderOffset(entity, partialTicks);
        if (entity.isVehicleAttached()) {
            C4OBBAttachmentPose pose = entity.getVehicleAttachmentPose(partialTicks);
            if (pose != null) {
                Vec3 interpolated = new Vec3(
                    Mth.lerp(partialTicks, entity.xOld, entity.getX()),
                    Mth.lerp(partialTicks, entity.yOld, entity.getY()),
                    Mth.lerp(partialTicks, entity.zOld, entity.getZ())
                );
                return offset.add(pose.position().subtract(interpolated));
            }
        }

        Vec3 entityAttachmentOffset = entity.getEntityAttachmentRenderOffset(partialTicks);
        return entityAttachmentOffset != null ? offset.add(entityAttachmentOffset) : offset;
    }

    protected void applyRotations(C4ChargeEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        poseStack.scale(0.6666667F, 0.6666667F, 0.6666667F);
        if (entity.isVehicleAttached()) {
            poseStack.mulPose(entity.getVehicleRotation(partialTicks));
        } else {
            super.applyRotations(entity, poseStack, ageInTicks, rotationYaw, partialTicks);
            if (entity.isStuck()) {
                poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getAttachedEntityYaw(partialTicks)));
            }

            float pitch = entity.isStuck() ? entity.getStuckPitch() : entity.getXRot();
            poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        }
    }
}
