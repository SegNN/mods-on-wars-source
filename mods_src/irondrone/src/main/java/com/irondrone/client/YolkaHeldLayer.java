package com.irondrone.client;

import com.irondrone.entity.YolkaOperatorEntity;
import com.irondrone.entity.YolkaOperatorPose;
import com.irondrone.item.ManpadsItem;
import com.irondrone.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.joml.Quaternionf;

public class YolkaHeldLayer extends RenderLayer<YolkaOperatorEntity, YolkaOperatorModel> {
    private ItemStack stack;

    public YolkaHeldLayer(RenderLayerParent<YolkaOperatorEntity, YolkaOperatorModel> parent) {
        super(parent);
    }

    public void render(
        PoseStack pose,
        MultiBufferSource buffers,
        int light,
        YolkaOperatorEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        if (entity.hold() != 2) {
            if (this.stack == null) {
                this.stack = new ItemStack((ItemLike)ModItems.YOLKA.get());
            }

            drone(pose, buffers, light, ((YolkaOperatorModel)this.getParentModel()).body, ((YolkaOperatorModel)this.getParentModel()).launcher(), this.stack);
        }
    }

    static void drone(PoseStack pose, MultiBufferSource buffers, int light, ModelPart body, ModelPart launcher, ItemStack stack) {
        float s = 1.0F;
        float[] mount = YolkaOperatorPose.MOUNT;
        pose.pushPose();
        body.translateAndRotate(pose);
        pose.translate(launcher.x / 16.0F, launcher.y / 16.0F, launcher.z / 16.0F);
        pose.mulPose(new Quaternionf().rotationZYX(launcher.zRot, launcher.yRot, launcher.xRot));
        pose.mulPose(Axis.ZP.rotation((float) Math.PI));
        pose.scale(s, s, s);
        pose.translate(-mount[0] / 16.0F, -mount[1] / 16.0F, -mount[2] / 16.0F);
        pose.translate(-0.5, -0.51, -0.5);
        ManpadsClient.renderer(ManpadsItem.Kind.YOLKA).renderByItem(stack, ItemDisplayContext.NONE, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
