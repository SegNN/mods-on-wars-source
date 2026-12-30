package com.raiiiden.warborn.client.renderer.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.warborn.common.item.BackpackItem;
import com.raiiiden.warborn.common.item.WBArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

public class WarbornCuriosLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
   public WarbornCuriosLayer(RenderLayerParent<T, M> renderer) {
      super(renderer);
   }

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
      float headPitch
   ) {
      CuriosApi.getCuriosInventory(entity)
         .ifPresent(
            handler -> {
               for (SlotResult slotResult : handler.findCurios(WarbornCuriosLayer::isSupportedCurio)) {
                  if (slotResult.slotContext().visible()) {
                     ItemStack stack = slotResult.stack();
                     String slotId = slotResult.slotContext().identifier();
                     if (stack.getItem() instanceof BackpackItem backpack) {
                        if ("backpack".equals(slotId) || "back".equals(slotId)) {
                           WarbornCuriosRendererCache.renderBackpack(
                              WarbornCuriosRendererCache.getBackpackRenderer(backpack),
                              backpack,
                              entity,
                              stack,
                              (HumanoidModel<?>)this.getParentModel(),
                              poseStack,
                              bufferSource,
                              packedLight
                           );
                        }
                     } else if (stack.getItem() instanceof WBArmorItem armor) {
                        String armorType = armor.getArmorType();
                        if (armorType.contains("uniform") || armorType.contains("shoulderpads")) {
                           WarbornCuriosRendererCache.renderArmor(
                              WarbornCuriosRendererCache.getArmorRenderer(armor),
                              armor,
                              entity,
                              stack,
                              (HumanoidModel<?>)this.getParentModel(),
                              poseStack,
                              bufferSource,
                              packedLight
                           );
                        }
                     }
                  }
               }
            }
         );
   }

   private static boolean isSupportedCurio(ItemStack stack) {
      if (stack.getItem() instanceof BackpackItem) {
         return true;
      } else if (!(stack.getItem() instanceof WBArmorItem armor)) {
         return false;
      } else {
         String armorType = armor.getArmorType();
         return armorType.contains("uniform") || armorType.contains("shoulderpads");
      }
   }
}
