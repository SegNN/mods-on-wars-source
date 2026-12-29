package com.irondrone.client;

import com.irondrone.entity.YolkaOperatorEntity;
import com.irondrone.entity.YolkaOperatorPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class YolkaOperatorModel extends HumanoidModel<YolkaOperatorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("irondrone", "yolka_operator"), "main");
    private static final float KICK_PITCH = 0.3F;
    private static final float KICK_BACK = 1.2F;
    private final ModelPart launcher;

    public YolkaOperatorModel(ModelPart root) {
        super(root);
        YolkaOperatorGear.scale(this.body);
        this.launcher = this.body.getChild("launcher");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        YolkaOperatorGear.define(mesh.getRoot().getChild("body"));
        return LayerDefinition.create(mesh, 256, 256);
    }

    ModelPart launcher() {
        return this.launcher;
    }

    public void setupAnim(YolkaOperatorEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float pt = ageInTicks - entity.tickCount;
        hold(this.launcher, entity.raised(pt), entity.kick(pt));
        arms(this.rightArm, this.leftArm, entity.raised(pt), entity.kick(pt));
    }

    static void hold(ModelPart launcher, float up, float kick) {
        launcher.x = Mth.lerp(up, YolkaOperatorPose.LOW_AT[0], YolkaOperatorPose.UP_AT[0]);
        launcher.y = Mth.lerp(up, YolkaOperatorPose.LOW_AT[1], YolkaOperatorPose.UP_AT[1]);
        launcher.z = Mth.lerp(up, YolkaOperatorPose.LOW_AT[2], YolkaOperatorPose.UP_AT[2]) + kick * 1.2F;
        launcher.xRot = Mth.lerp(up, -0.2793F, -0.6632F) - kick * 0.3F;
        launcher.yRot = Mth.lerp(up, 0.0F, 0.0F);
        launcher.zRot = 0.0F;
    }

    static void arms(ModelPart rightArm, ModelPart leftArm, float up, float kick) {
        arm(rightArm, YolkaOperatorPose.LOW_RIGHT_ARM, YolkaOperatorPose.UP_RIGHT_ARM, up, kick);
        arm(leftArm, YolkaOperatorPose.LOW_LEFT_ARM, YolkaOperatorPose.UP_LEFT_ARM, up, kick);
    }

    private static void arm(ModelPart arm, float[] low, float[] up, float t, float kick) {
        arm.xRot = Mth.lerp(t, low[0], up[0]) - kick * 0.3F * 0.5F;
        arm.yRot = Mth.lerp(t, low[1], up[1]);
        arm.zRot = Mth.lerp(t, low[2], up[2]);
    }
}
