package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.smoke.SmokeBounds;
import org.joml.FrustumIntersection;
import org.joml.Matrix4fc;

public final class SmokeVisibility {
   private static final FrustumIntersection FRUSTUM = new FrustumIntersection();
   private static final int SIDES = 15;

   private SmokeVisibility() {
   }

   public static void begin(Matrix4fc var0) {
      FRUSTUM.set(var0);
   }

   static boolean visible(FarView var0, SmokeBounds var1) {
      double var2 = var0.camera().x;
      double var4 = var0.camera().y;
      double var6 = var0.camera().z;
      if (var1.empty()) {
         return false;
      } else {
         return var0.air(Math.sqrt(var1.distanceSquared(var2, var4, var6)), var1.maxY - var4) < 0.02
            ? false
            : FRUSTUM.intersectAab(
                  (float)(var1.minX - var2),
                  (float)(var1.minY - var4),
                  (float)(var1.minZ - var6),
                  (float)(var1.maxX - var2),
                  (float)(var1.maxY - var4),
                  (float)(var1.maxZ - var6),
                  15
               )
               < 0;
      }
   }
}
