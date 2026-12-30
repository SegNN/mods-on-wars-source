package com.flpv.client.render;

import com.flpv.block.MainTentBlock;
import com.flpv.block.entity.MainTentBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;

public class MainTentBlockEntityRenderer implements BlockEntityRenderer<MainTentBlockEntity> {
   private static final double GEO_RENDER_XZ_OFFSET = 0.5;
   private static final double GEO_RENDER_Y_OFFSET = 0.51;
   private static final double MODEL_CENTER_X = -0.09375;
   private static final double MODEL_CENTER_Z = 0.0625;
   private static final double MODEL_ORIGIN_X = -0.40625;
   private static final double MODEL_ORIGIN_Z = -0.5625;

   public MainTentBlockEntityRenderer(Context var1) {
   }

   public void render(MainTentBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      var3.pushPose();
      var3.translate(0.5, 0.0, 0.5);
      var3.mulPose(Axis.YP.rotationDegrees(yRotation((Direction)var1.getBlockState().getValue(MainTentBlock.FACING))));
      var3.translate(-0.40625, -0.51, -0.5625);
      BuildStructureRenderer.renderPlanningTable(var3, var4, 15728880);
      var3.popPose();
   }

   public boolean shouldRenderOffScreen(MainTentBlockEntity var1) {
      return true;
   }

   public int getViewDistance() {
      return 96;
   }

   private static float yRotation(Direction var0) {
      if (var0 == Direction.EAST) {
         return 90.0F;
      } else if (var0 == Direction.SOUTH) {
         return 180.0F;
      } else {
         return var0 == Direction.WEST ? 270.0F : 0.0F;
      }
   }
}
