package com.flpv.client.axe;

import com.flpv.kit.client.KitArms;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class TwoHands {
   private static final float[] RIGHT = new float[]{0.5F, -0.72F, -0.02F};
   private static final float[] LEFT = new float[]{-0.44F, -0.8F, -0.1F};
   private static final float HAND = 8.6F;
   private static final float SIZE = 0.84F;
   private static final float TAKE_TICKS = 9.0F;
   private static float run;
   private static float runO;
   private static int since = -100;
   private static Item held;

   private TwoHands() {
   }

   private static TwoHands.Held place(float[] var0, int var1) {
      Vector3f var2 = new Vector3f(var0[var1 + 3], var0[var1 + 4], var0[var1 + 5]).normalize();
      Vector3f var3 = new Vector3f(-var0[var1 + 6], -var0[var1 + 7], -var0[var1 + 8]);
      var3.sub(new Vector3f(var2).mul(var3.dot(var2))).normalize();
      return new TwoHands.Held(
         new Vector3f(var0[var1], var0[var1 + 1], var0[var1 + 2]),
         new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(var2).cross(var3), var2, var3)),
         var0[var1 + 9]
      );
   }

   static TwoHands.Held blow(float[][] var0, float var1, int var2) {
      int var3 = 1;

      while (var3 < var0.length - 1 && var0[var3][0] < var1) {
         var3++;
      }

      float var4 = Mth.clamp((var1 - var0[var3 - 1][0]) / (var0[var3][0] - var0[var3 - 1][0]), 0.0F, 1.0F);
      return place(var0[var3 - 1], 1).to(place(var0[var3], 1), var3 == var2 ? var4 * var4 : var4 * var4 * (3.0F - 2.0F * var4));
   }

   static void tick(LocalPlayer var0, boolean var1) {
      Item var2 = var1 ? var0.getMainHandItem().getItem() : null;
      if (var2 != held) {
         since = var0.tickCount;
         runO = 0.0F;
         run = 0.0F;
      }

      held = var2;
      runO = run;
      run = run + ((var0.isSprinting() && var0.onGround() ? 1.0F : 0.0F) - run) * 0.28F;
   }

   public static TwoHands.Held now(LocalPlayer var0, float var1, float[][] var2, int var3, float var4, float[] var5, float[] var6) {
      float var7 = var0.tickCount + var1;
      TwoHands.Held var8;
      if (var4 >= 0.0F) {
         var8 = blow(var2, var4, var3);
      } else {
         var8 = place(var2[0], 1);
         float var9 = Mth.lerp(var1, runO, run);
         if (var9 > 0.002F) {
            var8 = var8.to(place(var5, 0), var9 * var9 * (3.0F - 2.0F * var9));
         }

         float var10 = (var0.walkDist + (var0.walkDist - var0.walkDistO) * var1) * (float) Math.PI;
         float var11 = Mth.lerp(var1, var0.oBob, var0.bob) * (1.0F + 0.8F * var9);
         var8.hand
            .add(
               0.16F * var11 * Mth.sin(var10),
               -0.1F * var11 * Math.abs(Mth.cos(var10)) + 0.005F * Mth.sin(var7 * 0.09F),
               0.05F * var11 * Mth.cos(var10)
            );
         var8.turn
            .premul(
               new Quaternionf()
                  .rotationZ(-0.55F * var11 * Mth.sin(var10 - 0.7F))
                  .rotateX(0.012F * Mth.sin(var7 * 0.09F + 0.8F) + 0.35F * var11 * Mth.cos(2.0F * var10))
            );
      }

      float var12 = (var7 - since) / 9.0F;
      if (var12 < 1.0F) {
         var12 = Math.max(0.0F, var12) - 1.0F;
         var8 = place(var6, 0).to(var8, 1.0F + 2.2F * var12 * var12 * var12 + 1.2F * var12 * var12);
      }

      return var8;
   }

   public static Vector3f upper(TwoHands.Held var0, float var1) {
      return var0.turn.transform(new Vector3f(0.0F, (var0.slide - var1) / 16.0F, 0.0F)).add(var0.hand);
   }

   public static Matrix4f arm(Vector3f var0, boolean var1) {
      float[] var2 = var1 ? RIGHT : LEFT;
      Vector3f var3 = new Vector3f(var0.x - var2[0], var0.y - var2[1], var0.z - var2[2]).normalize();
      Vector3f var4 = new Vector3f(0.0F, -1.0F, 0.0F);
      if (Math.abs(var3.y) > 0.92F) {
         var4.set(0.0F, 0.0F, 1.0F);
      }

      var4.sub(new Vector3f(var3).mul(var4.dot(var3))).normalize();
      return new Matrix4f()
         .translate(var0)
         .rotate(new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(var3).cross(var4), var3, var4)))
         .scale(0.84F)
         .translate((var1 ? 1.0F : -1.0F) / 16.0F, -0.5375F, 0.0F);
   }

   public static void apply(PoseStack var0, Matrix4f var1) {
      Vector3f var2 = var1.getTranslation(new Vector3f());
      var0.translate(var2.x, var2.y, var2.z);
      var0.mulPose(var1.getNormalizedRotation(new Quaternionf()));
      float var3 = var1.getScale(new Vector3f()).x;
      var0.scale(var3, var3, var3);
   }

   public static Matrix4f between(Matrix4f var0, Matrix4f var1, float var2) {
      return new Matrix4f()
         .translate(var0.getTranslation(new Vector3f()).lerp(var1.getTranslation(new Vector3f()), var2))
         .rotate(var0.getNormalizedRotation(new Quaternionf()).slerp(var1.getNormalizedRotation(new Quaternionf()), var2))
         .scale(Mth.lerp(var2, var0.getScale(new Vector3f()).x, var1.getScale(new Vector3f()).x));
   }

   public static void drawArm(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, Matrix4f var4, boolean var5) {
      var0.pushPose();
      apply(var0, var4);
      KitArms.arm(var0, var1, var2, var3, var5);
      var0.popPose();
   }

   public record Held(Vector3f hand, Quaternionf turn, float slide) {
      public TwoHands.Held to(TwoHands.Held var1, float var2) {
         return new TwoHands.Held(
            new Vector3f(this.hand).lerp(var1.hand, var2), new Quaternionf(this.turn).slerp(var1.turn, var2), Mth.lerp(var2, this.slide, var1.slide)
         );
      }
   }
}
