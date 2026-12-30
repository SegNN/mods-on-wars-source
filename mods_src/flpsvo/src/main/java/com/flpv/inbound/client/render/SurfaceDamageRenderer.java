package com.flpv.inbound.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DisplayRenderer.BlockDisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Display.BlockDisplay.BlockRenderState;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Quaternionf;

public final class SurfaceDamageRenderer extends BlockDisplayRenderer {
   public SurfaceDamageRenderer(Context var1) {
      super(var1);
   }

   public void renderInner(BlockDisplay var1, BlockRenderState var2, PoseStack var3, MultiBufferSource var4, int var5, float var6) {
      BlockState var7 = var2.blockState();
      var3.pushPose();
      var3.translate(0.5, 0.0, 0.5);
      int var8 = var1.blockPosition().hashCode();
      var3.mulPose(new Quaternionf().rotateY((var8 & 3) * (float) (Math.PI / 2)));
      var3.translate(-0.5, 0.0, -0.5);
      BlockState var9 = Blocks.BLACKSTONE.defaultBlockState();
      BlockState var10 = Blocks.ANDESITE.defaultBlockState();
      piece(var3, var4, var5, var9, 0.1F, 0.004F, 0.27F, 0.55F, 0.012F, 0.33F, -0.25F);
      piece(var3, var4, var5, var9, 0.38F, 0.005F, 0.12F, 0.35F, 0.012F, 0.48F, 0.22F);
      piece(var3, var4, var5, var9, 0.37F, 0.006F, 0.52F, 0.45F, 0.012F, 0.29F, -0.19F);
      piece(var3, var4, var5, var9, 0.1F, 0.005F, 0.54F, 0.33F, 0.012F, 0.24F, 0.28F);
      piece(var3, var4, var5, var10, 0.17F, 0.022F, 0.31F, 0.42F, 0.018F, 0.26F, -0.2F);
      piece(var3, var4, var5, var10, 0.44F, 0.025F, 0.23F, 0.23F, 0.018F, 0.4F, 0.18F);
      piece(var3, var4, var5, var10, 0.32F, 0.022F, 0.57F, 0.38F, 0.018F, 0.19F, -0.14F);
      piece(var3, var4, var5, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 0.28F, 0.044F, 0.37F, 0.25F, 0.024F, 0.22F, -0.15F);
      piece(var3, var4, var5, var7, 0.2F, 0.065F, 0.32F, 0.16F, 0.045F, 0.12F, 0.27F);
      piece(var3, var4, var5, var7, 0.57F, 0.06F, 0.47F, 0.18F, 0.09F, 0.12F, -0.35F);
      piece(var3, var4, var5, var10, 0.37F, 0.052F, 0.64F, 0.14F, 0.04F, 0.1F, 0.31F);
      piece(var3, var4, var5, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 0.15F, 0.024F, 0.66F, 0.08F, 0.035F, 0.07F, 0.4F);
      var3.popPose();
   }

   private static void piece(
      PoseStack var0, MultiBufferSource var1, int var2, BlockState var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      var0.pushPose();
      var0.translate(var4, var5, var6);
      var0.mulPose(new Quaternionf().rotateY(var10));
      var0.scale(var7, var8, var9);
      Minecraft.getInstance().getBlockRenderer().renderSingleBlock(var3, var0, var1, var2, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, (RenderType)null);
      var0.popPose();
   }

   public ResourceLocation getTextureLocation(BlockDisplay var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
