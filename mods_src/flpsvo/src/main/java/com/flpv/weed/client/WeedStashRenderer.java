package com.flpv.weed.client;

import com.flpv.item.FLPVItems;
import com.flpv.weed.WeedStashEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class WeedStashRenderer extends EntityRenderer<WeedStashEntity> {
   private static final float SCALE = 1.2F;
   private final ItemStack stack = new ItemStack((ItemLike)FLPVItems.WEED_STASH.get());

   public WeedStashRenderer(Context var1) {
      super(var1);
      this.shadowRadius = 0.12F;
   }

   public void render(WeedStashEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      var4.pushPose();
      var4.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(var3, var1.yRotO, var1.getYRot())));
      if (!var1.onGround()) {
         float var7 = 0.060000002F;
         var4.translate(0.0F, var7, 0.0F);
         var4.mulPose(Axis.XP.rotationDegrees((var1.tickCount + var3) * 32.0F));
         var4.translate(0.0F, -var7, 0.0F);
      }

      var4.scale(1.2F, 1.2F, 1.2F);
      Minecraft.getInstance()
         .getItemRenderer()
         .renderStatic(this.stack, ItemDisplayContext.NONE, var6, OverlayTexture.NO_OVERLAY, var4, var5, var1.level(), var1.getId());
      var4.popPose();
      super.render(var1, var2, var3, var4, var5, var6);
   }

   public ResourceLocation getTextureLocation(WeedStashEntity var1) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
