package com.raiiiden.warborn.client.renderer.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raiiiden.warborn.client.renderer.armor.WarbornBackpackRenderer;
import com.raiiiden.warborn.client.renderer.armor.WarbornGenericArmorRenderer;
import com.raiiiden.warborn.common.item.BackpackItem;
import com.raiiiden.warborn.common.item.WBArmorItem;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class WarbornCuriosRendererCache {
   private static final Map<Item, WarbornGenericArmorRenderer> ARMOR_RENDERERS = new ConcurrentHashMap<>();
   private static final Map<Item, WarbornBackpackRenderer> BACKPACK_RENDERERS = new ConcurrentHashMap<>();

   private WarbornCuriosRendererCache() {
   }

   public static WarbornGenericArmorRenderer getArmorRenderer(WBArmorItem item) {
      return ARMOR_RENDERERS.computeIfAbsent(item, ignored -> new WarbornGenericArmorRenderer(item));
   }

   public static WarbornBackpackRenderer getBackpackRenderer(BackpackItem item) {
      return BACKPACK_RENDERERS.computeIfAbsent(item, ignored -> new WarbornBackpackRenderer(item));
   }

   public static void renderArmor(
      WarbornGenericArmorRenderer renderer,
      WBArmorItem item,
      LivingEntity entity,
      ItemStack stack,
      HumanoidModel<?> parentModel,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight
   ) {
      parentModel.copyPropertiesTo(renderer);
      renderer.prepForRender(entity, stack, EquipmentSlot.CHEST, renderer);
      renderer.renderToBuffer(
         poseStack,
         bufferSource.getBuffer(RenderType.armorCutoutNoCull(renderer.getTextureLocation(item))),
         packedLight,
         OverlayTexture.NO_OVERLAY,
         1.0F,
         1.0F,
         1.0F,
         1.0F
      );
   }

   public static void renderBackpack(
      WarbornBackpackRenderer renderer,
      BackpackItem item,
      LivingEntity entity,
      ItemStack stack,
      HumanoidModel<?> parentModel,
      PoseStack poseStack,
      MultiBufferSource bufferSource,
      int packedLight
   ) {
      parentModel.copyPropertiesTo(renderer);
      renderer.prepForRender(entity, stack, EquipmentSlot.CHEST, renderer);
      renderer.renderToBuffer(
         poseStack,
         bufferSource.getBuffer(RenderType.armorCutoutNoCull(renderer.getTextureLocation(item))),
         packedLight,
         OverlayTexture.NO_OVERLAY,
         1.0F,
         1.0F,
         1.0F,
         1.0F
      );
   }
}
