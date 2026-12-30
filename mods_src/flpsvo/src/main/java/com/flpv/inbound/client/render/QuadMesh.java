package com.flpv.inbound.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Vec3i;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraftforge.client.model.IQuadTransformer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class QuadMesh {
   private static final int STRIDE = 8;
   private static final int WHITE = 16777215;
   private final float[] vertices;
   private final int[] bakedLight;
   private final int[] tint;

   private QuadMesh(float[] var1, int[] var2, int[] var3) {
      this.vertices = var1;
      this.bakedLight = var2;
      this.tint = var3;
   }

   void draw(Pose var1, VertexConsumer var2, int var3, int var4, int var5) {
      Matrix4f var6 = var1.pose();
      Vector3f var7 = new Vector3f();
      Vector3f var8 = new Vector3f();
      float[] var9 = this.vertices;
      byte var10 = 0;

      for (int var11 = 0; var10 < var9.length; var11++) {
         var6.transformPosition(var9[var10], var9[var10 + 1], var9[var10 + 2], var7);
         var1.normal().transform(var9[var10 + 5], var9[var10 + 6], var9[var10 + 7], var8);
         int var12 = this.bakedLight == null ? var4 : brighter(var4, this.bakedLight[var11]);
         int var13 = this.tint == null ? var3 : ARGB32.multiply(var3, 0xFF000000 | this.tint[var11]);
         var2.vertex(var7.x, var7.y, var7.z)
            .color(var13)
            .uv(var9[var10 + 3], var9[var10 + 4])
            .overlayCoords(var5)
            .uv2(var12)
            .normal(var8.x, var8.y, var8.z)
            .endVertex();
         var10 += 8;
      }
   }

   @Nullable
   RenderedBuffer bake(int var1) {
      BufferBuilder var2 = new BufferBuilder(Math.max(256, this.bakedBytes()));
      var2.begin(Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
      this.draw(new PoseStack().last(), var2, white(1.0F), var1, OverlayTexture.NO_OVERLAY);
      return var2.endOrDiscardIfEmpty();
   }

   int bakedBytes() {
      return this.vertices.length / 8 * DefaultVertexFormat.NEW_ENTITY.getVertexSize();
   }

   static int white(float var0) {
      return (int)(Math.max(0.0F, Math.min(1.0F, var0)) * 255.0F) << 24 | 16777215;
   }

   private static int brighter(int var0, int var1) {
      return Math.max(var0 & 65535, var1 & 65535) | Math.max(var0 >>> 16, var1 >>> 16) << 16;
   }

   static QuadMesh.Builder builder() {
      return new QuadMesh.Builder();
   }

   static final class Builder {
      private float[] vertices = new float[2048];
      private int[] light = new int[256];
      private int[] tint = new int[256];
      private int count;
      private boolean anyLight;
      private boolean anyTint;

      QuadMesh.Builder add(List<BakedQuad> var1, Matrix4f var2) {
         return this.add(var1, var2, var0 -> 16777215);
      }

      QuadMesh.Builder add(List<BakedQuad> var1, Matrix4f var2, ToIntFunction<BakedQuad> var3) {
         Matrix3f var4 = var2.normal(new Matrix3f());
         Vector3f var5 = new Vector3f();
         Vector3f var6 = new Vector3f();

         for (BakedQuad var8 : var1) {
            int var9 = var3.applyAsInt(var8) & 16777215;
            int[] var10 = var8.getVertices();
            Vec3i var11 = var8.getDirection().getNormal();

            for (int var12 = 0; var12 < var10.length; var12 += IQuadTransformer.STRIDE) {
               var2.transformPosition(
                  Float.intBitsToFloat(var10[var12 + IQuadTransformer.POSITION]),
                  Float.intBitsToFloat(var10[var12 + IQuadTransformer.POSITION + 1]),
                  Float.intBitsToFloat(var10[var12 + IQuadTransformer.POSITION + 2]),
                  var5
               );
               int var13 = var10[var12 + IQuadTransformer.NORMAL];
               byte var14 = (byte)var13;
               byte var15 = (byte)(var13 >> 8);
               byte var16 = (byte)(var13 >> 16);
               if (var14 == 0 && var15 == 0 && var16 == 0) {
                  var6.set(var11.getX(), var11.getY(), var11.getZ());
               } else {
                  var6.set(var14 / 127.0F, var15 / 127.0F, var16 / 127.0F);
               }

               var4.transform(var6).normalize();
               int var17 = var10[var12 + IQuadTransformer.UV2];
               this.vertex(
                  var5,
                  Float.intBitsToFloat(var10[var12 + IQuadTransformer.UV0]),
                  Float.intBitsToFloat(var10[var12 + IQuadTransformer.UV0 + 1]),
                  var6,
                  var17,
                  var9
               );
            }
         }

         return this;
      }

      private void vertex(Vector3f var1, float var2, float var3, Vector3f var4, int var5, int var6) {
         if ((this.count + 1) * 8 > this.vertices.length) {
            this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
            this.light = Arrays.copyOf(this.light, this.light.length * 2);
            this.tint = Arrays.copyOf(this.tint, this.tint.length * 2);
         }

         this.tint[this.count] = var6;
         this.anyTint |= var6 != 16777215;
         int var7 = this.count * 8;
         this.vertices[var7] = var1.x;
         this.vertices[var7 + 1] = var1.y;
         this.vertices[var7 + 2] = var1.z;
         this.vertices[var7 + 3] = var2;
         this.vertices[var7 + 4] = var3;
         this.vertices[var7 + 5] = var4.x;
         this.vertices[var7 + 6] = var4.y;
         this.vertices[var7 + 7] = var4.z;
         this.light[this.count++] = var5;
         this.anyLight |= var5 != 0;
      }

      QuadMesh build() {
         return new QuadMesh(
            Arrays.copyOf(this.vertices, this.count * 8),
            this.anyLight ? Arrays.copyOf(this.light, this.count) : null,
            this.anyTint ? Arrays.copyOf(this.tint, this.count) : null
         );
      }
   }

   static final class Cached<T> {
      private static int generation;
      private final Supplier<T> build;
      private T mesh;
      private int builtAt = -1;

      Cached(Supplier<T> var1) {
         this.build = var1;
      }

      T get() {
         if (this.builtAt != generation) {
            this.mesh = this.build.get();
            this.builtAt = generation;
         }

         return this.mesh;
      }

      static void invalidateAll() {
         generation++;
      }
   }
}
