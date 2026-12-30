package com.flpv.client.render;

import com.flpv.block.SawBlock;
import com.flpv.block.entity.SawBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;

public class SawRenderer implements BlockEntityRenderer<SawBlockEntity> {
   private static final String[] PARTS = new String[]{"blade", "roller", "press"};
   private static final ResourceLocation[][] MODELS = new ResourceLocation[2][PARTS.length];
   private static final float[] BLADES = new float[]{-2.8F, 0.0F, 2.8F};
   private static final float[] ROLLERS = new float[]{22.0F, 18.6F, 15.2F, -15.2F, -18.6F, -22.0F};
   private static final float[] PRESSES = new float[]{6.5F, -6.5F};
   private static final float LOG_Y = 18.55F;
   private static final float HALF = 6.5F;
   private static final float TEETH = 9.0F;

   public static void registerModels(RegisterAdditional var0) {
      for (ResourceLocation[] var4 : MODELS) {
         for (ResourceLocation var8 : var4) {
            var0.register(var8);
         }
      }
   }

   public SawRenderer(Context var1) {
   }

   public int getViewDistance() {
      return 48;
   }

   public void render(SawBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      BlockState var7 = var1.getBlockState();
      boolean var8 = (Integer)var7.getValue(SawBlock.WORK) != 0;
      boolean var9 = var1.waiting(var2);
      float var10 = var1.log(var2);
      if (var8 || var9) {
         VertexConsumer var11 = var4.getBuffer(Sheets.cutoutBlockSheet());
         var3.pushPose();
         var3.translate(0.5F, 0.0F, 0.5F);
         var3.mulPose(Axis.YP.rotationDegrees(-180.0F - ((Direction)var7.getValue(SawBlock.FACING)).toYRot()));
         if (var9 || !Float.isNaN(var10)) {
            var3.pushPose();
            var3.translate(0.0F, 1.159375F, 0.0F);
            if (var9) {
               WoodShapes.trunk(var3, var11, 10.1F, 23.1F, var5, var6);
            }

            if (!Float.isNaN(var10)) {
               WoodShapes.trunk(var3, var11, Math.max(9.0F, var10 - 6.5F), var10 + 6.5F, var5, var6);
               WoodShapes.boards(var3, var11, var10 - 6.5F, Math.min(9.0F, var10 + 6.5F), var5, var6);
            }

            var3.popPose();
         }

         if (var8) {
            ResourceLocation[] var12 = MODELS[var7.getValue(SawBlock.BLUE) ? 1 : 0];
            var3.translate(-0.5F, 0.0F, -0.5F);
            float var13 = var1.spin(var2);
            float var14 = var1.roll(var2);

            for (float var18 : BLADES) {
               part(var12[0], var7, var3, var11, 0.0F, var18, 12.0F, -var13, var5, var6);
            }

            for (float var25 : ROLLERS) {
               part(var12[1], var7, var3, var11, var25, 0.0F, 12.2F, var14, var5, var6);
            }

            for (float var26 : PRESSES) {
               part(var12[2], var7, var3, var11, var26, 0.0F, 24.9F, -var14, var5, var6);
            }
         }

         var3.popPose();
      }
   }

   private static void part(
      ResourceLocation var0, BlockState var1, PoseStack var2, VertexConsumer var3, float var4, float var5, float var6, float var7, int var8, int var9
   ) {
      var2.pushPose();
      var2.translate(var4 / 16.0F, 0.0F, var5 / 16.0F);
      LatheRenderer.turn(var2, Axis.ZP, var7, 8.0F, var6, 0.0F);
      LatheRenderer.draw(var0, var1, var2, var3, var8, var9);
      var2.popPose();
   }

   static {
      for (int var0 = 0; var0 < 2; var0++) {
         for (int var1 = 0; var1 < PARTS.length; var1++) {
            MODELS[var0][var1] = new ResourceLocation("flpv", "block/saw/" + (var0 == 0 ? "rf_" : "nato_") + PARTS[var1]);
         }
      }
   }
}
