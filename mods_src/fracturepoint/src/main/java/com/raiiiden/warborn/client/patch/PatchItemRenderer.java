package com.raiiiden.warborn.client.patch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.raiiiden.warborn.common.patch.PatchItemHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public class PatchItemRenderer extends BlockEntityWithoutLevelRenderer {
   public PatchItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
      super(dispatcher, modelSet);
   }

   public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
      String patchId = PatchItemHelper.getPatchId(stack);
      if (patchId != null) {
         PatchClientData.requestTexture(patchId);
      }

      ResourceLocation tex = patchId != null ? PatchClientData.getTexture(patchId) : null;
      pose.pushPose();
      boolean gui = ctx == ItemDisplayContext.GUI || ctx == ItemDisplayContext.GROUND || ctx == ItemDisplayContext.FIXED;
      if (gui) {
         pose.translate(0.5F, 0.5F, 0.08F);
         pose.scale(0.92F, 0.92F, 0.92F);
      } else {
         pose.translate(0.5F, 0.5F, 0.5F);
         pose.scale(0.5F, 0.5F, 0.5F);
      }

      if (tex != null) {
         RenderType renderType = RenderType.entityCutoutNoCull(tex);
         VertexConsumer consumer = stack.hasFoil() ? ItemRenderer.getFoilBufferDirect(buffer, renderType, true, true) : buffer.getBuffer(renderType);
         renderQuad(pose, consumer, packedLight);
      }

      pose.popPose();
   }

   private static void renderQuad(PoseStack pose, VertexConsumer consumer, int packedLight) {
      Matrix4f m = pose.last().pose();
      Pose last = pose.last();
      float h = 0.5F;
      float nx = 0.0F;
      float ny = 0.0F;
      float nz = 1.0F;
      consumer.vertex(m, -h, -h, 0.0F)
         .color(255, 255, 255, 255)
         .uv(0.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
      consumer.vertex(m, h, -h, 0.0F)
         .color(255, 255, 255, 255)
         .uv(1.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
      consumer.vertex(m, h, h, 0.0F)
         .color(255, 255, 255, 255)
         .uv(1.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
      consumer.vertex(m, -h, h, 0.0F)
         .color(255, 255, 255, 255)
         .uv(0.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
   }

   public static PatchItemRenderer create() {
      Minecraft mc = Minecraft.getInstance();
      return new PatchItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
   }
}
