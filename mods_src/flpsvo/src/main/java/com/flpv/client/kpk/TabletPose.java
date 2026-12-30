package com.flpv.client.kpk;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class TabletPose {
   private static final float RAD = (float) (Math.PI / 180.0);
   static final float PRESS = 0.34F;
   static final float WAKE = 0.37F;
   static final float OPEN = 0.64F;
   static final float CLOSE = 0.32F;
   static final float TAKE = 0.2F;
   static final float READY = 0.62F;
   static final float LIT = 0.6F;
   static final float AWAY = 0.46F;
   static final float SIZE = 0.6F;
   static final float GRIP_X = 9.85F;
   static final float GRIP_Z = -0.56F;
   static final float ARM = 0.85F;

   private TabletPose() {
   }

   static float clamp(float var0) {
      return var0 <= 0.0F ? 0.0F : (var0 >= 1.0F ? 1.0F : var0);
   }

   static float smooth(float var0) {
      var0 = clamp(var0);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   static float settle(float var0, float var1, float var2) {
      if (var0 >= var2) {
         return 0.0F;
      } else if (var0 <= 0.0F) {
         return 1.0F;
      } else {
         float var3 = (1.0F + var1 * var2) * (float)Math.exp(-var1 * var2);
         float var4 = (1.0F + var1 * var0) * (float)Math.exp(-var1 * var0);
         return var4 - var3 * smooth(var0 / var2);
      }
   }

   static float knock(float var0, float var1) {
      float var2 = (var0 - var1) / 0.055F;
      return var2 <= 0.0F ? 0.0F : var2 * (float)Math.exp(1.0F - var2) * (1.0F - smooth((var0 - var1 - 0.16F) / 0.1F));
   }

   private static Quaternionf turn(float var0, float var1, float var2) {
      return new Quaternionf().rotationY(var0 * (float) (Math.PI / 180.0)).rotateX(var1 * (float) (Math.PI / 180.0)).rotateZ(var2 * (float) (Math.PI / 180.0));
   }

   static TabletPose.Held near(float var0, float var1, float var2) {
      float var3 = settle(var0, 12.5F, 0.64F);
      float var4 = settle(var0, 11.2F, 0.64F);
      float var5 = settle(var0, 10.4F, 0.64F);
      float var6 = knock(var0, 0.34F);
      float var7 = 4.4F * (float)Math.sin(Math.PI * clamp(var0 / 0.64F)) * (1.0F - 0.35F * clamp(var0 / 0.64F));
      Vector3f var8 = new Vector3f(-11.5F * var3, -14.5F * var3 + 1.2F * var4 * (1.0F - var3), -var2 - var7 + 1.5F * var3);
      Quaternionf var9 = turn(62.0F * var4 + 1.8F * var6, -46.0F * var3 + 9.0F * var5 * (1.0F - var5) + 1.2F * var6, 34.0F * var5);
      var8.add(0.0F, 0.0F, -0.22F * var6);
      if (var1 > 0.0F) {
         float var10 = var1 * var1 * (1.6F - 0.6F * var1);
         float var11 = var1 * (0.45F + 0.55F * var1);
         var8.add(-10.5F * var10, -16.5F * var10, -1.6F * (float)Math.sin(Math.PI * clamp(var1)));
         var9 = turn(46.0F * var11, -40.0F * var11, 30.0F * var11).mul(var9);
      }

      return new TabletPose.Held(var8, var9);
   }

   static TabletPose.Arm left(TabletPose.Held var0, float var1) {
      return fist(var0, -1.0F, handle(var0, -1.0F, -2.2F, var1), new Vector3f(-15.5F, -19.5F, -6.5F));
   }

   static TabletPose.Arm right(TabletPose.Held var0, float var1, float var2, float var3, float var4, float var5) {
      float var6 = smooth((var1 - 0.09F) / 0.25F) * (1.0F - smooth(var2 * 2.2F));
      float var7 = smooth((var1 - 0.34F - 0.05F) / 0.21F);
      float var8 = (1.0F - var7) * (1.7F * (1.0F - var6) - 0.25F * knock(var1, 0.31F));
      Vector3f var9 = handle(var0, 1.0F, -2.2F, var3);
      Vector3f var10 = var0.point(4.4F, -2.9F, 2.1F + var8, 1.0F);
      Vector3f var11 = var0.point(9.4F, clamp((var5 + 3.0F) / 4.4F) * 4.4F - 3.9F, 2.0F, 1.0F);
      Vector3f var12 = var10.lerp(var9, var7).add(var0.turn.transform(new Vector3f(0.0F, 0.0F, 2.2F * (float)Math.sin(Math.PI * var7)))).lerp(var11, var4);
      var12.add(8.5F * (1.0F - var6), -12.0F * (1.0F - var6), 3.5F * (1.0F - var6));
      return fist(var0, 1.0F, var12, new Vector3f(15.5F, -19.0F, -6.0F));
   }

   private static Vector3f handle(TabletPose.Held var0, float var1, float var2, float var3) {
      return var0.point(var1 * Math.max(9.85F, 8.6F + var3), var2, -0.56F, 1.0F);
   }

   private static TabletPose.Arm fist(TabletPose.Held var0, float var1, Vector3f var2, Vector3f var3) {
      Vector3f var4 = new Vector3f(var2).sub(var3).normalize();
      Vector3f var5 = var0.turn.transform(new Vector3f(-var1, 0.0F, 0.0F));
      var5.sub(new Vector3f(var4).mul(var5.dot(var4))).normalize();
      return new TabletPose.Arm(var2.add(new Vector3f(var4).mul(1.7F)), var4, var5);
   }

   static Quaternionf arm(TabletPose.Arm var0, boolean var1) {
      Vector3f var2 = var1 ? new Vector3f(var0.palm).cross(var0.along) : new Vector3f(var0.along).cross(var0.palm);
      return new Quaternionf()
         .setFromNormalized(new Matrix3f(var1 ? new Vector3f(var0.palm).negate() : new Vector3f(var0.palm), new Vector3f(var0.along), var2.negate()));
   }

   static TabletPose.Held lap(float var0, float var1) {
      Quaternionf var2 = new Quaternionf()
         .setFromNormalized(new Matrix3f(new Vector3f(-1.0F, 0.0F, 0.0F), new Vector3f(0.0F, -0.57F, -0.8216F), new Vector3f(0.0F, -0.8216F, 0.57F)));
      Vector3f var3 = new Vector3f(5.6F, 12.0F, -3.0F).lerp(new Vector3f(0.0F, 7.6F, -7.8F), var0);
      return new TabletPose.Held(
         var3.add(1.6F * (float)Math.sin(Math.PI * clamp(var0)), var1, 0.0F), new Quaternionf().rotationZ(-0.9599311F * (1.0F - smooth(var0))).mul(var2)
      );
   }

   static float light(float var0, float var1, float var2) {
      float var3 = (var0 - var1) / 0.2F;
      if (var3 <= 0.0F) {
         return 0.0F;
      } else {
         float var4 = var3 < 0.22F
            ? var3 / 0.22F * 0.55F
            : (var3 < 0.4F ? 0.55F - 0.3F * (var3 - 0.22F) / 0.18F : 0.25F + 0.75F * smooth((var3 - 0.4F) / 0.6F));
         return var4 * (1.0F - smooth(var2 * 3.4F));
      }
   }

   static TabletPose.Held on(float var0, float var1, float var2) {
      Quaternionf var3 = new Quaternionf()
         .setFromNormalized(new Matrix3f(new Vector3f(-1.0F, 0.0F, 0.0F), new Vector3f(0.0F, -0.7F, -0.714F), new Vector3f(0.0F, -0.714F, 0.7F)));
      Quaternionf var4 = new Quaternionf()
         .setFromNormalized(new Matrix3f(new Vector3f(0.0F, 0.94F, -0.34F), new Vector3f(0.0F, -0.34F, -0.94F), new Vector3f(-1.0F, 0.0F, 0.0F)));
      float var5 = smooth(var0);
      float var6 = (float)Math.sin(Math.PI * clamp(var0));
      Vector3f var7 = new Vector3f(6.6F, 11.4F + var1, 2.2F).lerp(new Vector3f(0.2F, 6.0F + var1 * 0.8F, -8.6F), var0);
      var7.add(3.0F * var6, 0.8F * var6, -2.4F * var6);
      return new TabletPose.Held(var7.add(0.0F, var2, 0.0F), var4.slerp(var3, var5));
   }

   static Vector3f holdOn(TabletPose.Held var0) {
      return var0.point(-10.35F, -0.6F, -1.06F, 0.6F);
   }

   static Vector3f restOn(TabletPose.Held var0) {
      return var0.point(10.35F, -0.6F, -1.06F, 0.6F);
   }

   static Vector3f touchOn(TabletPose.Held var0, float var1, float var2, float var3) {
      return var0.point(var1, var2, 4.0F + 1.2F * var3, 0.6F);
   }

   static float[] work(int var0, float var1) {
      float var2 = 3.4F;
      float var3 = var1 / var2 + (var0 & 7) * 0.13F;
      int var4 = (int)Math.floor(var3);
      float var5 = (var3 - var4) * var2;
      float var6 = hash(var0, var4, 1);
      float var7 = hash(var0, var4, 2);
      float var8 = hash(var0, var4, 3);
      float var9 = hash(var0, var4, 4);
      float var10 = 5.0F - 6.2F * var6;
      float var11 = 2.6F - 4.6F * var7;
      float var13 = 1.0F;
      int var14 = 1 + (int)(var8 * 2.99F);
      boolean var15 = var9 > 0.62F;
      float var16 = var15 ? 0.62F : 0.26F * var14;
      float var17 = 0.34F;
      float var18 = var17 + var16 + 0.1F;
      float var12 = smooth(var5 / var17) * (1.0F - smooth((var5 - var18) / 0.42F));
      if (var5 > var17 && var5 < var17 + var16) {
         float var19 = var5 - var17;
         if (var15) {
            var13 = 1.0F - smooth(var19 / 0.1F) + smooth((var19 - 0.5F) / 0.12F);
            float var20 = smooth((var19 - 0.08F) / 0.42F);
            if (var8 > 0.5F) {
               var11 += 2.6F * var20 - 1.0F;
            } else {
               var10 -= 3.4F * var20 - 1.4F;
            }
         } else {
            float var21 = var19 % 0.26F / 0.26F;
            var13 = 1.0F - (float)Math.sin(Math.PI * var21);
         }
      }

      return new float[]{var10, var11, var13 * 1.5F, var12};
   }

   private static float hash(int var0, int var1, int var2) {
      int var3 = var0 * 374761393 + var1 * 668265263 + var2 * 974634777;
      var3 = (var3 ^ var3 >>> 13) * 1274126177;
      return ((var3 ^ var3 >>> 16) & 65535) / 65535.0F;
   }

   record Arm(Vector3f end, Vector3f along, Vector3f palm) {
   }

   record Held(Vector3f at, Quaternionf turn) {
      Vector3f point(float var1, float var2, float var3, float var4) {
         return this.turn.transform(new Vector3f(var1, var2, var3).mul(var4)).add(this.at);
      }
   }
}
