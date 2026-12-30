package com.flpv.client.view;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class FpGunMotion {
   private static final double OMEGA = 12.0;
   private static double pos;
   private static double vel;
   private static long last;
   private static float run;
   private static long lastRun;
   private static final Map<Object, FpGunMotion.Spring> SPRINGS = new IdentityHashMap<>();

   private FpGunMotion() {
   }

   public static float aim(float var0) {
      long var1 = System.nanoTime();
      double var3 = (var1 - last) / 1.0E9;
      last = var1;
      if (!(var3 > 0.5) && !Double.isNaN(pos) && !Double.isNaN(vel)) {
         double var5 = pos - var0;
         double var7 = vel + 12.0 * var5;
         double var9 = Math.exp(-12.0 * var3);
         pos = var0 + (var5 + var7 * var3) * var9;
         vel = (vel - var7 * 12.0 * var3) * var9;
         return aimNow();
      } else {
         pos = var0;
         vel = 0.0;
         return var0;
      }
   }

   public static float follow(Object var0, float var1) {
      return SPRINGS.computeIfAbsent(var0, var0x -> new FpGunMotion.Spring()).step(var1);
   }

   public static float aimNow() {
      return Mth.clamp((float)pos, 0.0F, 1.0F);
   }

   public static void sway(LocalPlayer var0, PoseStack var1, float var2, float var3) {
      long var4 = System.nanoTime();
      float var6 = Math.min(0.1F, (float)(var4 - lastRun) / 1.0E9F);
      lastRun = var4;
      boolean var7 = var0.isSprinting() && var0.onGround() && FpView.runSway();
      run = run + ((var7 ? 1.0F : 0.0F) - run) * (1.0F - (float)Math.exp(-var6 * 8.0F));
      float var8 = run * (1.0F - var3);
      if (!(var8 < 0.005F)) {
         float var9 = (var0.walkDist + (var0.walkDist - var0.walkDistO) * var2) * (float) Math.PI;
         var1.translate(Mth.sin(var9) * 0.022F * var8, Math.abs(Mth.cos(var9)) * 0.016F * var8, 0.0F);
      }
   }

   public static final class Spring {
      private double pos;
      private double vel;
      private long last;

      public float step(float var1) {
         long var2 = System.nanoTime();
         double var4 = (var2 - this.last) / 1.0E9;
         this.last = var2;
         if (!(var4 > 0.5) && !Double.isNaN(this.pos) && !Double.isNaN(this.vel)) {
            double var6 = this.pos - var1;
            double var8 = this.vel + 12.0 * var6;
            double var10 = Math.exp(-12.0 * var4);
            this.pos = var1 + (var6 + var8 * var4) * var10;
            this.vel = (this.vel - var8 * 12.0 * var4) * var10;
            return (float)this.pos;
         } else {
            this.pos = var1;
            this.vel = 0.0;
            return var1;
         }
      }
   }
}
