package com.raiiiden.warborn.client.patch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.raiiiden.warborn.common.item.WBArmorItem;
import com.raiiiden.warborn.common.network.PatchCatalogPacket;
import com.raiiiden.warborn.common.patch.PatchAttachment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class PatchHumanoidRender {
   private PatchHumanoidRender() {
   }

   public static <M extends LivingEntity> void renderPatches(HumanoidModel<M> model, M entity, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      if (PatchClientData.isCatalogReady()) {
         renderSlot(model, entity, EquipmentSlot.HEAD, poseStack, buffer, packedLight);
         renderSlot(model, entity, EquipmentSlot.CHEST, poseStack, buffer, packedLight);
      }
   }

   private static <M extends LivingEntity> void renderSlot(
      HumanoidModel<M> model, M entity, EquipmentSlot slot, PoseStack poseStack, MultiBufferSource buffer, int packedLight
   ) {
      ItemStack armorStack = entity.getItemBySlot(slot);
      if (!armorStack.isEmpty() && !PatchAttachment.isEmpty(armorStack)) {
         int index = 0;

         for (String patchId : PatchAttachment.getPatchIds(armorStack)) {
            if (!PatchClientData.hasTexture(patchId)) {
               PatchClientData.requestTexture(patchId);
               index++;
            } else {
               PatchCatalogPacket.PatchEntry def = PatchClientData.getDefinition(patchId);
               if (def == null) {
                  index++;
               } else if (slot == EquipmentSlot.HEAD && !"head".equals(def.slot())) {
                  index++;
               } else if (slot == EquipmentSlot.CHEST && !"chest".equals(def.slot())) {
                  index++;
               } else {
                  ResourceLocation texture = PatchClientData.getTexture(patchId);
                  if (texture == null) {
                     index++;
                  } else {
                     String armorType = armorStack.getItem() instanceof WBArmorItem wb ? wb.getArmorType() : "";
                     String slotName = slot == EquipmentSlot.HEAD ? "head" : "chest";
                     PatchArmorTypeAdjustments.Offset armorOffset = PatchArmorTypeAdjustments.get(armorType, slot);
                     PatchAdjustClientState.LiveAdjust live = PatchAdjustClientState.getLive(armorType, slotName);
                     poseStack.pushPose();
                     if (slot == EquipmentSlot.HEAD) {
                        model.head.translateAndRotate(poseStack);
                     } else {
                        model.body.translateAndRotate(poseStack);
                     }

                     float ox = def.offsetX() + armorOffset.x() + live.dx;
                     float oy = def.offsetY() + armorOffset.y() + live.dy;
                     float oz = def.offsetZ() + armorOffset.z() + live.dz + index * 0.002F;
                     poseStack.translate(ox, oy, oz);
                     if (def.rotX() != 0.0F) {
                        poseStack.mulPose(Axis.XP.rotationDegrees(def.rotX()));
                     }

                     if (def.rotY() != 0.0F) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(def.rotY()));
                     }

                     if (def.rotZ() != 0.0F) {
                        poseStack.mulPose(Axis.ZP.rotationDegrees(def.rotZ()));
                     }

                     float scale = def.scale() + armorOffset.scale() + live.dscale;
                     poseStack.scale(scale, scale, scale);
                     VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
                     renderQuad(poseStack, consumer, packedLight);
                     poseStack.popPose();
                     index++;
                  }
               }
            }
         }
      }
   }

   private static void renderQuad(PoseStack poseStack, VertexConsumer consumer, int packedLight) {
      Matrix4f pose = poseStack.last().pose();
      Pose last = poseStack.last();
      float half = 0.5F;
      float nx = 0.0F;
      float ny = 0.0F;
      float nz = 1.0F;
      consumer.vertex(pose, -half, -half, 0.0F)
         .color(255, 255, 255, 255)
         .uv(0.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
      consumer.vertex(pose, half, -half, 0.0F)
         .color(255, 255, 255, 255)
         .uv(1.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
      consumer.vertex(pose, half, half, 0.0F)
         .color(255, 255, 255, 255)
         .uv(1.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
      consumer.vertex(pose, -half, half, 0.0F)
         .color(255, 255, 255, 255)
         .uv(0.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(last.normal(), nx, ny, nz)
         .endVertex();
   }
}
