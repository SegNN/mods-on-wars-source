package com.flpv.client.decor;

import com.flpv.decor.GarlandBlock;
import com.flpv.decor.GarlandBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class GarlandRenderer implements BlockEntityRenderer<GarlandBlockEntity> {
   private static final int VIEW = 80;
   private static final double ROUGH = 676.0;
   private static final ResourceLocation ROPE = new ResourceLocation("flpv", "block/decor/garland");
   private static final ResourceLocation LIGHTS = new ResourceLocation("flpv", "block/decor/lights");
   private static final ResourceLocation FROST = new ResourceLocation("flpv", "block/decor/frost");
   private static final int STRIDE = 10;
   private static final int[][] STRIP = new int[][]{{0, 32}, {32, 32}, {32, 48}, {0, 48}};

   public GarlandRenderer(Context var1) {
   }

   public int getViewDistance() {
      return 80;
   }

   public boolean shouldRenderOffScreen(GarlandBlockEntity var1) {
      return true;
   }

   public void render(GarlandBlockEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      Level var7 = var1.getLevel();
      BlockPos var8 = var1.to();
      if (var7 != null && var8 != null && var1.getBlockState().getBlock() instanceof GarlandBlock var9) {
         TextureAtlas var22 = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
         TextureAtlasSprite var11 = var22.getSprite(ROPE);
         TextureAtlasSprite var12 = var22.getSprite(var9.kind == 1 ? FROST : LIGHTS);
         long var13 = var7.getGameTime();
         GarlandRenderer.Mesh var15 = var1.mesh instanceof GarlandRenderer.Mesh var16 && var16.rope == var11 && var16.bulbs == var12 ? var16 : null;
         if (var15 == null || var13 >= var15.next || var15.next - var13 > 60L) {
            BlockPos var23 = var1.getBlockPos().offset(var8);
            BlockState var25 = var7.getBlockState(var23);
            boolean var18 = var25.is(Blocks.VOID_AIR);
            if (var15 == null || !var18 && var25.is(var9) && var25 != var15.end) {
               var15 = build(var1, var9, !var18 && var25.is(var9) ? var25 : var1.getBlockState(), var8, var11, var12);
               var1.mesh = var15;
            }

            var15.alive = var18 || var25.is(var9);
            var15.next = var13 + 20L + (var1.getBlockPos().hashCode() & 15);

            for (int var19 = 0; var19 < var15.points.length; var19++) {
               var15.light[var19] = LevelRenderer.getLightColor(var7, BlockPos.containing(var15.points[var19].add(Vec3.atLowerCornerOf(var1.getBlockPos()))));
            }
         }

         if (var15.alive) {
            Vec3 var24 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double var26 = Vec3.atCenterOf(var1.getBlockPos()).add(var8.getX() * 0.5, var8.getY() * 0.5, var8.getZ() * 0.5).distanceToSqr(var24);
            float var27 = ((float)(var13 % 24000L) + var2) * 0.05F;
            float var20 = (var1.getBlockPos().hashCode() & 0xFF) * 0.1F;
            float var21 = (float)(Math.sin(var27 * 1.3F + var20) + 0.5 * Math.sin(var27 * 2.9F + var20 * 2.0F));
            put(
               var26 > 676.0 ? var15.far : var15.near,
               var15.light,
               var3,
               var4.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)),
               var6,
               var15.windX * var21,
               var15.windZ * var21
            );
         }
      }
   }

   private static void put(float[] var0, int[] var1, PoseStack var2, VertexConsumer var3, int var4, float var5, float var6) {
      Matrix4f var7 = var2.last().pose();
      Matrix3f var8 = var2.last().normal();

      for (byte var9 = 0; var9 < var0.length; var9 += 10) {
         float var10 = var0[var9] + var5 * var0[var9 + 8];
         float var11 = var0[var9 + 1];
         float var12 = var0[var9 + 2] + var6 * var0[var9 + 8];
         float var13 = var0[var9 + 5];
         float var14 = var0[var9 + 6];
         float var15 = var0[var9 + 7];
         int var16 = (int)var0[var9 + 9];
         var3.vertex(
            var7.m00() * var10 + var7.m10() * var11 + var7.m20() * var12 + var7.m30(),
            var7.m01() * var10 + var7.m11() * var11 + var7.m21() * var12 + var7.m31(),
            var7.m02() * var10 + var7.m12() * var11 + var7.m22() * var12 + var7.m32(),
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            var0[var9 + 3],
            var0[var9 + 4],
            var4,
            var16 < 0 ? 15728880 : var1[var16],
            var8.m00() * var13 + var8.m10() * var14 + var8.m20() * var15,
            var8.m01() * var13 + var8.m11() * var14 + var8.m21() * var15,
            var8.m02() * var13 + var8.m12() * var14 + var8.m22() * var15
         );
      }
   }

   private static GarlandRenderer.Mesh build(
      GarlandBlockEntity var0, GarlandBlock var1, BlockState var2, BlockPos var3, TextureAtlasSprite var4, TextureAtlasSprite var5
   ) {
      GarlandRenderer.Mesh var6 = new GarlandRenderer.Mesh();
      var6.end = var2;
      var6.rope = var4;
      var6.bulbs = var5;
      Vec3 var7 = GarlandBlock.tie(var0.getBlockState());
      Vec3 var8 = GarlandBlock.tie(var2).add(var3.getX(), var3.getY(), var3.getZ());
      Vec3 var9 = var8.subtract(var7);
      double var10 = var9.length();
      int var12 = Math.max(2, Math.min(44, (int)Math.round(var10 * 1.8)));
      double var13 = Math.sqrt(var9.x * var9.x + var9.z * var9.z);
      double var15 = var0.sag(var10) * (var13 < 0.3 ? 0.0 : 1.0);
      var6.points = new Vec3[var12 + 1];
      var6.light = new int[var12 + 1];

      for (int var17 = 0; var17 <= var12; var17++) {
         double var18 = (double)var17 / var12;
         var6.points[var17] = var7.add(var9.x * var18, var9.y * var18 - var15 * 4.0 * var18 * (1.0 - var18), var9.z * var18);
      }

      double var20 = 0.012 * Math.min(var10, 12.0) * (var13 < 0.3 ? 0.4 : 1.0);
      var6.windX = (float)(var13 < 0.3 ? var20 : -var9.z / var13 * var20);
      var6.windZ = (float)(var13 < 0.3 ? 0.0 : var9.x / var13 * var20);
      Vec3 var19 = var13 < 0.3 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(-var9.z / var13, 0.0, var9.x / var13);
      var6.near = new GarlandRenderer.Shape(var6, var1.kind, var19, true).done();
      var6.far = new GarlandRenderer.Shape(var6, var1.kind, var19, false).done();
      return var6;
   }

   private static final class Mesh {
      BlockState end;
      TextureAtlasSprite rope;
      TextureAtlasSprite bulbs;
      float[] near;
      float[] far;
      Vec3[] points;
      int[] light;
      long next;
      boolean alive;
      float windX;
      float windZ;
   }

   private static final class Shape {
      private float[] a = new float[4096];
      private int size;
      private final GarlandRenderer.Mesh m;
      private float wind;
      private int light;

      Shape(GarlandRenderer.Mesh var1, int var2, Vec3 var3, boolean var4) {
         this.m = var1;
         Vec3[] var5 = var1.points;
         int var6 = var5.length - 1;
         Vec3 var7 = new Vec3(0.0, 1.0, 0.0);

         for (int var8 = 0; var8 < var6; var8++) {
            Vec3 var9 = var5[var8 + 1].subtract(var5[var8]).normalize();
            Vec3 var10 = var3.cross(var9).normalize();
            if (var10.y < 0.0) {
               var10 = var10.scale(-1.0);
            }

            if (var2 == 0) {
               this.tube(var5, var8, var3, var10, 0.026, var4 ? 4 : 2);
            } else {
               int[] var11 = GarlandRenderer.STRIP[var2 == 1 ? 0 : 1 + var8 / 2 % 3];
               double var12 = var2 == 1 ? 0.17 : 0.2;

               for (int var14 = 0; var14 < (var4 ? 3 : 2); var14++) {
                  double var15 = Math.PI * var14 / (var4 ? 3 : 2) + 0.35;
                  Vec3 var17 = var3.scale(Math.cos(var15) * var12).add(var10.scale(Math.sin(var15) * var12));
                  Vec3 var18 = var7.add(var3.scale(var14 == 1 ? 0.5 : -0.5)).normalize();
                  int var19 = var11[0] + (var8 & 1) * 16;
                  this.at(var8, var6);
                  this.quad(
                     var1.rope,
                     var5[var8].add(var17),
                     var5[var8].subtract(var17),
                     var5[var8 + 1].subtract(var17),
                     var5[var8 + 1].add(var17),
                     var18,
                     var19 + 0.05F,
                     var11[1] + 0.05F,
                     var19 + 15.95F,
                     var11[1] + 15.95F,
                     var8,
                     var8 + 1,
                     var6
                  );
               }
            }
         }

         for (int var20 = 1; var20 < var6; var20++) {
            this.at(var20, var6);
            if (var2 == 0) {
               this.bulb(var5[var20], var3, var20, var4);
            } else if (var2 == 1 && (var6 - 1) / 2 % 3 == var20 % 3) {
               this.star(var5[var20].add(0.0, -0.17, 0.0), var3, var4);
            } else if (var2 == 1) {
               this.spark(var5[var20], var3, var20);
            }
         }
      }

      private void at(int var1, int var2) {
         float var3 = (float)var1 / var2;
         this.wind = 4.0F * var3 * (1.0F - var3);
         this.light = var1;
      }

      float[] done() {
         return Arrays.copyOf(this.a, this.size);
      }

      private void vertex(TextureAtlasSprite var1, Vec3 var2, Vec3 var3, float var4, float var5, float var6, float var7, int var8) {
         if (this.size + 10 > this.a.length) {
            this.a = Arrays.copyOf(this.a, this.a.length * 2);
         }

         this.a[this.size] = (float)var2.x;
         this.a[this.size + 1] = (float)var2.y;
         this.a[this.size + 2] = (float)var2.z;
         this.a[this.size + 3] = var1.getU(var4 / var6 * 16.0);
         this.a[this.size + 4] = var1.getV(var5 / var6 * 16.0);
         this.a[this.size + 5] = (float)var3.x;
         this.a[this.size + 6] = (float)var3.y;
         this.a[this.size + 7] = (float)var3.z;
         this.a[this.size + 8] = var7;
         this.a[this.size + 9] = var8;
         this.size += 10;
      }

      private void quad(
         TextureAtlasSprite var1,
         Vec3 var2,
         Vec3 var3,
         Vec3 var4,
         Vec3 var5,
         Vec3 var6,
         float var7,
         float var8,
         float var9,
         float var10,
         int var11,
         int var12,
         int var13
      ) {
         float var14 = (float)var11 / var13;
         float var15 = (float)var12 / var13;
         float var16 = 4.0F * var14 * (1.0F - var14);
         float var17 = 4.0F * var15 * (1.0F - var15);
         this.vertex(var1, var2, var6, var7, var8, 64.0F, var16, var11);
         this.vertex(var1, var3, var6, var7, var10, 64.0F, var16, var11);
         this.vertex(var1, var4, var6, var9, var10, 64.0F, var17, var12);
         this.vertex(var1, var5, var6, var9, var8, 64.0F, var17, var12);
      }

      private void tube(Vec3[] var1, int var2, Vec3 var3, Vec3 var4, double var5, int var7) {
         int var8 = var1.length - 1;

         for (int var9 = 0; var9 < var7; var9++) {
            double var10 = (Math.PI * 2) * var9 / Math.max(3, var7);
            double var12 = (Math.PI * 2) * (var9 + 1) / Math.max(3, var7);
            double var14 = (var10 + var12) / 2.0;
            Vec3 var16 = var3.scale(Math.cos(var10) * var5).add(var4.scale(Math.sin(var10) * var5));
            Vec3 var17 = var3.scale(Math.cos(var12) * var5).add(var4.scale(Math.sin(var12) * var5));
            float var18 = (var2 & 1) * 16;
            this.quad(
               this.m.rope,
               var1[var2].add(var16),
               var1[var2].add(var17),
               var1[var2 + 1].add(var17),
               var1[var2 + 1].add(var16),
               var3.scale(Math.cos(var14)).add(var4.scale(Math.sin(var14))),
               var18 + 0.05F,
               var9 * 2 + 0.05F,
               var18 + 15.95F,
               var9 * 2 + 1.95F,
               var2,
               var2 + 1,
               var8
            );
         }
      }

      private void ring(
         TextureAtlasSprite var1,
         Vec3 var2,
         Vec3 var3,
         double var4,
         double var6,
         double var8,
         double var10,
         float var12,
         float var13,
         float var14,
         float var15,
         int var16
      ) {
         Vec3 var17 = new Vec3(-var3.z, 0.0, var3.x);

         for (int var18 = 0; var18 < 4; var18++) {
            Vec3 var19 = var18 == 0 ? var3 : (var18 == 1 ? var17 : (var18 == 2 ? var3.scale(-1.0) : var17.scale(-1.0)));
            Vec3 var20 = new Vec3(-var19.z, 0.0, var19.x);
            Vec3 var21 = var16 < 0
               ? new Vec3(var19.x * 0.25, 1.0, var19.z * 0.25).normalize()
               : new Vec3(var19.x, (var10 - var6) / Math.max(0.01, var4 - var8), var19.z).normalize();
            this.vertex(
               var1, var2.add(var19.scale(var6)).add(var20.scale(-var6)).add(0.0, var4, 0.0), var21, var12, var13, var15, this.wind, var16
            );
            this.vertex(
               var1,
               var2.add(var19.scale(var10)).add(var20.scale(-var10)).add(0.0, var8, 0.0),
               var21,
               var12,
               var13 + var14,
               var15,
               this.wind,
               var16
            );
            this.vertex(
               var1,
               var2.add(var19.scale(var10)).add(var20.scale(var10)).add(0.0, var8, 0.0),
               var21,
               var12 + var14,
               var13 + var14,
               var15,
               this.wind,
               var16
            );
            this.vertex(
               var1,
               var2.add(var19.scale(var6)).add(var20.scale(var6)).add(0.0, var4, 0.0),
               var21,
               var12 + var14,
               var13,
               var15,
               this.wind,
               var16
            );
         }
      }

      private void under(TextureAtlasSprite var1, Vec3 var2, Vec3 var3, double var4, double var6, float var8, float var9, float var10, float var11, int var12) {
         Vec3 var13 = new Vec3(-var3.z, 0.0, var3.x);
         Vec3 var14 = new Vec3(0.0, var12 < 0 ? 1.0 : -1.0, 0.0);
         this.vertex(
            var1, var2.add(var3.scale(var6)).add(var13.scale(var6)).add(0.0, var4, 0.0), var14, var8, var9, var11, this.wind, var12
         );
         this.vertex(
            var1,
            var2.add(var3.scale(var6)).add(var13.scale(-var6)).add(0.0, var4, 0.0),
            var14,
            var8,
            var9 + var10,
            var11,
            this.wind,
            var12
         );
         this.vertex(
            var1,
            var2.add(var3.scale(-var6)).add(var13.scale(-var6)).add(0.0, var4, 0.0),
            var14,
            var8 + var10,
            var9 + var10,
            var11,
            this.wind,
            var12
         );
         this.vertex(
            var1,
            var2.add(var3.scale(-var6)).add(var13.scale(var6)).add(0.0, var4, 0.0),
            var14,
            var8 + var10,
            var9,
            var11,
            this.wind,
            var12
         );
      }

      private void bulb(Vec3 var1, Vec3 var2, int var3, boolean var4) {
         float var5 = var3 % 4 * 8 + 0.6F;
         float var6 = var3 / 4 % 4 * 8 + 0.6F;
         if (var4) {
            this.ring(this.m.rope, var1, var2, 0.02, 0.045, -0.075, 0.045, 0.05F, 8.05F, 7.9F, 64.0F, this.light);
         }

         if (var4) {
            this.ring(this.m.bulbs, var1, var2, -0.07, 0.05, -0.17, 0.082, var5, var6, 6.8F, 32.0F, -1);
            this.ring(this.m.bulbs, var1, var2, -0.17, 0.082, -0.29, 0.03, var5, var6, 6.8F, 32.0F, -1);
            this.under(this.m.bulbs, var1, var2, -0.29, 0.03, var5, var6, 6.8F, 32.0F, -1);
         } else {
            this.ring(this.m.bulbs, var1, var2, -0.05, 0.07, -0.29, 0.07, var5, var6, 6.8F, 32.0F, -1);
         }
      }

      private void spark(Vec3 var1, Vec3 var2, int var3) {
         float var4 = var3 % 4 * 8 + 0.6F;
         float var5 = var3 / 4 % 4 * 8 + 0.6F;
         this.ring(this.m.bulbs, var1, var2, -0.1, 0.034, -0.17, 0.034, var4, var5, 6.8F, 32.0F, -1);
         this.under(this.m.bulbs, var1, var2, -0.17, 0.034, var4, var5, 6.8F, 32.0F, -1);
      }

      private void star(Vec3 var1, Vec3 var2, boolean var3) {
         Vec3 var4 = new Vec3(-var2.z, 0.0, var2.x);

         for (int var5 = 0; var5 < 2; var5++) {
            Vec3 var6 = var2.scale(var5 == 0 ? 1.0 : -1.0);
            Vec3 var7 = var1.add(var6.scale(0.07));

            for (int var8 = 0; var8 < 10; var8++) {
               double var9 = Math.PI * (0.5 + var8 / 5.0);
               double var11 = Math.PI * (0.5 + (var8 + 1) / 5.0);
               double var13 = var8 % 2 == 0 ? 0.27 : 0.11;
               double var15 = var8 % 2 == 0 ? 0.11 : 0.27;
               Vec3 var17 = var1.add(var4.scale(Math.cos(var9) * var13)).add(0.0, Math.sin(var9) * var13, 0.0);
               Vec3 var18 = var1.add(var4.scale(Math.cos(var11) * var15)).add(0.0, Math.sin(var11) * var15, 0.0);
               Vec3 var19 = var6.add(var4.scale(Math.cos((var9 + var11) / 2.0) * 0.7))
                  .add(0.0, Math.sin((var9 + var11) / 2.0) * 0.7, 0.0)
                  .normalize();
               float var20 = 16.0F + (float)(Math.cos(var9) * var13 * 28.0);
               float var21 = 16.0F - (float)(Math.sin(var9) * var13 * 28.0);
               float var22 = 16.0F + (float)(Math.cos(var11) * var15 * 28.0);
               float var23 = 16.0F - (float)(Math.sin(var11) * var15 * 28.0);
               this.vertex(this.m.rope, var7, var19, 16.0F, 16.0F, 64.0F, this.wind, var8 % 2 == 0 ? -1 : this.light);
               this.vertex(this.m.rope, var17, var19, var20, var21, 64.0F, this.wind, var8 % 2 == 0 ? -1 : this.light);
               this.vertex(this.m.rope, var18, var19, var22, var23, 64.0F, this.wind, var8 % 2 == 0 ? -1 : this.light);
               this.vertex(this.m.rope, var7, var19, 16.0F, 16.0F, 64.0F, this.wind, var8 % 2 == 0 ? -1 : this.light);
            }

            if (!var3) {
               return;
            }
         }
      }
   }
}
