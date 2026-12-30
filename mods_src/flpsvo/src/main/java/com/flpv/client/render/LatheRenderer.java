package com.flpv.client.render;

import com.flpv.block.LatheBlock;
import com.flpv.block.entity.LatheBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.client.model.data.ModelData;

public class LatheRenderer implements BlockEntityRenderer<LatheBlockEntity> {
   private static final String[] PARTS = new String[]{"spindle", "carriage", "cross", "wheel_carriage", "wheel_cross"};
   private static final ResourceLocation[][] MODELS = new ResourceLocation[2][PARTS.length];

   public static void registerModels(RegisterAdditional var0) {
      for (ResourceLocation[] var4 : MODELS) {
         for (ResourceLocation var8 : var4) {
            var0.register(var8);
         }
      }
   }

   public LatheRenderer(Context var1) {
   }

   public int getViewDistance() {
      return 48;
   }

   public void render(LatheBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      BlockState var7 = var1.getBlockState();
      if ((Integer)var7.getValue(LatheBlock.WORK) != 0) {
         ResourceLocation[] var8 = MODELS[var7.getValue(LatheBlock.BLUE) ? 1 : 0];
         VertexConsumer var9 = var4.getBuffer(Sheets.cutoutBlockSheet());
         float var10 = var1.feed(var2);
         float var11 = var1.out(var2);
         var3.pushPose();
         var3.translate(0.5F, 0.0F, 0.5F);
         var3.mulPose(Axis.YP.rotationDegrees(-180.0F - ((Direction)var7.getValue(LatheBlock.FACING)).toYRot()));
         var3.translate(-0.5F, 0.0F, -0.5F);
         var3.pushPose();
         turn(var3, Axis.XP, -var1.spin(var2), 0.0F, 17.4F, 8.65F);
         draw(var8[0], var7, var3, var9, var5, var6);
         var3.popPose();
         var3.translate(-var10 / 16.0F, 0.0F, 0.0F);
         draw(var8[1], var7, var3, var9, var5, var6);
         var3.pushPose();
         turn(var3, Axis.ZP, var10 * 110.0F, 8.1F, 10.9F, 0.0F);
         draw(var8[3], var7, var3, var9, var5, var6);
         var3.popPose();
         var3.translate(0.0F, 0.0F, -var11 / 16.0F);
         draw(var8[2], var7, var3, var9, var5, var6);
         turn(var3, Axis.ZP, var11 * 260.0F, 6.0F, 14.55F, 0.0F);
         draw(var8[4], var7, var3, var9, var5, var6);
         var3.popPose();
      }
   }

   static void turn(PoseStack var0, Axis var1, float var2, float var3, float var4, float var5) {
      var0.translate(var3 / 16.0F, var4 / 16.0F, var5 / 16.0F);
      var0.mulPose(var1.rotationDegrees(var2));
      var0.translate(-var3 / 16.0F, -var4 / 16.0F, -var5 / 16.0F);
   }

   public static void draw(ResourceLocation var0, BlockState var1, PoseStack var2, VertexConsumer var3, int var4, int var5) {
      Minecraft var6 = Minecraft.getInstance();
      var6.getBlockRenderer().getModelRenderer().renderModel(var2.last(), var3, var1, var6.getModelManager().getModel(var0), 1.0F, 1.0F, 1.0F, var4, var5, ModelData.EMPTY, null);
   }

   static {
      for (int var0 = 0; var0 < 2; var0++) {
         for (int var1 = 0; var1 < PARTS.length; var1++) {
            MODELS[var0][var1] = new ResourceLocation("flpv", "block/lathe/" + (var0 == 0 ? "rf_" : "nato_") + PARTS[var1]);
         }
      }
   }
}
