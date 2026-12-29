package com.irondrone.client;

import com.irondrone.entity.M2GunnerEntity;
import com.irondrone.entity.TechnicalEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;

public class M2GunnerModel extends HumanoidModel<M2GunnerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("irondrone", "m2_gunner"), "main");
    private static final float ARM_FORWARD = -1.25F;
    private static final float ARM_INWARD = 0.18F;
    private static final float FOLLOW = 0.6F;
    private static final float PITCH_MOST = 0.7F;

    public M2GunnerModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition create() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 32);
    }

    public void setupAnim(M2GunnerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean atGun = entity.getVehicle() instanceof TechnicalEntity t && t.atGun(entity);
        if (atGun) {
            this.riding = false;
        }

        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (atGun) {
            float pitch = Math.max(-0.7F, Math.min(0.7F, this.head.xRot)) * 0.6F;
            this.rightArm.xRot = -1.25F + pitch;
            this.rightArm.yRot = -0.18F;
            this.rightArm.zRot = 0.0F;
            this.leftArm.xRot = -1.25F + pitch;
            this.leftArm.yRot = 0.18F;
            this.leftArm.zRot = 0.0F;
        }
    }
}
