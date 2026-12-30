package com.flpv.client.render;

import com.flpv.client.face.MedClient;
import com.flpv.item.MedicalItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class MedItemRenderer extends BlockEntityWithoutLevelRenderer {
   private static final float TILT = 72.0F;

   public MedItemRenderer() {
      super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
   }

   public void renderByItem(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      if (var1.getItem() instanceof MedicalItem var7) {
         boolean var10 = var2 == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
         boolean var9 = var2 == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
         var3.pushPose();
         var3.translate(0.5F, 0.5F, 0.5F);
         if (var10 || var9) {
            var3.mulPose(Axis.ZP.rotationDegrees(var10 ? -72.0F : 72.0F));
         }

         var3.mulPose(Axis.YP.rotationDegrees(90.0F));
         MedClient.item(var3, var4, var5, var6, var7.kit, var10 || var9);
         var3.popPose();
      }
   }
}
