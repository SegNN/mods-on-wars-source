package com.flpv.inbound.client.fx.layer;

import com.flpv.inbound.client.far.FarView;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Vector4f;

public final class FxFrame {
   public final Vec3 cam;
   public final FrustumIntersection frustum;
   private final FarView view;
   private final float fogStart;
   private final float fogEnd;
   private final boolean cylinder;

   FxFrame(FarView var1, FrustumIntersection var2, FxFrame.Fog var3) {
      this.cam = var1.camera();
      this.frustum = var2;
      this.view = var1;
      this.fogStart = var3.start;
      this.fogEnd = var3.end;
      this.cylinder = var3.shape == FogShape.CYLINDER;
   }

   public float haze(double var1, double var3) {
      return (float)this.view.air(var1, var3);
   }

   public float near(double var1) {
      return (float)(1.0 - this.view.farShare(var1));
   }

   public float fog(double var1, double var3, double var5) {
      if (this.fogEnd <= this.fogStart) {
         return 0.0F;
      } else {
         double var7 = this.cylinder ? Math.max(Math.sqrt(var1 * var1 + var5 * var5), Math.abs(var3)) : Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5);
         if (var7 <= this.fogStart) {
            return 0.0F;
         } else if (var7 >= this.fogEnd) {
            return 1.0F;
         } else {
            float var9 = (float)((var7 - this.fogStart) / (this.fogEnd - this.fogStart));
            return Mth.clamp(var9 * var9 * (3.0F - 2.0F * var9), 0.0F, 1.0F);
         }
      }
   }

   static final class Fog {
      float start;
      float end;
      FogShape shape = FogShape.SPHERE;
      final float[] color = new float[4];

      Vector4f haze(double var1, Vector4f var3) {
         boolean var4 = this.end > this.start;
         return var3.set((float)(3.912 / var1), var4 ? this.start : 1.0E9F, var4 ? this.end : 2.0E9F, this.shape == FogShape.CYLINDER ? 1.0F : 0.0F);
      }
   }
}
