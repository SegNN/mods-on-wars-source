package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.nuclear.flash.FlashChar;
import com.flpv.inbound.nuclear.flash.FlashShadows;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.lighting.FlatQuadLighter;
import net.minecraftforge.client.model.lighting.QuadLighter;
import net.minecraftforge.client.model.lighting.SmoothQuadLighter;
import org.jetbrains.annotations.Nullable;

public final class FlashMarksMesh {
   private static final float DARK_R = 0.86F;
   private static final float DARK_G = 0.89F;
   private static final float DARK_B = 0.92F;
   private static final float LIFT = 0.00390625F;
   private static final double MARK_RANGE = 80.0;
   private static final int MAX_SECTIONS = 64;
   private static final long REBUILD_TICKS = 100L;
   private static final Long2ObjectOpenHashMap<FlashMarksMesh.Cached> CACHE = new Long2ObjectOpenHashMap();

   private FlashMarksMesh() {
   }

   public static void onSection(RenderLevelStageEvent var0) {
   }

   private static void emit(BakedQuad var0, Direction var1, FlashMarksMesh.Face var2, double[] var3, QuadLighter var4, VertexConsumer var5, Pose var6) {
      int[] var7 = var0.getVertices();
      int[] var8 = FlashShadows.axes(var1);
      int var9 = IQuadTransformer.STRIDE;
      int[] var10 = (int[])var7.clone();

      for (int var11 = 0; var11 < 4; var11++) {
         double var12 = bilerp(var3, pos(var7, var11, var8[0]), pos(var7, var11, var8[1]));
         var10[var11 * var9 + IQuadTransformer.COLOR] = darken(var7[var11 * var9 + IQuadTransformer.COLOR], var12);
      }

      var4.process(
         var5,
         var6,
         new BakedQuad(var10, var0.getTintIndex(), var0.getDirection(), var0.getSprite(), var0.isShade(), var0.hasAmbientOcclusion()),
         OverlayTexture.NO_OVERLAY
      );
      if (var2.masked()) {
         float var42 = Float.MAX_VALUE;
         float var43 = -Float.MAX_VALUE;
         float var13 = Float.MAX_VALUE;
         float var14 = -Float.MAX_VALUE;

         for (int var15 = 0; var15 < 4; var15++) {
            float var16 = pos(var7, var15, var8[0]);
            float var17 = pos(var7, var15, var8[1]);
            var42 = Math.min(var42, var16);
            var43 = Math.max(var43, var16);
            var13 = Math.min(var13, var17);
            var14 = Math.max(var14, var17);
         }

         int[] var44 = new int[4];
         int[] var45 = new int[]{-1, -1, -1, -1};

         for (int var46 = 0; var46 < 4; var45[var44[var46]] = var46++) {
            boolean var18 = pos(var7, var46, var8[0]) > (var42 + var43) / 2.0F;
            boolean var19 = pos(var7, var46, var8[1]) > (var13 + var14) / 2.0F;
            var44[var46] = (var18 ? 1 : 0) | (var19 ? 2 : 0);
         }

         if (var45[0] >= 0 && var45[1] >= 0 && var45[2] >= 0 && var45[3] >= 0 && !(var43 - var42 < 1.0E-4) && !(var14 - var13 < 1.0E-4)) {
            int var47 = var1.getAxis().ordinal();
            float var48 = 0.00390625F * var1.getAxisDirection().getStep();
            byte var49 = 16;

            for (int var20 = 0; var20 < var49; var20++) {
               float var21 = Math.max(var13, (float)var20 / var49);
               float var22 = Math.min(var14, (float)(var20 + 1) / var49);
               if (!(var22 <= var21)) {
                  int var23 = 0;

                  while (var23 < var49) {
                     double var24 = var2.cell(var23, var20) / Math.max(1, var2.level());
                     int var26 = var23 + 1;

                     while (var26 < var49 && var2.cell(var26, var20) / Math.max(1, var2.level()) == var24) {
                        var26++;
                     }

                     float var27 = Math.max(var42, (float)var23 / var49);
                     float var28 = Math.min(var43, (float)var26 / var49);
                     var23 = var26;
                     if (!(var28 <= var27) && !(var24 >= 1.0)) {
                        int[] var29 = (int[])var7.clone();

                        for (int var30 = 0; var30 < 4; var30++) {
                           float var31 = (var44[var30] & 1) != 0 ? var28 : var27;
                           float var32 = (var44[var30] & 2) != 0 ? var22 : var21;
                           float var33 = (var31 - var42) / (var43 - var42);
                           float var34 = (var32 - var13) / (var14 - var13);
                           int var35 = var30 * var9;
                           setPos(var29, var30, var8[0], var31);
                           setPos(var29, var30, var8[1], var32);
                           setPos(var29, var30, var47, pos(var7, var30, var47) + var48);

                           for (int var36 = 0; var36 < 2; var36++) {
                              float var37 = uv(var7, var45[0], var36);
                              float var38 = uv(var7, var45[1], var36);
                              float var39 = uv(var7, var45[2], var36);
                              float var40 = uv(var7, var45[3], var36);
                              float var41 = (var37 * (1.0F - var33) + var38 * var33) * (1.0F - var34) + (var39 * (1.0F - var33) + var40 * var33) * var34;
                              var29[var35 + IQuadTransformer.UV0 + var36] = Float.floatToRawIntBits(var41);
                           }

                           int var50 = var7[var45[0] * var9 + IQuadTransformer.COLOR];
                           var29[var35 + IQuadTransformer.COLOR] = darken(var50, bilerp(var3, var31, var32) * var24);
                        }

                        var4.process(
                           var5,
                           var6,
                           new BakedQuad(var29, var0.getTintIndex(), var0.getDirection(), var0.getSprite(), var0.isShade(), var0.hasAmbientOcclusion()),
                           OverlayTexture.NO_OVERLAY
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static float pos(int[] var0, int var1, int var2) {
      return Float.intBitsToFloat(var0[var1 * IQuadTransformer.STRIDE + IQuadTransformer.POSITION + var2]);
   }

   private static void setPos(int[] var0, int var1, int var2, float var3) {
      var0[var1 * IQuadTransformer.STRIDE + IQuadTransformer.POSITION + var2] = Float.floatToRawIntBits(var3);
   }

   private static float uv(int[] var0, int var1, int var2) {
      return Float.intBitsToFloat(var0[var1 * IQuadTransformer.STRIDE + IQuadTransformer.UV0 + var2]);
   }

   private static double bilerp(double[] var0, float var1, float var2) {
      double var3 = Mth.clamp(var1, 0.0F, 1.0F);
      double var5 = Mth.clamp(var2, 0.0F, 1.0F);
      return (var0[0] * (1.0 - var3) + var0[1] * var3) * (1.0 - var5) + (var0[2] * (1.0 - var3) + var0[3] * var3) * var5;
   }

   static int darken(int var0, double var1) {
      double var3 = Mth.clamp(var1 / 7.0, 0.0, 1.0);
      if (var3 <= 0.0) {
         return var0;
      } else {
         var3 = Math.pow(var3, 0.9);
         int var5 = var0 & 0xFF;
         int var6 = var0 >> 8 & 0xFF;
         int var7 = var0 >> 16 & 0xFF;
         var5 = (int)Math.round(var5 * (1.0 - 0.86F * var3));
         var6 = (int)Math.round(var6 * (1.0 - 0.89F * var3));
         var7 = (int)Math.round(var7 * (1.0 - 0.92F * var3));
         return var0 & 0xFF000000 | var7 << 16 | var6 << 8 | var5;
      }
   }

   private record Cached(List<FlashMarksClient.Slice> slices, @Nullable FlashMarksMesh.Section section, long built) {
   }

   private static final class Face {
      final int key;
      final int hash;
      final List<FlashMarksMesh.Part> parts = new ArrayList<>(1);

      Face(int var1, int var2) {
         this.key = var1;
         this.hash = var2;
      }

      boolean masked() {
         for (FlashMarksMesh.Part var2 : this.parts) {
            if (var2.mask != null) {
               return true;
            }
         }

         return false;
      }

      int level() {
         int var1 = 0;

         for (FlashMarksMesh.Part var3 : this.parts) {
            var1 = Math.max(var1, var3.level);
         }

         return var1;
      }

      double cell(int var1, int var2) {
         double var3 = 0.0;

         for (FlashMarksMesh.Part var6 : this.parts) {
            int var7 = var6.mask == null ? 0 : (int)(var6.mask[2 * (var2 * 16 + var1) >> 6] >>> (2 * (var2 * 16 + var1) & 63)) & 3;
            var3 = Math.max(var3, var6.level * (1.0 - var7 / 3.0));
         }

         return var3;
      }
   }

   private record Neighbours(int cx, int cz, Int2IntOpenHashMap[] maps) {
      static FlashMarksMesh.Neighbours around(int var0, int var1, long var2) {
         Int2IntOpenHashMap[] var4 = new Int2IntOpenHashMap[9];

         for (int var5 = -1; var5 <= 1; var5++) {
            for (int var6 = -1; var6 <= 1; var6++) {
               var4[(var5 + 1) * 3 + var6 + 1] = FlashMarksClient.levels(ChunkPos.asLong(var0 + var6, var1 + var5), var2);
            }
         }

         return new FlashMarksMesh.Neighbours(var0, var1, var4);
      }

      int level(BlockPos var1, Direction var2) {
         int var3 = (var1.getX() >> 4) - this.cx;
         int var4 = (var1.getZ() >> 4) - this.cz;
         if (var3 >= -1 && var3 <= 1 && var4 >= -1 && var4 <= 1) {
            Int2IntOpenHashMap var5 = this.maps[(var4 + 1) * 3 + var3 + 1];
            return var5 == null ? 0 : var5.get(FlashChar.key(var1.getX() & 15, var1.getY(), var1.getZ() & 15, var2));
         } else {
            return 0;
         }
      }
   }

   private record Part(int level, @Nullable long[] mask) {
   }

   private record Section(int cx, int sy, int cz, List<FlashMarksMesh.Face> faces, FlashMarksMesh.Neighbours neighbours) {
      @Nullable
      static FlashMarksMesh.Section of(List<FlashMarksClient.Slice> var0, int var1, int var2, int var3, long var4) {
         Int2ObjectOpenHashMap var6 = new Int2ObjectOpenHashMap();

         for (FlashMarksClient.Slice var8 : var0) {
            Int2ObjectOpenHashMap var9 = new Int2ObjectOpenHashMap();

            for (int var10 = 0; var10 < var8.shadows().length; var10++) {
               int var11 = var8.shadows()[var10];
               long[] var12 = Arrays.copyOfRange(var8.masks(), var10 * 8, (var10 + 1) * 8);
               var9.put(var11 & 8388607, var12);
               add(var6, var11, var12);
            }

            for (int var13 : var8.chars()) {
               if (!var9.containsKey(var13 & 8388607)) {
                  add(var6, var13, (long[])null);
               }
            }
         }

         return var6.isEmpty()
            ? null
            : new FlashMarksMesh.Section(var1, var2 >> 4, var3, new ArrayList<>(var6.values()), FlashMarksMesh.Neighbours.around(var1, var3, var4));
      }

      private static void add(Int2ObjectOpenHashMap<FlashMarksMesh.Face> var0, int var1, @Nullable long[] var2) {
         FlashMarksMesh.Face var3 = (FlashMarksMesh.Face)var0.computeIfAbsent(var1 & 8388607, var1x -> new FlashMarksMesh.Face(var1x, FlashChar.hashOf(var1)));
         var3.parts.add(new FlashMarksMesh.Part(FlashChar.level(var1), var2));
      }

      void render(BlockAndTintGetter var1, PoseStack var2, BufferSource var3) {
         Minecraft var4 = Minecraft.getInstance();
         RandomSource var5 = RandomSource.create();
         MutableBlockPos var6 = new MutableBlockPos();
         FlatQuadLighter var7 = new FlatQuadLighter(var4.getBlockColors());
         SmoothQuadLighter var8 = new SmoothQuadLighter(var4.getBlockColors());

         for (FlashMarksMesh.Face var10 : this.faces) {
            BlockPos var11 = new BlockPos(this.cx << 4 | FlashChar.lx(var10.key), FlashChar.y(var10.key), this.cz << 4 | FlashChar.lz(var10.key));
            Direction var12 = FlashChar.face(var10.key);
            BlockState var13 = var1.getBlockState(var11);
            if (var13.getRenderShape() == RenderShape.MODEL && FlashChar.hash(var13.getBlock()) == var10.hash && FlashChar.material(var13) != 0) {
               var6.setWithOffset(var11, var12);
               if (Block.shouldRenderFace(var13, var1, var11, var12, var6)) {
                  double[] var14 = this.corners(var1, var11, var12, var10.level());
                  BakedModel var15 = var4.getBlockRenderer().getBlockModel(var13);
                  ModelData var16 = var15.getModelData(var1, var11, var13, ModelData.EMPTY);
                  long var17 = var13.getSeed(var11);
                  var5.setSeed(var17);

                  for (RenderType var20 : var15.getRenderTypes(var13, var5, var16)) {
                     var5.setSeed(var17);
                     List<BakedQuad> var21 = var15.getQuads(var13, var12, var5, var16, var20);
                     if (!var21.isEmpty()) {
                        boolean var22 = Minecraft.useAmbientOcclusion() && var15.useAmbientOcclusion(var13, var20) && var13.getLightEmission(var1, var11) == 0;
                        QuadLighter var23 = var22 ? var8 : var7;
                        var23.setup(var1, var11, var13);
                        VertexConsumer var24 = var3.getBuffer(var20);
                        var2.pushPose();
                        var2.translate(var11.getX(), var11.getY(), var11.getZ());

                        for (BakedQuad var26 : var21) {
                           FlashMarksMesh.emit(var26, var12, var10, var14, var23, var24, var2.last());
                        }

                        var2.popPose();
                        var23.reset();
                     }
                  }
               }
            }
         }
      }

      private double[] corners(BlockAndTintGetter var1, BlockPos var2, Direction var3, int var4) {
         int[] var5 = FlashShadows.axes(var3);
         double[] var6 = new double[4];

         for (int var7 = 0; var7 < 4; var7++) {
            int var8 = (var7 & 1) == 0 ? -1 : 1;
            int var9 = (var7 & 2) == 0 ? -1 : 1;
            double var10 = var4;
            int var12 = 1;

            for (int var13 = 1; var13 <= 3; var13++) {
               int[] var14 = new int[3];
               if ((var13 & 1) != 0) {
                  var14[var5[0]] = var8;
               }

               if ((var13 & 2) != 0) {
                  var14[var5[1]] = var9;
               }

               int var15 = this.neighbour(var1, var2.offset(var14[0], var14[1], var14[2]), var3);
               if (var15 >= 0) {
                  var10 += var15;
                  var12++;
               }
            }

            var6[var7] = var10 / var12;
         }

         return var6;
      }

      private int neighbour(BlockAndTintGetter var1, BlockPos var2, Direction var3) {
         int var4 = this.neighbours.level(var2, var3);
         if (var4 > 0) {
            return var4;
         } else {
            BlockState var5 = var1.getBlockState(var2);
            if (FlashChar.material(var5) == 0) {
               return -1;
            } else {
               BlockPos var6 = var2.relative(var3);
               return Block.shouldRenderFace(var5, var1, var2, var3, var6) ? 0 : -1;
            }
         }
      }
   }
}
