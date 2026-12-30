package com.flpv.inbound.client.render;

import com.flpv.inbound.entity.DebrisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Quaternionf;

public class DebrisRenderer extends EntityRenderer<DebrisEntity> {
   public DebrisRenderer(Context var1) {
      super(var1);
      this.shadowRadius = 0.4F;
   }

   public void render(DebrisEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      BlockState var7 = var1.blockState();
      if (var7.getRenderShape() == RenderShape.MODEL) {
         float var8 = var1.age() + var3;
         boolean var9 = !var1.onGround();
         var4.pushPose();
         float var10 = var1.isChip() ? 0.16F + (var1.getId() & 3) * 0.035F : 1.0F;
         this.shadowRadius = 0.4F * var10;
         var4.translate(0.0, var10 * 0.5, 0.0);
         if (var9) {
            var4.mulPose(new Quaternionf().rotationXYZ(var8 * var1.spinX * 0.0175F, 0.0F, var8 * var1.spinZ * 0.0175F));
         }

         var4.scale(var10, var10, var10);
         var4.translate(-0.5, -0.5, -0.5);
         Minecraft.getInstance().getBlockRenderer().renderSingleBlock(var7, var4, var5, var6, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, (RenderType)null);
         var4.popPose();
         super.render(var1, var2, var3, var4, var5, var6);
      }
   }

   public ResourceLocation getTextureLocation(DebrisEntity var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
