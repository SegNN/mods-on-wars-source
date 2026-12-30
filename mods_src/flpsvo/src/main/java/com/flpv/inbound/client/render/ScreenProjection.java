package com.flpv.inbound.client.render;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public final class ScreenProjection {
   private static final Matrix4f VIEW_PROJ = new Matrix4f();
   private static final Matrix4f PROJ = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static Vec3 camera = Vec3.ZERO;
   private static float projScale = 1.0F;
   private static float projScaleX = 1.0F;
   private static boolean valid;

   private ScreenProjection() {
   }

   public static void capture(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES) {
         capture(var0.getProjectionMatrix(), var0.getPoseStack().last().pose(), var0.getCamera().getPosition());
      }
   }

   static void capture(Matrix4fc var0, Matrix4fc var1, Vec3 var2) {
      PROJ.set(var0);
      VIEW.set(var1);
      VIEW_PROJ.set(PROJ).mul(VIEW);
      projScale = var0.m11();
      projScaleX = var0.m00();
      camera = var2;
      valid = true;
   }

   public static Matrix4fc worldView() {
      return VIEW;
   }

   @Nullable
   public static float[] project(Vec3 var0) {
      if (!valid) {
         return null;
      } else {
         Vector4f var1 = new Vector4f(
            (float)(var0.x - camera.x), (float)(var0.y - camera.y), (float)(var0.z - camera.z), 1.0F
         );
         VIEW_PROJ.transform(var1);
         return var1.w <= 0.05F ? null : new float[]{(var1.x / var1.w + 1.0F) * 0.5F, (1.0F - var1.y / var1.w) * 0.5F, var1.w};
      }
   }

   @Nullable
   public static float[] rect(AABB var0) {
      return valid ? rect(VIEW_PROJ, camera, var0) : null;
   }

   @Nullable
   public static float[] rect(Matrix4f var0, Vec3 var1, AABB var2) {
      float var3 = Float.MAX_VALUE;
      float var4 = Float.MAX_VALUE;
      float var5 = -Float.MAX_VALUE;
      float var6 = -Float.MAX_VALUE;
      Vector4f var7 = new Vector4f();

      for (int var8 = 0; var8 < 8; var8++) {
         var7.set(
            (float)(((var8 & 1) == 0 ? var2.minX : var2.maxX) - var1.x),
            (float)(((var8 & 2) == 0 ? var2.minY : var2.maxY) - var1.y),
            (float)(((var8 & 4) == 0 ? var2.minZ : var2.maxZ) - var1.z),
            1.0F
         );
         var0.transform(var7);
         if (var7.w <= 0.05F) {
            return null;
         }

         float var9 = (var7.x / var7.w + 1.0F) * 0.5F;
         float var10 = (1.0F - var7.y / var7.w) * 0.5F;
         var3 = Math.min(var3, var9);
         var4 = Math.min(var4, var10);
         var5 = Math.max(var5, var9);
         var6 = Math.max(var6, var10);
      }

      return new float[]{var3, var4, var5, var6};
   }

   @Nullable
   public static float[] rect(Vec3 var0, double var1) {
      return valid ? rect(PROJ, VIEW, camera, var0, var1) : null;
   }

   @Nullable
   public static float[] rect(Matrix4f var0, Matrix4f var1, Vec3 var2, Vec3 var3, double var4) {
      Vector4f var6 = new Vector4f((float)(var3.x - var2.x), (float)(var3.y - var2.y), (float)(var3.z - var2.z), 1.0F);
      var1.transform(var6);
      float var7 = Float.MAX_VALUE;
      float var8 = Float.MAX_VALUE;
      float var9 = -Float.MAX_VALUE;
      float var10 = -Float.MAX_VALUE;
      Vector4f var11 = new Vector4f();

      for (int var12 = 0; var12 < 4; var12++) {
         var11.set(var6.x + ((var12 & 1) == 0 ? -var4 : var4), var6.y + ((var12 & 2) == 0 ? -var4 : var4), var6.z, 1.0);
         var0.transform(var11);
         if (var11.w <= 0.05F) {
            return null;
         }

         float var13 = (var11.x / var11.w + 1.0F) * 0.5F;
         float var14 = (1.0F - var11.y / var11.w) * 0.5F;
         var7 = Math.min(var7, var13);
         var8 = Math.min(var8, var14);
         var9 = Math.max(var9, var13);
         var10 = Math.max(var10, var14);
      }

      return new float[]{var7, var8, var9, var10};
   }

   public static float verticalScale() {
      return projScale * 0.5F;
   }

   public static float horizontalScale() {
      return projScaleX * 0.5F;
   }
}
