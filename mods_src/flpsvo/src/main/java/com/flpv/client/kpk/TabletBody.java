package com.flpv.client.kpk;

import org.joml.Vector3f;

record TabletBody(boolean shown, float light, float head, TabletPose.Held held, TabletPose.Held lap, Vector3f left, float leftK, Vector3f right, float rightK) {
   static TabletBody at(int var0, float var1, float var2, float var3) {
      float var4 = TabletPose.clamp((var1 - 0.16000001F) / 0.45999998F);
      float var5 = var2 < 0.0F ? 0.0F : var2;
      var4 = 1.0F - (1.0F - var4) * (1.0F - var4) * (1.0F - 0.4F * var4);
      if (var5 > 0.0F) {
         var4 *= 1.0F - TabletPose.smooth((var5 - 0.06F) / 0.27120003F);
      }

      float var6 = 0.16F * (float)Math.sin(var1 * 1.7F + var0);
      float var7 = TabletPose.knock(var1, 0.57000005F);
      TabletPose.Held var8 = TabletPose.on(var4, var3, var6 * var4 + 0.35F * var7);
      float var9 = TabletPose.smooth(var1 / 0.2F) * (1.0F - TabletPose.smooth((var5 - 0.322F) / 0.13800001F));
      float var10 = TabletPose.smooth((var1 - 0.3F) / 0.28000003F) * (1.0F - TabletPose.smooth(var5 / 0.16F));
      Vector3f var11 = TabletPose.holdOn(var8);
      Vector3f var12 = TabletPose.restOn(var8);
      float var13 = var1 - 0.62F - 0.35F;
      if (var13 > 0.0F) {
         float[] var14 = TabletPose.work(var0, var13);
         float var15 = var14[3] * TabletPose.smooth(var13 / 0.4F);
         float var16 = (float)Math.sin(Math.PI * TabletPose.clamp(var15));
         var12.lerp(TabletPose.touchOn(var8, var14[0], var14[1], var14[2]), var15).add(0.0F, -0.9F * var16, -0.3F * var16);
      }

      boolean var18 = var1 >= 0.16000001F && (var2 < 0.0F || var5 < 0.368F);
      float var19 = TabletPose.smooth((var1 - 0.26F) / 0.42F) * (1.0F - TabletPose.smooth(var5 / 0.3F));
      return new TabletBody(var18, TabletPose.light(var1, 0.6F, var5 / 0.46F), var19, var8, TabletPose.lap(var4, var6 * var4), var11, var9, var12, var10);
   }
}
