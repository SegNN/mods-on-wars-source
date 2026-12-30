package com.flpv.client.decor;

import com.flpv.FLPV;
import com.flpv.client.render.FLPVLateRenderAccess;
import com.flpv.decor.DecorPiece;
import com.flpv.decor.DecorPlace;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderHighlightEvent.Block;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class DecorGhost {
   private static final Direction[] SIDES = new Direction[]{
      Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
   };
   private static final int[] EDGES = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 0, 2, 1, 3, 4, 6, 5, 7, 0, 4, 1, 5, 2, 6, 3, 7};
   private static final RandomSource RANDOM = RandomSource.create(42L);
   private static final double[][] C = new double[8][3];
   private static final double[] O = new double[3];
   private static boolean broken;

   private DecorGhost() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onStage(RenderLevelStageEvent var0) {
      DecorPlace.Plan var1 = DecorAim.plan();
      if (!broken && var1 != null && var0.getStage() == Stage.AFTER_LEVEL) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.level != null && !var2.options.hideGui) {
            Vec3 var3 = var0.getCamera().getPosition();
            BlockPos var4 = var1.cell();
            PoseStack var5 = FLPVLateRenderAccess.viewPose(var0);
            var5.translate(var4.getX() - var3.x, var4.getY() - var3.y, var4.getZ() - var3.z);
            BufferSource var6 = var2.renderBuffers().bufferSource();
            Object var7 = FLPVLateRenderAccess.begin(var0);

            try {
               boolean var8 = var1.why() == null;
               Matrix4f var9 = var5.last().pose();
               BakedModel var10 = DecorFreeModel.of(var1.piece());
               model(var6.getBuffer(DecorGhost.Types.DEPTH), var9, var10, var1.piece(), var8);
               var6.endBatch(DecorGhost.Types.DEPTH);
               model(var6.getBuffer(DecorGhost.Types.COLOR), var9, var10, var1.piece(), var8);
               var6.endBatch(DecorGhost.Types.COLOR);
               frame(var6.getBuffer(RenderType.debugQuads()), var9, var1.piece(), var8 ? 14469544 : 16730684);
               var6.endBatch(RenderType.debugQuads());
            } catch (Throwable var14) {
               broken = true;
               FLPV.LOGGER.error("[Decor] the ghost is off until the game restarts", var14);
            } finally {
               FLPVLateRenderAccess.end(var7);
            }
         }
      }
   }

   private static void model(VertexConsumer var0, Matrix4f var1, BakedModel var2, DecorPiece var3, boolean var4) {
      for (Direction var8 : SIDES) {
         List var9 = var2.getQuads(var3.look(), var8, RANDOM, ModelData.EMPTY, null);

         for (int var10 = 0; var10 < var9.size(); var10++) {
            BakedQuad var11 = (BakedQuad)var9.get(var10);
            Direction var12 = var11.getDirection();
            var3.turn(var12.getStepX(), var12.getStepY(), var12.getStepZ(), O);
            float var13 = (float)(0.78 + 0.22 * O[1] + 0.08 * Math.abs(O[2]) - 0.06 * Math.abs(O[0]));
            float var14 = var4 ? var13 : Math.min(1.0F, 0.45F + 0.55F * var13);
            float var15 = var13 * (var4 ? 0.97F : 0.3F);
            float var16 = var13 * (var4 ? 0.9F : 0.25F);
            int[] var17 = var11.getVertices();

            for (int var18 = 0; var18 < 4; var18++) {
               int var19 = var18 * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
               int var20 = var18 * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
               var3.point(
                  Float.intBitsToFloat(var17[var19]) * 16.0, Float.intBitsToFloat(var17[var19 + 1]) * 16.0, Float.intBitsToFloat(var17[var19 + 2]) * 16.0, O
               );
               var0.vertex(var1, (float)(O[0] / 16.0), (float)(O[1] / 16.0), (float)(O[2] / 16.0))
                  .color(var14, var15, var16, var4 ? 0.66F : 0.55F)
                  .uv(Float.intBitsToFloat(var17[var20]), Float.intBitsToFloat(var17[var20 + 1]))
                  .endVertex();
            }
         }
      }
   }

   private static void frame(VertexConsumer var0, Matrix4f var1, DecorPiece var2, int var3) {
      for (int var4 = 0; var4 < 8; var4++) {
         var2.corner(var4, C[var4]);
      }

      int var12 = var3 >> 16 & 0xFF;
      int var5 = var3 >> 8 & 0xFF;
      int var6 = var3 & 0xFF;

      for (byte var7 = 0; var7 < EDGES.length; var7 += 2) {
         double[] var8 = C[EDGES[var7]];
         double[] var9 = C[EDGES[var7 + 1]];
         int var10 = EDGES[var7] ^ EDGES[var7 + 1];

         for (byte var11 = 1; var11 <= 4; var11 <<= 1) {
            if (var11 != var10) {
               var2.turn(var11 == 1 ? 0.12 : 0.0, var11 == 2 ? 0.12 : 0.0, var11 == 4 ? 0.12 : 0.0, O);
               put(var0, var1, var8, 1, var12, var5, var6);
               put(var0, var1, var8, -1, var12, var5, var6);
               put(var0, var1, var9, -1, var12, var5, var6);
               put(var0, var1, var9, 1, var12, var5, var6);
            }
         }
      }
   }

   private static void put(VertexConsumer var0, Matrix4f var1, double[] var2, int var3, int var4, int var5, int var6) {
      var0.vertex(var1, (float)((var2[0] + O[0] * var3) / 16.0), (float)((var2[1] + O[1] * var3) / 16.0), (float)((var2[2] + O[2] * var3) / 16.0))
         .color(var4, var5, var6, 225)
         .endVertex();
   }

   @SubscribeEvent
   public static void onOutline(Block var0) {
      DecorPiece var1 = DecorAim.piece();
      BlockPos var2 = DecorAim.at();
      if (var1 != null && var0.getTarget().getBlockPos().equals(var2)) {
         var0.setCanceled(true);
         if (DecorAim.kind() == null) {
            Vec3 var3 = var0.getCamera().getPosition();
            float var4 = (float)(var2.getX() - var3.x);
            float var5 = (float)(var2.getY() - var3.y);
            float var6 = (float)(var2.getZ() - var3.z);
            Matrix4f var7 = var0.getPoseStack().last().pose();
            Matrix3f var8 = var0.getPoseStack().last().normal();
            VertexConsumer var9 = var0.getMultiBufferSource().getBuffer(RenderType.lines());

            for (int var10 = 0; var10 < 8; var10++) {
               var1.corner(var10, C[var10]);
            }

            for (byte var17 = 0; var17 < EDGES.length; var17 += 2) {
               double[] var11 = C[EDGES[var17]];
               double[] var12 = C[EDGES[var17 + 1]];
               float var13 = (float)(var12[0] - var11[0]);
               float var14 = (float)(var12[1] - var11[1]);
               float var15 = (float)(var12[2] - var11[2]);
               float var16 = Math.max(0.001F, (float)Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15));
               var9.vertex(var7, var4 + (float)var11[0] / 16.0F, var5 + (float)var11[1] / 16.0F, var6 + (float)var11[2] / 16.0F)
                  .color(0.0F, 0.0F, 0.0F, 0.5F)
                  .normal(var8, var13 / var16, var14 / var16, var15 / var16)
                  .endVertex();
               var9.vertex(var7, var4 + (float)var12[0] / 16.0F, var5 + (float)var12[1] / 16.0F, var6 + (float)var12[2] / 16.0F)
                  .color(0.0F, 0.0F, 0.0F, 0.5F)
                  .normal(var8, var13 / var16, var14 / var16, var15 / var16)
                  .endVertex();
            }
         }
      }
   }

   private static final class Types extends RenderType {
      static final RenderType DEPTH = create(
         "flpv_decor_ghost_depth",
         DefaultVertexFormat.POSITION_COLOR_TEX,
         Mode.QUADS,
         65536,
         false,
         false,
         CompositeState.builder().setShaderState(POSITION_COLOR_TEX_SHADER).setTextureState(BLOCK_SHEET_MIPPED).setCullState(NO_CULL).setWriteMaskState(DEPTH_WRITE).createCompositeState(false)
      );
      static final RenderType COLOR = create(
         "flpv_decor_ghost",
         DefaultVertexFormat.POSITION_COLOR_TEX,
         Mode.QUADS,
         65536,
         false,
         false,
         CompositeState.builder().setShaderState(POSITION_COLOR_TEX_SHADER).setTextureState(BLOCK_SHEET_MIPPED).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
      );

      private Types(String var1, VertexFormat var2, Mode var3, int var4, boolean var5, boolean var6, Runnable var7, Runnable var8) {
         super(var1, var2, var3, var4, var5, var6, var7, var8);
      }
   }
}
