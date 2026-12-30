package com.flpv.client.face;

import org.joml.Quaternionf;
import org.joml.Vector3f;

final class DrinkPose {
   static final float GRIP = 2.7F;
   static final Vector3f LIP = new Vector3f(0.0F, 6.36F, 0.86F);
   static final Vector3f RING = new Vector3f(0.0F, 6.26F, -0.52F);
   static final Vector3f HINGE = new Vector3f(0.0F, 6.24F, 0.02F);
   private static final float RAD = (float) (Math.PI / 180.0);

   private DrinkPose() {
   }

   private static Quaternionf turn(float var0, float var1, float var2) {
      return new Quaternionf().rotationY(var2 * (float) (Math.PI / 180.0)).rotateX(var1 * (float) (Math.PI / 180.0)).rotateZ(var0 * (float) (Math.PI / 180.0));
   }

   private static Vector3f mix(Vector3f var0, Vector3f var1, float var2) {
      return new Vector3f(var0).lerp(var1, var2);
   }

   static DrinkPose.Can near(float var0, float var1, float var2, float var3, float var4, float var5, float var6) {
      Quaternionf var7 = turn(-5.0F * var0, -9.0F, -24.0F * var0)
         .slerp(turn(-2.0F * var0, 24.0F, -9.0F * var0), var1)
         .slerp(turn(3.0F * var0, var3, 0.0F), var2);
      var7.rotateZ(var4 * var0).rotateX(var5);
      Vector3f var8 = new Vector3f(-0.012F * var0, -0.156F, -0.15F).sub(var7.transform(new Vector3f(LIP).mul(var6)));
      Vector3f var9 = mix(new Vector3f(0.285F * var0, -0.345F, -0.55F), new Vector3f(0.06F * var0, -0.25F, -0.5F), var1).lerp(var8, var2);
      float var10 = var2 * (1.0F - var2);
      return new DrinkPose.Can(var9.add(0.05F * var0 * var10, -0.1F * var10, -0.1F * var10), var7);
   }

   static DrinkPose.Arm hold(DrinkPose.Can var0, float var1, float var2, float var3, float var4) {
      Vector3f var5 = var0.point(new Vector3f(0.0F, 2.7F, 0.0F), var3);
      Vector3f var6 = mix(new Vector3f(0.44F * var1, -0.74F, -0.04F), new Vector3f(0.27F * var1, -0.8F, -0.36F), var2);
      Vector3f var7 = new Vector3f(var5).sub(var6).normalize();
      Vector3f var8 = var0.turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      Vector3f var9 = var1 > 0.0F ? new Vector3f(var8).cross(var7) : new Vector3f(var7).cross(var8);
      var9.normalize();
      return new DrinkPose.Arm(var5.sub(new Vector3f(var9).mul((var4 + 0.35F + 0.6F * var2) * var3)).add(new Vector3f(var7).mul(1.5F * var3)), var7, var9);
   }

   static DrinkPose.Arm other(DrinkPose.Can var0, float var1, float var2, float var3, float var4) {
      Vector3f var5 = var0.point(ring(var3), var4);
      Vector3f var6 = new Vector3f(0.4F * var1, 0.62F, -0.68F).normalize();
      Vector3f var7 = new Vector3f(var1, 0.0F, 0.0F);
      var7.sub(new Vector3f(var6).mul(var7.dot(var6))).normalize();
      Vector3f var8 = var5.sub(new Vector3f(var7).mul(2.05F * var4)).add(new Vector3f(var6).mul(0.1F * var4)).add(0.0F, -0.35F * var4, 0.0F);
      return new DrinkPose.Arm(var8.add(-0.17F * var1 * (1.0F - var2), -0.5F * (1.0F - var2), 0.1F * (1.0F - var2)), var6, var7);
   }

   static Vector3f ring(float var0) {
      return new Quaternionf().rotationX(var0 * (float) (Math.PI / 180.0)).transform(new Vector3f(RING).sub(HINGE)).add(HINGE);
   }

   static DrinkPose.Can on(float var0, float var1, float var2, float var3, float var4, float var5, Quaternionf var6, Vector3f var7, float var8) {
      Quaternionf var9 = new Quaternionf().rotationZ((float) Math.PI);
      Quaternionf var10 = new Quaternionf()
         .rotationY(-14.0F * var0 * (float) (Math.PI / 180.0))
         .mul(var9)
         .slerp(new Quaternionf().rotationY(-4.0F * var0 * (float) (Math.PI / 180.0)).mul(var9).rotateX(0.27925268F), var1)
         .slerp(new Quaternionf(var6).mul(var9).rotateX(var3 * (float) (Math.PI / 180.0)), var2);
      var10.rotateZ(var4 * var0).rotateX(var5);
      Vector3f var11 = var6.transform(new Vector3f(0.0F, -1.05F, -4.15F)).add(var7);
      Vector3f var12 = var11.sub(var10.transform(new Vector3f(LIP)));
      Vector3f var13 = mix(new Vector3f(-6.2F * var0, 11.6F + var8, -4.0F), new Vector3f(-1.6F * var0, 8.6F + var8, -7.4F), var1).lerp(var12, var2);
      float var14 = var2 * (1.0F - var2);
      return new DrinkPose.Can(var13.add(0.0F, 1.2F * var14, -5.0F * var14), var10);
   }

   static Vector3f palmOn(DrinkPose.Can var0, float var1) {
      return var0.point(new Vector3f(0.0F, 2.4F, 0.0F), 1.0F).add(-2.7F * var1, 0.2F, 0.4F);
   }

   static Vector3f otherOn(DrinkPose.Can var0, float var1, float var2) {
      return var0.point(ring(var2), 1.0F).add(2.3F * var1, -1.7F, -0.2F);
   }

   record Arm(Vector3f end, Vector3f along, Vector3f palm) {
   }

   record Can(Vector3f at, Quaternionf turn) {
      Vector3f point(Vector3f var1, float var2) {
         return this.turn.transform(new Vector3f(var1).mul(var2)).add(this.at);
      }
   }
}
