package dev.mcsrts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

final class KneelLegLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    static final float KNEEL_DROP = 0.45F;
    static final float DUCK_DROP = 0.21F;
    private static final float KNEEL_R_THIGH = -67.0F;
    private static final float KNEEL_R_SHIN = 90.0F;
    private static final float KNEEL_L_THIGH = -105.0F;
    private static final float KNEEL_L_SHIN = 0.0F;
    private final ModelPart legsRoot;

    KneelLegLayer(RenderLayerParent<T, M> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        addSegment(mesh, "right_thigh", 0, 16, 0.0F);
        addSegment(mesh, "right_shin", 0, 22, 0.0F);
        addSegment(mesh, "left_thigh", 16, 48, 0.0F);
        addSegment(mesh, "left_shin", 16, 54, 0.0F);
        addSegment(mesh, "right_thigh_over", 0, 32, 0.25F);
        addSegment(mesh, "right_shin_over", 0, 38, 0.25F);
        addSegment(mesh, "left_thigh_over", 0, 48, 0.25F);
        addSegment(mesh, "left_shin_over", 0, 54, 0.25F);
        this.legsRoot = LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    private static void addSegment(MeshDefinition mesh, String name, int u, int v, float infl) {
        mesh.getRoot().addOrReplaceChild(
                name,
                CubeListBuilder.create().texOffs(u, v).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(infl)),
                PartPose.ZERO);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch) {
        float kneel = StanceRender.kneelBlend(entity, partialTick);
        float duck = kneel > 0.0F ? 0.0F : StanceRender.duckBlend(entity, partialTick);
        if ((kneel <= 0.0F && duck <= 0.0F) || entity.isInvisible()) {
            return;
        }
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(entity)));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        M model = this.getParentModel();
        boolean isPlayerModel = model instanceof PlayerModel;

        if (kneel > 0.0F) {
            this.renderBentLeg(poseStack, vc, packedLight, overlay, "right", model.rightLeg, kneel * KNEEL_R_THIGH, kneel * KNEEL_R_SHIN, isPlayerModel);
            this.renderBentLeg(poseStack, vc, packedLight, overlay, "left", model.leftLeg, kneel * KNEEL_L_THIGH, kneel * KNEEL_L_SHIN, isPlayerModel);
        } else {
            this.renderBentLeg(poseStack, vc, packedLight, overlay, "right", model.rightLeg, duck * -35.0F, duck * 55.0F, isPlayerModel);
            this.renderBentLeg(poseStack, vc, packedLight, overlay, "left", model.leftLeg, duck * -55.0F, duck * 35.0F, isPlayerModel);
        }
    }

    private void renderBentLeg(
            PoseStack poseStack,
            VertexConsumer vc,
            int packedLight,
            int overlay,
            String side,
            ModelPart origLeg,
            float thighDeg,
            float shinDeg,
            boolean withOverlay) {
        poseStack.pushPose();
        poseStack.translate(origLeg.x / 16.0F, 0.75F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(thighDeg));
        this.drawSegment(poseStack, vc, packedLight, overlay, side + "_thigh", withOverlay);
        poseStack.translate(0.0F, 0.375F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(shinDeg - thighDeg));
        this.drawSegment(poseStack, vc, packedLight, overlay, side + "_shin", withOverlay);
        poseStack.popPose();
    }

    private void drawSegment(
            PoseStack poseStack,
            VertexConsumer vc,
            int packedLight,
            int overlay,
            String partName,
            boolean withOverlay) {
        this.legsRoot.getChild(partName).render(poseStack, vc, packedLight, overlay);
        if (withOverlay) {
            this.legsRoot.getChild(partName + "_over").render(poseStack, vc, packedLight, overlay);
        }
    }
}
