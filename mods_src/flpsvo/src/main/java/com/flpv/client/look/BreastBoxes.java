package com.flpv.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.Direction;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class BreastBoxes {
   private static final BreastBoxes.Box[][] SKIN = new BreastBoxes.Box[2][5];
   private static final BreastBoxes.Box[] JACKET = new BreastBoxes.Box[2];
   private static final Vector3f NORMAL;
   private static final Vector3f POS;

   private BreastBoxes() {
   }

   static BreastBoxes.Box skin(boolean var0, int var1) {
      return SKIN[var0 ? 0 : 1][Math.max(1, Math.min(4, var1))];
   }

   static BreastBoxes.Box jacket(boolean var0) {
      return JACKET[var0 ? 0 : 1];
   }

   private static float[][] corners(float var0, float var1, float var2, int var3, int var4, int var5) {
      float var6 = var0 + var3;
      float var7 = var1 + var4;
      float var8 = var2 + var5;
      return new float[][]{
         {var6, var1, var2},
         {var6, var7, var2},
         {var0, var7, var2},
         {var0, var1, var8},
         {var6, var1, var8},
         {var6, var7, var8},
         {var0, var7, var8},
         {var0, var1, var2}
      };
   }

   private static BreastBoxes.Box breast(int var0, int var1, int var2, int var3, float var4, float var5, float var6, int var7, int var8, int var9) {
      float[][] var10 = corners(var4, var5, var6, var7, var8, var9);
      return new BreastBoxes.Box(
         new BreastBoxes.Quad[]{
            new BreastBoxes.Quad(
               var2 + 4 + var7, var3 + 4, var2 + 4 + var7 + 4, var3 + 4 + var8, var0, var1, Direction.EAST, var10[4], var10[0], var10[1], var10[5]
            ),
            new BreastBoxes.Quad(var2, var3 + 4, var2 + 4, var3 + 4 + var8, var0, var1, Direction.WEST, var10[7], var10[3], var10[6], var10[2]),
            new BreastBoxes.Quad(var2 + 4, var3, var2 + 4 + var7, var3 + 4, var0, var1, Direction.DOWN, var10[4], var10[3], var10[7], var10[0]),
            new BreastBoxes.Quad(
               var2 + 4, var3 + 4 + 4, var2 + 4 + var7, var3 + 1 + 4 + var8, var0, var1 - 1, Direction.UP, var10[1], var10[2], var10[6], var10[5]
            ),
            new BreastBoxes.Quad(var2 + 4, var3 + 4, var2 + 4 + var7, var3 + 4 + var8, var0, var1, Direction.NORTH, var10[0], var10[7], var10[2], var10[1])
         }
      );
   }

   private static BreastBoxes.Box overlay(
      boolean var0, int var1, int var2, int var3, int var4, float var5, float var6, float var7, int var8, int var9, int var10
   ) {
      float[][] var11 = corners(var5, var6, var7, var8, var9, var10);
      BreastBoxes.Quad var12 = var0
         ? new BreastBoxes.Quad(var3, var4 + var10, var3 + var10, var4 + var10 + var9, var1, var2, Direction.WEST, var11[7], var11[3], var11[6], var11[2])
         : new BreastBoxes.Quad(
            var3 + var10 + var8,
            var4 + var10,
            var3 + var10 + var8 + var10,
            var4 + var10 + var9,
            var1,
            var2,
            Direction.EAST,
            var11[4],
            var11[0],
            var11[1],
            var11[5]
         );
      return new BreastBoxes.Box(
         new BreastBoxes.Quad[]{
            var12,
            new BreastBoxes.Quad(var3 + var10, var4, var3 + var10 + var8, var4 + var10, var1, var2, Direction.DOWN, var11[4], var11[3], var11[7], var11[0]),
            new BreastBoxes.Quad(
               var3 + var10,
               var4 + var10 + 4,
               var3 + var10 + var8,
               var4 + 1 + var10 + var9,
               var1,
               var2 - 1,
               Direction.UP,
               var11[1],
               var11[2],
               var11[6],
               var11[5]
            ),
            new BreastBoxes.Quad(
               var3 + var10, var4 + var10, var3 + var10 + var8, var4 + var10 + var9, var1, var2, Direction.NORTH, var11[0], var11[7], var11[2], var11[1]
            )
         }
      );
   }

   static void render(BreastBoxes.Box var0, PoseStack var1, VertexConsumer var2, int var3, int var4, float var5, float var6, float var7, float var8) {
      Matrix4f var9 = var1.last().pose();
      Matrix3f var10 = var1.last().normal();

      for (BreastBoxes.Quad var14 : var0.quads) {
         NORMAL.set(var14.nx, var14.ny, var14.nz).mul(var10);

         for (int var15 = 0; var15 < 4; var15++) {
            POS.set(var14.xyz[var15 * 3] / 16.0F, var14.xyz[var15 * 3 + 1] / 16.0F, var14.xyz[var15 * 3 + 2] / 16.0F).mulPosition(var9);
            var2.vertex(POS.x(), POS.y(), POS.z())
               .color(var5, var6, var7, var8)
               .uv(var14.uv[var15 * 2], var14.uv[var15 * 2 + 1])
               .overlayCoords(var4)
               .uv2(var3)
               .normal(NORMAL.x(), NORMAL.y(), NORMAL.z())
               .endVertex();
         }
      }
   }

   static {
      for (int var0 = 1; var0 <= 4; var0++) {
         SKIN[0][var0] = breast(64, 64, 16, 17, -4.0F, 0.0F, 0.0F, 4, 5, var0);
         SKIN[1][var0] = breast(64, 64, 20, 17, 0.0F, 0.0F, 0.0F, 4, 5, var0);
      }

      JACKET[0] = overlay(true, 64, 64, 17, 34, -4.0F, 0.0F, 0.0F, 4, 5, 3);
      JACKET[1] = overlay(false, 64, 64, 21, 34, 0.0F, 0.0F, 0.0F, 4, 5, 3);
      NORMAL = new Vector3f();
      POS = new Vector3f();
   }

   static final class Box {
      final BreastBoxes.Quad[] quads;

      Box(BreastBoxes.Quad[] var1) {
         this.quads = var1;
      }
   }

   static final class Quad {
      final float[] xyz = new float[12];
      final float[] uv = new float[8];
      final float nx;
      final float ny;
      final float nz;

      Quad(float var1, float var2, float var3, float var4, float var5, float var6, Direction var7, float[]... var8) {
         for (int var9 = 0; var9 < 4; var9++) {
            this.xyz[var9 * 3] = var8[var9][0];
            this.xyz[var9 * 3 + 1] = var8[var9][1];
            this.xyz[var9 * 3 + 2] = var8[var9][2];
         }

         this.uv[0] = var3 / var5;
         this.uv[1] = var2 / var6;
         this.uv[2] = var1 / var5;
         this.uv[3] = var2 / var6;
         this.uv[4] = var1 / var5;
         this.uv[5] = var4 / var6;
         this.uv[6] = var3 / var5;
         this.uv[7] = var4 / var6;
         this.nx = var7.getStepX();
         this.ny = var7.getStepY();
         this.nz = var7.getStepZ();
      }
   }
}
