package com.irondrone.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class YolkaOperatorGear {
    static final int SHEET = 256;
    private static final float SCALE = 0.25F;

    private YolkaOperatorGear() {
    }

    static void define(PartDefinition body) {
        PartDefinition launcher = body.addOrReplaceChild(
            "launcher",
            CubeListBuilder.create()
                .texOffs(0, 36)
                .addBox(-1.0F, 0.0F, -22.0F, 2.0F, 1.0F, 26.0F)
                .texOffs(56, 36)
                .addBox(-3.0F, 1.0F, -24.0F, 6.0F, 14.0F, 40.0F)
                .texOffs(148, 36)
                .addBox(-3.0F, -3.0F, 4.0F, 6.0F, 4.0F, 12.0F)
                .texOffs(184, 36)
                .addBox(-2.0F, 15.0F, -9.0F, 4.0F, 10.0F, 5.0F)
                .texOffs(202, 36)
                .addBox(-3.0F, 25.0F, -10.0F, 6.0F, 1.0F, 7.0F)
                .texOffs(228, 36)
                .addBox(-1.0F, 15.0F, 4.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(234, 36)
                .addBox(-1.0F, 15.0F, 1.0F, 2.0F, 5.0F, 1.0F)
                .texOffs(240, 36)
                .addBox(-1.0F, 19.0F, 2.0F, 2.0F, 1.0F, 5.0F),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
        );
        launcher.addOrReplaceChild(
            "grip",
            CubeListBuilder.create().texOffs(0, 90).addBox(-2.0F, 0.0F, -3.0F, 4.0F, 15.0F, 6.0F).texOffs(20, 90).addBox(-3.0F, 15.0F, -4.0F, 6.0F, 1.0F, 8.0F),
            PartPose.offsetAndRotation(0.0F, 15.0F, 10.0F, 0.3F, 0.0F, 0.0F)
        );
    }

    static void scale(ModelPart body) {
        ModelPart launcher = body.getChild("launcher");
        launcher.xScale = 0.25F;
        launcher.yScale = 0.25F;
        launcher.zScale = 0.25F;
    }
}
