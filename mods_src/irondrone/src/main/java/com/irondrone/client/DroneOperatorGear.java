package com.irondrone.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class DroneOperatorGear {
    static final int SHEET = 256;
    private static final float SCALE = 0.25F;

    private DroneOperatorGear() {
    }

    static void define(PartDefinition head, PartDefinition body) {
        PartDefinition goggles = head.addOrReplaceChild(
            "goggles",
            CubeListBuilder.create()
                .texOffs(0, 36)
                .addBox(-17.0F, -25.0F, -20.0F, 34.0F, 14.0F, 4.0F)
                .texOffs(76, 36)
                .addBox(-15.0F, -24.0F, -27.0F, 30.0F, 12.0F, 7.0F)
                .texOffs(150, 36)
                .addBox(-13.0F, -23.0F, -28.0F, 26.0F, 10.0F, 1.0F)
                .texOffs(204, 36)
                .addBox(-6.0F, -25.0F, -26.0F, 12.0F, 1.0F, 4.0F)
                .texOffs(236, 36)
                .addBox(-10.0F, -12.0F, -25.0F, 3.0F, 1.0F, 2.0F)
                .texOffs(246, 36)
                .addBox(7.0F, -12.0F, -25.0F, 3.0F, 1.0F, 2.0F)
                .texOffs(0, 55)
                .addBox(-18.0F, -22.0F, -16.0F, 2.0F, 6.0F, 32.0F)
                .texOffs(68, 55)
                .addBox(16.0F, -22.0F, -16.0F, 2.0F, 6.0F, 32.0F)
                .texOffs(136, 55)
                .addBox(-16.0F, -22.0F, 16.0F, 32.0F, 6.0F, 2.0F)
                .texOffs(204, 55)
                .addBox(-7.0F, -24.0F, 18.0F, 14.0F, 10.0F, 4.0F),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
        );
        goggles.addOrReplaceChild(
            "aerial_r",
            CubeListBuilder.create()
                .texOffs(240, 55)
                .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(0, 93)
                .addBox(-1.0F, -7.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(8, 93)
                .addBox(-2.0F, -15.0F, -2.0F, 4.0F, 8.0F, 4.0F),
            PartPose.offsetAndRotation(-12.0F, -24.0F, -24.0F, 0.0F, 0.0F, -0.3F)
        );
        goggles.addOrReplaceChild(
            "aerial_l",
            CubeListBuilder.create()
                .texOffs(24, 93)
                .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(40, 93)
                .addBox(-1.0F, -7.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(48, 93)
                .addBox(-2.0F, -15.0F, -2.0F, 4.0F, 8.0F, 4.0F),
            PartPose.offsetAndRotation(12.0F, -24.0F, -24.0F, 0.0F, 0.0F, 0.3F)
        );
        PartDefinition controller = body.addOrReplaceChild(
            "controller",
            CubeListBuilder.create()
                .texOffs(64, 93)
                .addBox(-12.0F, -3.0F, -9.0F, 24.0F, 6.0F, 18.0F)
                .texOffs(148, 93)
                .addBox(-10.0F, -4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(172, 93)
                .addBox(4.0F, -4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(196, 93)
                .addBox(-5.0F, -4.0F, 2.0F, 10.0F, 1.0F, 6.0F)
                .texOffs(228, 93)
                .addBox(-11.0F, -7.0F, -8.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(236, 93)
                .addBox(-7.0F, -7.0F, -8.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(244, 93)
                .addBox(5.0F, -7.0F, -8.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(0, 117)
                .addBox(9.0F, -7.0F, -8.0F, 2.0F, 4.0F, 2.0F),
            PartPose.offsetAndRotation(0.0F, 7.5F, -8.5F, -0.35F, 0.0F, 0.0F)
        );
        controller.addOrReplaceChild(
            "grip_r",
            CubeListBuilder.create().texOffs(8, 117).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 8.0F, 14.0F),
            PartPose.offsetAndRotation(-13.0F, 0.0F, 3.0F, -0.3F, 0.0F, 0.0F)
        );
        controller.addOrReplaceChild(
            "grip_l",
            CubeListBuilder.create().texOffs(52, 117).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 8.0F, 14.0F),
            PartPose.offsetAndRotation(13.0F, 0.0F, 3.0F, -0.3F, 0.0F, 0.0F)
        );
        controller.addOrReplaceChild(
            "stick_r",
            CubeListBuilder.create()
                .texOffs(96, 117)
                .addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(104, 117)
                .addBox(-2.0F, -7.0F, -2.0F, 4.0F, 2.0F, 4.0F),
            PartPose.offsetAndRotation(-7.0F, -4.0F, 0.0F, 0.22F, 0.0F, 0.0F)
        );
        controller.addOrReplaceChild(
            "stick_l",
            CubeListBuilder.create()
                .texOffs(120, 117)
                .addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(128, 117)
                .addBox(-2.0F, -7.0F, -2.0F, 4.0F, 2.0F, 4.0F),
            PartPose.offsetAndRotation(7.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.2F)
        );
        controller.addOrReplaceChild(
            "c_aerial",
            CubeListBuilder.create()
                .texOffs(144, 117)
                .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(160, 117)
                .addBox(-1.0F, -7.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(168, 117)
                .addBox(-1.0F, -12.0F, -1.0F, 2.0F, 5.0F, 2.0F),
            PartPose.offsetAndRotation(0.0F, -3.0F, -8.0F, 0.7F, 0.0F, 0.0F)
        );
    }

    static void scale(ModelPart head, ModelPart body) {
        for (ModelPart part : new ModelPart[]{head.getChild("goggles"), body.getChild("controller")}) {
            part.xScale = 0.25F;
            part.yScale = 0.25F;
            part.zScale = 0.25F;
        }
    }
}
