package com.flpv.client.render;

import com.flpv.client.face.LighterClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class LighterItemRenderer extends BlockEntityWithoutLevelRenderer {
   private static final float TILT = 62.0F;

   public LighterItemRenderer() {
      super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
   }

   public void renderByItem(ItemStack var1, ItemDisplayContext var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      boolean var7 = var2 == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
      boolean var8 = var2 == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
      var3.pushPose();
      var3.translate(0.5F, 0.51F, 0.5F);
      if (var7 || var8) {
         var3.mulPose(Axis.ZP.rotationDegrees(var7 ? -62.0F : 62.0F));
      }

      var3.mulPose(Axis.YP.rotationDegrees(90.0F));
      var3.translate(0.0F, -0.10625F, 0.0F);
      LighterClient.item(var3, var4, var5, var6, var7 || var8);
      var3.popPose();
   }
}
