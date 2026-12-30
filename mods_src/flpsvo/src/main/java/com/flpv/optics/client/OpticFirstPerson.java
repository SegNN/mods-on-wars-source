package com.flpv.optics.client;

import com.flpv.optics.OpticItem;
import com.flpv.optics.OpticKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

final class OpticFirstPerson {
   private static final OpticFirstPerson.Pose BINOCULARS_REST = new OpticFirstPerson.Pose(-0.16F, 0.3F, 0.08F, -8.0F, 20.0F, 0.0F, 0.75F);
   private static final OpticFirstPerson.Pose BINOCULARS_EYE = new OpticFirstPerson.Pose(-0.56F, 0.5F, 0.56F, 0.0F, 0.0F, 0.0F, 1.0F);
   private static final OpticFirstPerson.Pose RANGEFINDER_REST = new OpticFirstPerson.Pose(-0.18F, 0.3F, 0.08F, -8.0F, 24.0F, 0.0F, 0.8F);
   private static final OpticFirstPerson.Pose RANGEFINDER_EYE = new OpticFirstPerson.Pose(-0.52F, 0.5F, 0.62F, 0.0F, 0.0F, 0.0F, 1.0F);

   private OpticFirstPerson() {
   }

   static boolean apply(PoseStack var0, LocalPlayer var1, HumanoidArm var2, ItemStack var3, float var4, float var5, float var6) {
      if (var3.getItem() instanceof OpticItem var7) {
         OpticKind var21 = var7.kind();
         float var9 = OpticClient.kind() == var21 ? OpticClient.raiseEased() : 0.0F;
         float var10 = 1.0F - var9;
         int var11 = var2 == HumanoidArm.RIGHT ? 1 : -1;
         OpticFirstPerson.Pose var12 = var21 == OpticKind.RANGEFINDER ? RANGEFINDER_REST : BINOCULARS_REST;
         OpticFirstPerson.Pose var13 = var21 == OpticKind.RANGEFINDER ? RANGEFINDER_EYE : BINOCULARS_EYE;
         float var14 = Mth.sqrt(var6);
         var0.translate(
            var11 * -0.4F * Mth.sin(var14 * (float) Math.PI) * var10,
            0.2F * Mth.sin(var14 * (float) Math.PI * 2.0F) * var10,
            -0.2F * Mth.sin(var6 * (float) Math.PI) * var10
         );
         var0.translate(var11 * 0.56F, -0.52F + var5 * -0.6F, -0.72F);
         float var15 = Mth.sin(var6 * var6 * (float) Math.PI);
         float var16 = Mth.sin(var14 * (float) Math.PI);
         var0.mulPose(Axis.YP.rotationDegrees(var11 * (45.0F + var15 * -20.0F) * var10));
         var0.mulPose(Axis.ZP.rotationDegrees(var11 * var16 * -20.0F * var10));
         var0.mulPose(Axis.XP.rotationDegrees(var16 * -80.0F * var10));
         var0.mulPose(Axis.YP.rotationDegrees(var11 * -45 * var10));
         float var17 = Mth.clamp(var9 / 0.85F, 0.0F, 1.0F);
         var0.translate(var11 * Mth.lerp(var17, var12.x, var13.x), Mth.lerp(var17, var12.y, var13.y), Mth.lerp(var17, var12.z, var13.z));
         Quaternionf var18 = new Quaternionf()
            .rotationYXZ((float)Math.toRadians(var11 * var12.yaw), (float)Math.toRadians(var12.pitch), (float)Math.toRadians(var11 * var12.roll));
         Quaternionf var19 = new Quaternionf()
            .rotationYXZ((float)Math.toRadians(var11 * var13.yaw), (float)Math.toRadians(var13.pitch), (float)Math.toRadians(var11 * var13.roll));
         var0.mulPose(var18.slerp(var19, var17));
         float var20 = Mth.lerp(var17, var12.scale, var13.scale);
         var0.scale(var20, var20, var20);
         return true;
      } else {
         return false;
      }
   }

   private record Pose(float x, float y, float z, float pitch, float yaw, float roll, float scale) {
   }
}
