package com.irondrone.client;

import com.irondrone.entity.DroneOperatorEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class DroneOperatorModel extends HumanoidModel<DroneOperatorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("irondrone", "drone_operator"), "main");
    private static final float ARM_FORWARD = -0.95F;
    private static final float ARM_INWARD = 0.2F;
    private static final float STICK_THROW = 0.42F;
    private static final float STICK_BEAT = 3.5F;
    private static final float HAND_GIVE = 0.035F;
    private final ModelPart stickRight;
    private final ModelPart stickLeft;

    public DroneOperatorModel(ModelPart root) {
        super(root);
        DroneOperatorGear.scale(this.head, this.body);
        ModelPart controller = this.body.getChild("controller");
        this.stickRight = controller.getChild("stick_r");
        this.stickLeft = controller.getChild("stick_l");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        DroneOperatorGear.define(root.getChild("head"), root.getChild("body"));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public void setupAnim(DroneOperatorEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        this.rightArm.xRot = -0.95F;
        this.rightArm.yRot = -0.2F;
        this.rightArm.zRot = 0.0F;
        this.leftArm.xRot = -0.95F;
        this.leftArm.yRot = 0.2F;
        this.leftArm.zRot = 0.0F;
        if (!entity.flying()) {
            this.stickRight.xRot = this.stickRight.zRot = this.stickLeft.xRot = this.stickLeft.zRot = 0.0F;
        } else {
            int who = entity.getId() * 7;
            this.stickRight.xRot = 0.42F * jerk(ageInTicks, who);
            this.stickRight.zRot = 0.42F * jerk(ageInTicks, who + 1);
            this.stickLeft.xRot = 0.42F * jerk(ageInTicks, who + 2);
            this.stickLeft.zRot = 0.42F * jerk(ageInTicks, who + 3);
            this.rightArm.yRot = this.rightArm.yRot + 0.035F * jerk(ageInTicks, who + 1);
            this.leftArm.yRot = this.leftArm.yRot + 0.035F * jerk(ageInTicks, who + 3);
        }
    }

    private static float jerk(float age, int seed) {
        float t = age / 3.5F + seed * 0.37F;
        int beat = Mth.floor(t);
        float f = Mth.clamp((t - beat) * 3.0F, 0.0F, 1.0F);
        return Mth.lerp(f * f * (3.0F - 2.0F * f), place(beat - 1, seed), place(beat, seed));
    }

    private static float place(int beat, int seed) {
        float n = Mth.sin(beat * 12.9898F + seed * 78.233F) * 43758.547F;
        return (n - Mth.floor(n)) * 2.0F - 1.0F;
    }
}
