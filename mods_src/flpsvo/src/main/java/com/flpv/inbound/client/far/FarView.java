package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.layer.HeatPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public record FarView(
   Vec3 camera,
   Vector3f forward,
   Vector3f left,
   Vector3f up,
   float partial,
   double far,
   double pixel,
   double edge,
   float ambient,
   double exposure,
   Vector3f sky,
   double range,
   double world,
   double clouds,
   float rain,
   Sight.Air air
) {
   public double skyLuminance() {
      return Math.pow(this.ambient, 4.0);
   }

   public static double skyLuminance(@Nullable ClientLevel var0, float var1) {
      return var0 == null ? 1.0 : Math.pow(ambient(var0, var1), 4.0);
   }

   public FarView exposed(double var1) {
      return new FarView(
         this.camera,
         this.forward,
         this.left,
         this.up,
         this.partial,
         this.far,
         this.pixel,
         this.edge,
         this.ambient,
         var1,
         this.sky,
         this.range,
         this.world,
         this.clouds,
         this.rain,
         this.air
      );
   }

   public static Vector3f sky(LightTexture var0, ClientLevel var1, float var2, Vector3f var3) {
      Vec3 var4 = var1.getCloudColor(var2);
      return open(lightmap(var0, var3), var4.x, var4.y, var4.z, var3);
   }

   public static Vector3f lightmap(LightTexture var0, Vector3f var1) {
      int var2 = var0.lightPixels.getPixelRGBA(0, 15);
      return var1.set((var2 & 0xFF) / 255.0F, (var2 >> 8 & 0xFF) / 255.0F, (var2 >> 16 & 0xFF) / 255.0F);
   }

   static Vector3f open(Vector3f var0, double var1, double var3, double var5, Vector3f var7) {
      double var8 = luma(var0.x(), var0.y(), var0.z());
      double var10 = luma(var1, var3, var5);
      if (var10 <= 1.0E-6) {
         return var7.set(var0);
      } else {
         double var12 = var8 / var10;
         return var7.set((float)Math.min(1.0, var1 * var12), (float)Math.min(1.0, var3 * var12), (float)Math.min(1.0, var5 * var12));
      }
   }

   public static Vector3f fix(Vector3f var0, Vector3f var1, Vector3f var2) {
      return var2.set(ratio(var0.x(), var1.x()), ratio(var0.y(), var1.y()), ratio(var0.z(), var1.z()));
   }

   private static float ratio(float var0, float var1) {
      return var1 <= 1.0E-4F ? 1.0F : var0 / var1;
   }

   private static double luma(double var0, double var2, double var4) {
      return 0.2126 * var0 + 0.7152 * var2 + 0.0722 * var4;
   }

   public float skyLight() {
      return 0.2126F * this.sky.x() + 0.7152F * this.sky.y() + 0.0722F * this.sky.z();
   }

   public static double exposure(ClientLevel var0, float var1) {
      return Sight.exposure(ambient(var0, var1), HeatPass.atEye());
   }

   public static float ambient(ClientLevel var0, float var1) {
      return Mth.clamp(var0.getSkyDarken(var1) * 1.1F - 0.05F, 0.12F, 1.0F);
   }

   public static float adaptation(ClientLevel var0, Vec3 var1, float var2) {
      float var3 = var0.getBrightness(LightLayer.SKY, BlockPos.containing(var1)) / 15.0F;
      return Mth.lerp(var3, 0.12F, ambient(var0, var2));
   }

   public double air(double var1, double var3) {
      return this.air.transmittance(var1, var3);
   }

   public double farShare(double var1) {
      return farShare(var1, this.world);
   }

   public static double depthFar() {
      return Minecraft.getInstance().gameRenderer.getDepthFar() * 0.97;
   }

   public static double entityReach(double var0) {
      return Math.min(1024.0, var0);
   }

   public static double farShare(double var0, double var2) {
      double var4 = 0.8 * var2;
      double var6 = (var0 - var4) / Math.max(1.0, var2 - var4);
      var6 = Math.max(0.0, Math.min(1.0, var6));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }
}
