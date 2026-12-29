package dev.mcsrts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.mcsrts.Stances;
import net.minecraft.client.Minecraft;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class CarryDigLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final float DIG_CYCLE_TICKS = 14.0F;
    private static final ItemStack SHOVEL_STACK = new ItemStack(Items.IRON_SHOVEL);
    private final ModelPart armsRoot;

    CarryDigLayer(RenderLayerParent<T, M> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        addArmPart(mesh, "right", 40, 16, -3.0F, -5.0F, 0.0F);
        addArmPart(mesh, "right_over", 40, 32, -3.0F, -5.0F, 0.25F);
        addArmPart(mesh, "left", 32, 48, -1.0F, 5.0F, 0.0F);
        addArmPart(mesh, "left_over", 48, 48, -1.0F, 5.0F, 0.25F);
        this.armsRoot = LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    private static void addArmPart(
            MeshDefinition mesh, String name, int u, int v, float xOff, float pivotX, float infl) {
        mesh.getRoot().addOrReplaceChild(
                name,
                CubeListBuilder.create().texOffs(u, v).addBox(xOff, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(infl)),
                PartPose.offset(pivotX, 2.0F, 0.0F));
    }

    static float digProgress(LivingEntity entity, float partialTick) {
        float phase = ((entity.tickCount + partialTick + entity.getId() * 5) % DIG_CYCLE_TICKS) / DIG_CYCLE_TICKS;
        float norm = phase < 0.15F
                ? 0.0F
                : (phase < 0.7F ? (phase - 0.15F) / 0.55F : 1.0F - (phase - 0.7F) / 0.3F);
        return norm * norm * (3.0F - 2.0F * norm);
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
        Stances.Pose pose = StanceRender.activePose(entity);
        if (!StanceRender.isCarryOrDig(pose) || entity.isInvisible()) {
            return;
        }
        ModelPart right = this.armsRoot.getChild("right");
        ModelPart left = this.armsRoot.getChild("left");
        if (pose == Stances.Pose.DIG) {
            float prog = digProgress(entity, partialTick);
            setEuler(right, -35.0F - 50.0F * prog, -12.0F, 0.0F);
            setEuler(left, -58.0F - 40.0F * prog, 38.0F, 0.0F);
        } else {
            setEuler(right, -18.0F, 0.0F, 4.0F);
            setEuler(left, (float) Math.cos(limbSwing * 0.6662F) * 45.0F * limbSwingAmount, 0.0F, -4.0F);
        }

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(entity)));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
        boolean isPlayerModel = this.getParentModel() instanceof PlayerModel;

        for (String side : new String[]{"right", "left"}) {
            ModelPart arm = this.armsRoot.getChild(side);
            arm.render(poseStack, vc, packedLight, overlay);
            if (isPlayerModel) {
                ModelPart sleeve = this.armsRoot.getChild(side + "_over");
                sleeve.copyFrom(arm);
                sleeve.render(poseStack, vc, packedLight, overlay);
            }
        }

        poseStack.pushPose();
        right.translateAndRotate(poseStack);
        poseStack.translate(-0.0625F, 0.53125F, -0.0625F);
        poseStack.mulPose(Axis.XP.rotationDegrees(pose == Stances.Pose.DIG ? -20.0F : -55.0F));
        poseStack.translate(0.0F, 0.28F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
        Minecraft.getInstance().getItemRenderer().renderStatic(
                entity, SHOVEL_STACK, ItemDisplayContext.NONE, false, poseStack, bufferSource, entity.level(), packedLight, overlay, entity.getId());
        poseStack.popPose();
    }

    private static void setEuler(ModelPart part, float xDeg, float yDeg, float zDeg) {
        part.xRot = xDeg * ((float) Math.PI / 180.0F);
        part.yRot = yDeg * ((float) Math.PI / 180.0F);
        part.zRot = zDeg * ((float) Math.PI / 180.0F);
    }
}
