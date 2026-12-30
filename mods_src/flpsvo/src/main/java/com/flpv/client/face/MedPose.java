package com.flpv.client.face;

import com.flpv.kpz.ExecutionScript;
import com.flpv.medical.MedScript;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class MedPose {
   static final float U = 0.035F;
   static final float FROM = 3.3F;
   static final float TO = 8.4F;
   static final float BAND = 1.1F;
   static final float OVER = 0.62F;
   private static final float PI = (float) Math.PI;
   private static final float RAD = (float) (Math.PI / 180.0);
   private static final Vector3f FIST = v(0.105F, -0.128F, -0.54F);
   private static final Vector3f ALONG = v(0.8F, 0.3F, -0.5F).normalize();
   private static final Vector3f UP = square(v(0.0F, 1.0F, 0.0F), ALONG);
   private static final Vector3f EYES = new Vector3f(ALONG).cross(UP);
   private static final Vector3f LOW_LEFT = v(-0.3F, -0.8F, -0.38F);
   private static final Vector3f LOW_RIGHT = v(0.42F, -0.78F, -0.34F);
   static final Vector3f LIES = new Vector3f(2.35F, 1.1F, 0.75F);
   private static final Quaternionf UPRIGHT = new Quaternionf().rotationZ((float) Math.PI);
   private static final Vector3f ACROSS = v(-1.2F, 8.6F, -7.6F);
   private static final Vector3f HANGS_L = v(6.3F, 10.8F, -0.5F);
   private static final Vector3f HANGS_R = v(-6.3F, 10.8F, -0.5F);

   private MedPose() {
   }

   private static Vector3f v(float var0, float var1, float var2) {
      return new Vector3f(var0, var1, var2);
   }

   static float ease(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * var0 * (var0 * (var0 * 6.0F - 15.0F) + 10.0F);
   }

   private static float go(float var0, float var1, float var2) {
      return ease((var0 - var1) / (var2 - var1));
   }

   private static Vector3f mix(Vector3f var0, Vector3f var1, float var2) {
      return new Vector3f(var0).lerp(var1, var2);
   }

   private static Vector3f square(Vector3f var0, Vector3f var1) {
      return new Vector3f(var0).sub(new Vector3f(var1).mul(var0.dot(var1))).normalize();
   }

   private static Quaternionf axes(Vector3f var0, Vector3f var1) {
      return new Quaternionf().setFromNormalized(new Matrix3f(var0, var1, new Vector3f(var0).cross(var1)));
   }

   private static MedPose.Arm hand(Vector3f var0, Vector3f var1, float var2) {
      Vector3f var3 = v(0.5F, -0.64F, -0.08F).add(new Vector3f(var0).sub(0.1F, -0.1F, -0.5F).mul(0.3F));
      Vector3f var4 = new Vector3f(var0).sub(var3).normalize();
      Vector3f var5 = square(var1, var4);
      return new MedPose.Arm(new Vector3f(var0).sub(new Vector3f(var5).mul(var2 * 0.035F)).add(new Vector3f(var4).mul(0.0385F)), var4, var5);
   }

   private static Vector3f onArm(Vector3f var0, float var1) {
      return new Vector3f(ALONG).mul(-var1 * 0.035F).add(var0);
   }

   static MedPose.Near near(int var0, float var1, float var2, float var3) {
      MedPose.Near var4 = new MedPose.Near();
      if (MedScript.lift(var0)) {
         nearLift(var4, var0, var1, var3);
      } else {
         nearSelf(var4, var0, var1, var3);
      }

      float var5 = go(var1, 0.0F, 0.34F);
      if (var5 < 1.0F && var0 != 3) {
         MedPose.Near var6 = rest(var0 == 2 || var0 == 5, 1.0F, var3);
         var4.right = var4.right == null ? var6.right : blend(var6.right, var4.right, var5);
         if (var4.roll != null && var6.roll != null) {
            var4.roll = blend(var6.roll, var4.roll, var5);
         }

         if (var6.box != null) {
            if (var4.box != null) {
               var4.box = blend(var6.box, var4.box, var5);
            } else {
               var4.box = var6.box;
               var4.box.at.y -= 0.7F * var5;
            }
         }
      }

      lower(var4, var2);
      return var4;
   }

   static MedPose.Near rest(boolean var0, float var1, float var2) {
      MedPose.Near var3 = new MedPose.Near();
      float var4 = 0.003F * (float)Math.sin(var2 * 1.1F);
      float var5 = 0.0045F * (float)Math.sin(var2 * 1.6F + 1.0F);
      if (var0) {
         var3.box = new MedPose.Thing(
            v(0.235F + var4, -0.335F + var5, -0.6F), new Quaternionf().rotationY(-0.55850536F).rotateX(0.4537856F).rotateZ(0.06981317F)
         );
         Vector3f var6 = v(-0.34F, 0.42F, -0.84F).normalize();
         var3.right = new MedPose.Arm(var3.box.point(0.6F, -2.0F, 0.4F, 0.035F), var6, square(v(0.0F, 1.0F, 0.2F), var6));
      } else {
         Vector3f var7 = v(0.215F + var4, -0.205F + var5, -0.56F);
         var3.right = hand(var7, v(-1.0F, 0.1F, 0.1F).normalize(), 3.0F);
         var3.roll = new MedPose.Thing(var7, new Quaternionf().rotationY(0.55F).rotateZ(-0.12F));
      }

      lower(var3, var1);
      return var3;
   }

   private static void lower(MedPose.Near var0, float var1) {
      if (!(var1 >= 1.0F)) {
         Vector3f var2 = v(0.0F, -0.62F * (1.0F - var1), 0.05F * (1.0F - var1));

         for (MedPose.Arm var6 : new MedPose.Arm[]{var0.left, var0.right}) {
            if (var6 != null) {
               var6.end.add(var2);
            }
         }

         for (MedPose.Thing var10 : new MedPose.Thing[]{var0.roll, var0.box, var0.tube}) {
            if (var10 != null) {
               var10.at.add(var2);
            }
         }

         if (var0.from != null) {
            var0.from.add(var2);
            var0.to.add(var2);
         }
      }
   }

   private static MedPose.Thing blend(MedPose.Thing var0, MedPose.Thing var1, float var2) {
      return new MedPose.Thing(mix(var0.at, var1.at, var2), new Quaternionf(var0.turn).slerp(var1.turn, var2));
   }

   private static MedPose.Arm blend(MedPose.Arm var0, MedPose.Arm var1, float var2) {
      Vector3f var3 = mix(var0.along, var1.along, var2).normalize();
      Vector3f var4 = mix(var0.palm, var1.palm, var2);
      if (var4.lengthSquared() < 0.01F) {
         var4.set(var1.palm);
      }

      return new MedPose.Arm(mix(var0.end, var1.end, var2), var3, square(var4, var3));
   }

   private static void nearSelf(MedPose.Near var0, int var1, float var2, float var3) {
      boolean var4 = var1 == 2;
      float var5 = MedScript.length(var1);
      float var6 = go(var2, var5 - 0.46F, var5 - 0.04F);
      float var7 = (float)Math.sin(var3 * 1.7F);
      float var8 = var4 ? go(var2, 1.5999999F, 1.76F) : go(var2, 0.0F, 0.4F);
      float var9 = var4 ? 3.02F : 0.42F;
      float var10 = var4 ? 4.02F : 2.42F;
      float var11 = var4 ? 4.26F : 2.72F;
      float var12 = var4 ? bump(var2, 1.92F, 0.16F) : 0.0F;
      float var13 = go(var2, var10, var11 - 0.04F) * (1.0F - go(var2, var11, var11 + 0.1F));
      Vector3f var14 = mix(LOW_LEFT, FIST, var8 * (1.0F - var6)).add(0.012F * var13, -0.012F * var12 + 0.0035F * var7 + 0.004F * var13, 0.0F);
      var0.left = new MedPose.Arm(var14, new Vector3f(ALONG), new Vector3f(UP).negate());
      if (var4 && var2 < 1.8399999F) {
         nearCase(var0, var2, var7);
      }

      if (var4 && var2 < 2.76F) {
         nearNeedle(var0, var2, var14);
      } else {
         float var15 = MedScript.wrapped(var1, var2);
         float var16 = MedScript.turns(var1);
         float var17 = var16 * var15;
         float var18 = (float) (Math.PI * 2) * var17;
         float var19 = 3.3F + 5.0999994F * var15;
         Vector3f var20 = new Vector3f(UP).mul((float)Math.cos(var18)).add(new Vector3f(EYES).mul((float)Math.sin(var18)));
         float var21 = 4.05F - 0.7F * (float)Math.pow(Math.sin(var18), 2.0);
         Vector3f var22 = onArm(var14, var19).add(new Vector3f(var20).mul(var21 * 0.035F));
         Vector3f var23 = onArm(var14, 3.3F).add(new Vector3f(UP).mul(0.14175001F));
         float var24 = var4 ? go(var2, 2.76F, 3.02F) : go(var2, 0.0F, 0.42F);
         float var25 = go(var2, var10, var11 - 0.1F);
         float var26 = go(var2, var11 + 0.05F, var5 - 0.1F);
         Vector3f var27 = mix(var4 ? LOW_RIGHT : v(0.215F, -0.205F, -0.56F), var23, var24);
         if (var15 > 0.0F) {
            var27 = var22;
         }

         Vector3f var28 = onArm(var14, 8.4F).add(0.215F, 0.075F, 0.075F);
         var27 = mix(var27, var28, var25).add(0.045F * bump(var2, var11, 0.2F), 0.02F * bump(var2, var11, 0.2F), 0.0F);
         var27 = mix(var27, LOW_RIGHT, var26);
         var0.right = hand(var27, new Vector3f(ALONG).negate().add(new Vector3f(var20).mul(-0.25F)).normalize(), 3.0F);
         var0.roll = new MedPose.Thing(var27, axes(ALONG, new Vector3f(UP)).rotateX(-var18 * 1.6F).rotateLocalZ(0.12F * var25));
         if (var15 > 0.01F && var2 < var11 + 0.02F) {
            float var29 = var18 - 0.95F * (1.0F - var25) - 0.35F;
            var0.from = onArm(var14, var19)
               .add(new Vector3f(UP).mul((float)Math.cos(var29)).add(new Vector3f(EYES).mul((float)Math.sin(var29))).mul(0.09870001F));
            var0.to = new Vector3f(var27).sub(new Vector3f(var20).mul(0.042000003F * (1.0F - var25))).add(new Vector3f(ALONG).mul(-0.0315F * var25));
            var0.wide = new Vector3f(ALONG).mul(0.0385F);
         }
      }
   }

   private static float bump(float var0, float var1, float var2) {
      float var3 = (var0 - var1) / var2;
      return !(var3 <= 0.0F) && !(var3 >= 1.0F) ? (float)Math.sin((float) Math.PI * Math.sqrt(var3)) : 0.0F;
   }

   private static float lid(float var0) {
      float var1 = go(var0, 0.48F, 0.9F);
      return -112.0F * var1 - 7.0F * bump(var0, 0.86F, 0.22F);
   }

   private static MedPose.Thing box(float var0, float var1) {
      float var2 = go(var0, 1.42F, 1.8F);
      Vector3f var3 = mix(v(-0.1F, -0.8F, -0.44F), v(0.0F, -0.292F, -0.56F), 1.0F - var2).add(0.0F, 0.003F * var1 - 0.008F * bump(var0, 0.4F, 0.14F), 0.0F);
      return new MedPose.Thing(var3, new Quaternionf().rotationY((float) (-Math.PI / 20)).rotateX(0.6632251F).rotateZ(-0.034906585F));
   }

   private static void nearCase(MedPose.Near var0, float var1, float var2) {
      MedPose.Thing var3 = box(var1, var2);
      var0.box = var3;
      var0.lid = lid(var1);
      if (var1 < 1.66F) {
         Vector3f var4 = v(0.4F, 0.46F, -0.79F).normalize();
         var0.left = new MedPose.Arm(var3.point(-1.5F, -2.0F, 1.2F, 0.035F), var4, square(v(0.0F, 1.0F, 0.2F), var4));
      }
   }

   static Quaternionf lies(Quaternionf var0) {
      return new Quaternionf(var0).rotateZ((float) (-Math.PI / 2));
   }

   private static void nearNeedle(MedPose.Near var0, float var1, Vector3f var2) {
      MedPose.Thing var3 = box(var1, 0.0F);
      Quaternionf var4 = lies(var3.turn);
      Vector3f var5 = new Quaternionf().rotationX(lid(var1) * (float) (Math.PI / 180.0)).transform(v(0.0F, 0.55F, 4.9F)).add(0.0F, 1.35F, -2.3F);
      Vector3f var6 = var3.point(var5.x, var5.y, var5.z, 0.035F);
      Vector3f var7 = var3.point(LIES.x, LIES.y + 0.2F, LIES.z, 0.035F);
      Vector3f var8 = onArm(var2, 6.0F);
      Vector3f var9 = new Vector3f(UP).mul(0.098F).add(var8);
      Vector3f var10 = new Vector3f(UP).mul(0.9F).add(new Vector3f(EYES).mul(0.42F)).normalize();
      Vector3f var11 = new Vector3f(var9).add(new Vector3f(var10).mul(0.05425F));
      Vector3f var12 = new Vector3f(var9).add(new Vector3f(var10).mul(0.182F));
      Vector3f var13 = v(0.2F, -0.15F, -0.46F);
      Vector3f var14 = mix(v(0.3F, -0.42F, -0.5F), var6, go(var1, 0.02F, 0.37F));
      var14 = mix(var14, var7, go(var1, 0.71999997F, 0.99F));
      var14 = mix(var14, var13, go(var1, 1.0699999F, 1.4399999F)).add(0.0F, 0.05F * bump(var1, 0.71999997F, 0.34F), 0.02F * bump(var1, 0.71999997F, 0.34F));
      var14 = mix(var14, var12, go(var1, 1.52F, 1.78F));
      var14 = mix(var14, var11, go(var1, 1.8199999F, 1.9399999F));
      var14 = mix(var14, var12, go(var1, 2.42F, 2.5800002F));
      var14 = mix(var14, v(0.5F, -0.62F, -0.44F), go(var1, 2.5600002F, 2.72F));
      float var15 = go(var1, 0.77F, 0.99F);
      float var16 = go(var1, 1.04F, 1.42F);
      float var17 = go(var1, 1.4599999F, 1.76F);
      Vector3f var18 = mix(v(-0.9F, -0.4F, 0.0F), v(-1.0F, 0.0F, 0.15F), var15);
      var0.right = hand(var14, var18, 0.4F + 2.0F * var15);
      var0.lying = var1 < 1.02F;
      Quaternionf var19 = new Quaternionf().rotationZ(-0.41887903F).rotateX(0.2443461F);
      Quaternionf var20 = axes(square(ALONG, var10), var10);
      Quaternionf var21 = new Quaternionf(var4).slerp(var19, var16).slerp(var20, var17);
      float var22 = go(var1, 2.6200001F, 3.02F);
      var21.rotateZ(-2.4F * var22);
      if (!var0.lying && var22 < 0.95F) {
         var0.tube = new MedPose.Thing(new Vector3f(var14).sub(var21.transform(v(0.0F, 0.047250003F, 0.0F))), var21);
      }

      var0.squeeze = go(var1, 2.02F, 2.3400002F);
   }

   private static void nearLift(MedPose.Near var0, int var1, float var2, float var3) {
      float var4 = go(var2, 0.0F, 0.45F);
      float var5 = (float)Math.sin((float) (Math.PI * 2) * var2 / 0.62F);
      float var6 = var1 == 5 ? 1.45F : 1.0F;
      if (var1 == 3) {
         float var16 = 0.03F * Math.max(0.0F, var5);
         Vector3f var17 = mix(LOW_LEFT, v(-0.055F, -0.245F - var16, -0.6F), var4);
         Vector3f var18 = mix(LOW_RIGHT, v(0.075F, -0.225F - var16, -0.6F), var4);
         Vector3f var20 = v(0.34F, -0.02F, -0.94F).normalize();
         Vector3f var22 = v(-0.34F, -0.02F, -0.94F).normalize();
         var0.left = new MedPose.Arm(var17, var20, square(v(0.0F, -1.0F, 0.0F), var20));
         var0.right = new MedPose.Arm(var18, var22, square(v(0.0F, -1.0F, 0.0F), var22));
      } else {
         Vector3f var7 = v(0.42F, 0.06F, -0.9F).normalize();
         Vector3f var8 = mix(LOW_LEFT, v(-0.085F, -0.235F + 0.004F * var5, -0.6F), var4);
         var0.left = new MedPose.Arm(var8, var7, square(v(0.0F, -1.0F, 0.0F), var7));
         float var9 = 0.0F;
         if (var1 == 5) {
            float var10 = go(var2, 0.2F, 0.55F);
            float var11 = go(var2, 0.6F, 0.7F) * (1.0F - go(var2, 1.0F, 1.14F));
            float var12 = go(var2, 1.06F, 1.34F);
            if (var2 < 1.34F) {
               Vector3f var24 = v(0.3F, 0.86F, 0.42F).normalize();
               Vector3f var25 = mix(LOW_RIGHT, v(0.075F, -0.175F, -0.61F), var10).add(new Vector3f(var24).mul(-0.055F * var11));
               var25 = mix(var25, v(0.5F, -0.62F, -0.44F), var12);
               var0.right = hand(var25, v(-1.0F, 0.0F, 0.15F), 2.4F);
               Quaternionf var27 = axes(square(v(1.0F, 0.0F, 0.0F), var24), var24);
               var0.tube = new MedPose.Thing(new Vector3f(var25).sub(var27.transform(v(0.0F, 0.047250003F, 0.0F))), var27);
               var0.squeeze = go(var2, 0.72F, 0.96F);
               return;
            }

            var9 = 1.3F;
         }

         float var19 = var2 - var9;
         float var21 = go(var19, 0.02F, 0.42F);
         float var23 = (float) (Math.PI * 2) * Math.max(0.0F, var19 - 0.36F) / 0.92F * var6;
         Vector3f var13 = v(0.07F, -0.265F, -0.62F);
         Vector3f var14 = v(0.0F, (float)Math.cos(var23), (float)Math.sin(var23));
         Vector3f var15 = mix(LOW_RIGHT, new Vector3f(var13).add(0.012F * (float)Math.sin(var23 * 0.5F), 0.112F * var14.y, 0.088F * var14.z), var21);
         var0.right = hand(var15, new Vector3f(var14).mul(0.8F).negate().add(-0.5F, 0.0F, 0.0F).normalize(), 2.55F);
         var0.roll = new MedPose.Thing(var15, new Quaternionf().rotationY(0.25F).rotateX(var23 * 1.6F));
         if (var21 > 0.9F) {
            var0.from = v(-0.02F, -0.262F, -0.625F);
            var0.to = new Vector3f(var15).sub(new Vector3f(var14).mul(0.042000003F));
            var0.wide = v(0.72F, 0.0F, 0.1F).mul(0.0385F);
         }
      }
   }

   static Vector3f elbow(Vector3f var0, Vector3f var1, Vector3f var2) {
      Vector3f var3 = new Vector3f(var1).sub(var0);
      float var4 = Math.min(var3.length(), 10.999F);
      float var5 = (11.0F + var4 * var4) / (2.0F * var4);
      float var6 = (float)Math.sqrt(Math.max(0.0F, 36.0F - var5 * var5));
      var3.normalize();
      Vector3f var7 = square(var2, var3);
      return new Vector3f(var0).add(var3.mul(var5)).add(var7.mul(var6));
   }

   static MedPose.On self(int var0, float var1, float var2, float var3, float var4) {
      MedPose.On var5 = new MedPose.On();
      boolean var6 = var0 == 2;
      float var7 = MedScript.length(var0);
      float var8 = go(var1, var7 - 0.5F, var7);
      float var9 = var6 ? 3.02F : 0.42F;
      float var10 = var6 ? 4.02F : 2.42F;
      float var11 = var6 ? 4.26F : 2.72F;
      var5.leftOn = go(var1, 0.0F, 0.38F) * (1.0F - var8) * var2;
      var5.rightOn = go(var1, 0.0F, 0.38F) * (1.0F - var8) * var2;
      Vector3f var12 = new Vector3f(ACROSS).add(0.0F, var3, 0.0F);
      Vector3f var13 = elbow(v(var4, var3, 0.0F), var12, v(3.4F, 7.0F, 2.0F));
      Vector3f var14 = new Vector3f(var12).sub(var13).normalize();
      Vector3f var15 = square(v(0.0F, -1.0F, 0.0F), var14);
      Vector3f var16 = new Vector3f(var14).cross(var15);
      if (var16.z > 0.0F) {
         var16.negate();
      }

      var5.left.set(var12);
      if (var6 && var1 < 1.8699999F) {
         float var17 = go(var1, 1.42F, 1.78F);
         Vector3f var18 = v(1.6F, 10.4F + var3, -8.2F);
         var5.left.set(mix(var18, var12, go(var1, 1.52F, 1.8699999F)));
         var5.box = new MedPose.Thing(v(0.4F, 9.6F + var3 + 9.0F * var17, -8.6F + 2.0F * var17), new Quaternionf(UPRIGHT).rotateX((float) (Math.PI / 10)));
         var5.lid = lid(var1);
         var5.lying = var1 < 1.02F;
         if (var17 > 0.96F) {
            var5.box = null;
         }
      }

      if (var6 && var1 < 2.76F) {
         Vector3f var25 = v(-0.6F, 7.6F + var3, -7.2F);
         Vector3f var27 = v(-1.6F, 8.0F + var3, -8.6F);
         Vector3f var28 = mix(var12, var13, 0.35F).add(new Vector3f(var15).mul(3.4F));
         Vector3f var29 = new Vector3f(var28).add(new Vector3f(var15).mul(3.2F));
         Vector3f var30 = mix(var25, v(-0.6F, 4.4F + var3, -10.2F), go(var1, 0.48F, 0.78F));
         var30 = mix(var30, var27, go(var1, 0.74F, 1.02F));
         var30 = mix(var30, var29, go(var1, 1.0799999F, 1.78F));
         var30 = mix(var30, var28, go(var1, 1.8199999F, 1.9399999F) * (1.0F - go(var1, 2.42F, 2.5800002F)));
         var30 = mix(var30, v(-8.5F, 11.5F + var3, -3.5F), go(var1, 2.5600002F, 2.72F));
         var5.right.set(var30).add(-1.6F, -0.2F, 0.8F);
         if (var1 > 1.02F && var1 < 2.72F) {
            Quaternionf var36 = axes(square(var14, var15), var15);
            var5.tube = new MedPose.Thing(new Vector3f(var30).sub(new Vector3f(var15).mul(1.2F)), var36);
            var5.squeeze = go(var1, 2.02F, 2.3400002F);
         }

         return var5;
      } else {
         float var24 = MedScript.wrapped(var0, var1);
         float var26 = (float) (Math.PI * 2) * MedScript.turns(var0) * var24;
         float var19 = go(var1, var10, var11 - 0.1F);
         Vector3f var20 = mix(var12, var13, 0.12F + 0.66F * var24);
         Vector3f var21 = new Vector3f(var15).mul((float)Math.cos(var26)).add(new Vector3f(var16).mul((float)Math.sin(var26)));
         Vector3f var22 = new Vector3f(var20).add(new Vector3f(var21).mul(4.0F));
         var22 = mix(var22, new Vector3f(var20).add(-6.4F, -1.6F, -2.2F), var19);
         var5.right.set(var22).add(new Vector3f(var14).mul(2.0F)).add(new Vector3f(var21).mul(0.6F * (1.0F - var19)));
         var5.roll = var1 > var11 + 0.22F ? null : new MedPose.Thing(var22, axes(var14, new Vector3f(var15)).rotateX(-var26 * 1.6F));
         if (var24 > 0.01F && var1 < var11) {
            float var23 = var26 - 0.95F * (1.0F - var19) - 0.35F;
            var5.from = new Vector3f(var20)
               .add(new Vector3f(var15).mul((float)Math.cos(var23)).add(new Vector3f(var16).mul((float)Math.sin(var23))).mul(2.8200002F));
            var5.to = new Vector3f(var22).sub(new Vector3f(var21).mul(1.2F * (1.0F - var19)));
            var5.wide = new Vector3f(var14).mul(1.1F);
         }

         return var5;
      }
   }

   static MedPose.On over(ExecutionScript.Body var0, int var1, float var2, double var3, double var5, double var7) {
      MedPose.On var9 = new MedPose.On();
      float var10 = (float)Math.sin((Math.PI * 2) * var2 / 0.62);
      float var11 = ease((float)var3);
      double var12 = Math.max(-4.0, Math.min(16.0, var5 - 12.5));
      var0.z = -var12 * var11;
      var0.hipY = 12.0 + 5.9 * var11;
      var0.hipZ = 1.2 * var11;
      var0.pitch = (0.74 + 0.02 * var10) * var11;
      var0.headPitch = 0.62 * var11;
      set(var0.rightFoot, -2.3, 24.0 - 0.8 * var11, 9.6 * var11);
      set(var0.leftFoot, 2.5, 24.0, -5.6 * var11);
      set(var0.rightKnee, -0.14, 0.1 + 0.9 * var11, -1.0 + 0.55 * var11);
      set(var0.leftKnee, 0.16, 0.1 - 0.3 * var11, -1.0);
      Vector3f var14 = v(0.0F, (float)(19.6 + Math.max(-3.0, Math.min(3.0, var7))), (float)(-var5));
      var14.z = Math.max(var14.z, (float)(var0.z - 12.5));
      float var17 = var2 - 0.4F;
      float var18 = var1 == 5 ? 1.45F : 1.0F;
      Vector3f var15;
      Vector3f var16;
      if (var1 == 3) {
         float var19 = 0.9F * Math.max(0.0F, var10);
         var16 = new Vector3f(var14).add(1.2F, -0.6F + var19, 0.3F);
         var15 = new Vector3f(var14).add(-1.2F, -1.0F + var19, 0.0F);
      } else {
         var16 = new Vector3f(var14).add(2.6F, -0.4F, 0.4F);
         if (var1 == 5 && var2 < 1.34F) {
            float var23 = go(var2, 0.6F, 0.7F) * (1.0F - go(var2, 1.0F, 1.14F));
            var15 = new Vector3f(var14).add(-1.0F, -3.6F + 1.7F * var23, 0.0F);
            var9.tube = new MedPose.Thing(new Vector3f(var15).add(0.4F, 1.6F, -0.8F), new Quaternionf(UPRIGHT).rotateZ(-0.25F));
            var9.squeeze = go(var2, 0.72F, 0.96F);
         } else {
            float var22 = (float)((Math.PI * 2) * Math.max(0.0F, var17) / 0.92F * var18);
            float var20 = (float)Math.cos(var22);
            float var21 = (float)Math.sin(var22);
            var15 = new Vector3f(var14).add(-2.4F + 0.5F * (float)Math.sin(var22 * 0.5F), -1.6F - 2.6F * var20, 3.2F * var21);
            var9.roll = new MedPose.Thing(new Vector3f(var15).add(0.8F, 0.5F * var20 + 0.4F, -0.5F * var21), new Quaternionf(UPRIGHT).rotateX(var22 * 1.6F));
            var9.from = new Vector3f(var14).add(0.2F, 0.2F, 0.0F);
            var9.to = new Vector3f(var9.roll.at).add(0.0F, 0.8F * var20, -0.8F * var21);
            var9.wide = v(1.1F, 0.0F, 0.0F);
         }
      }

      if (var1 == 5) {
         var9.box = new MedPose.Thing(v(-8.6F, 24.0F, (float)var0.z - 3.4F), new Quaternionf(UPRIGHT).rotateY(-0.5F));
         var9.lid = -112.0F * go(var2, 0.05F, 0.35F);
         var9.lying = var2 < 0.45F;
      }

      if (var11 < 0.8F) {
         var9.roll = var9.tube = var9.box = null;
         var9.from = null;
      }

      hand(var0.leftHand, HANGS_L, var16, var0, var11);
      hand(var0.rightHand, HANGS_R, var15, var0, var11);
      set(var0.leftElbow, 1.0 - 0.1 * var11, 0.35 + 0.1 * var11, 0.8 - 0.7 * var11);
      set(var0.rightElbow, -1.0 + 0.1 * var11, 0.35 + 0.1 * var11, 0.8 - 0.7 * var11);
      var9.left.set(var16);
      var9.right.set(var15);
      var9.leftOn = var9.rightOn = var11;
      return var9;
   }

   private static void hand(double[] var0, Vector3f var1, Vector3f var2, ExecutionScript.Body var3, float var4) {
      double[] var5 = var3.back(var1.x, var1.y, var1.z);
      var0[0] = var5[0] + (var2.x - var3.x - var5[0]) * var4;
      var0[1] = var5[1] + (var2.y - var5[1]) * var4;
      var0[2] = var5[2] + (var2.z - var3.z - var5[2]) * var4;
   }

   private static void set(double[] var0, double var1, double var3, double var5) {
      var0[0] = var1;
      var0[1] = var3;
      var0[2] = var5;
   }

   record Arm(Vector3f end, Vector3f along, Vector3f palm) {
   }

   static final class Near {
      MedPose.Arm left;
      MedPose.Arm right;
      MedPose.Thing roll;
      MedPose.Thing box;
      MedPose.Thing tube;
      Vector3f from;
      Vector3f to;
      Vector3f wide;
      float lid;
      float squeeze;
      boolean lying;

      MedPose.Near mirror() {
         MedPose.Arm var1 = this.left;
         this.left = turned(this.right);
         this.right = turned(var1);
         this.roll = turned(this.roll);
         this.box = turned(this.box);
         this.tube = turned(this.tube);

         for (Vector3f var5 : new Vector3f[]{this.from, this.to, this.wide}) {
            if (var5 != null) {
               var5.x = -var5.x;
            }
         }

         return this;
      }

      private static MedPose.Arm turned(MedPose.Arm var0) {
         return var0 == null ? null : new MedPose.Arm(flip(var0.end), flip(var0.along), flip(var0.palm));
      }

      private static MedPose.Thing turned(MedPose.Thing var0) {
         return var0 == null ? null : new MedPose.Thing(flip(var0.at), new Quaternionf(var0.turn.x, -var0.turn.y, -var0.turn.z, var0.turn.w));
      }

      private static Vector3f flip(Vector3f var0) {
         return new Vector3f(-var0.x, var0.y, var0.z);
      }
   }

   static final class On {
      final Vector3f left = new Vector3f();
      final Vector3f right = new Vector3f();
      float leftOn;
      float rightOn;
      MedPose.Thing roll;
      MedPose.Thing box;
      MedPose.Thing tube;
      Vector3f from;
      Vector3f to;
      Vector3f wide;
      float lid;
      float squeeze;
      boolean lying;
   }

   record Thing(Vector3f at, Quaternionf turn) {
      Vector3f point(float var1, float var2, float var3, float var4) {
         return this.turn.transform(new Vector3f(var1, var2, var3).mul(var4)).add(this.at);
      }
   }
}
