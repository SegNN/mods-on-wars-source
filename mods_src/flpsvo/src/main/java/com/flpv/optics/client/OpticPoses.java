package com.flpv.optics.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.util.Mth;

final class OpticPoses {
   static final ArmPose BINOCULARS = create();
   static final ArmPose RANGEFINDER = ArmPose.SPYGLASS;

   private OpticPoses() {
   }

   static void init() {
   }

   private static ArmPose create() {
      try {
         return ArmPose.create("KPK_BINOCULARS", true, (var0, var1x, var2) -> raiseBoth(var0, var1x.isCrouching()));
      } catch (IllegalStateException var1) {
         return ArmPose.CROSSBOW_HOLD;
      }
   }

   private static void raiseBoth(HumanoidModel<?> var0, boolean var1) {
      float var2 = Mth.clamp(var0.head.xRot - 1.85F - (var1 ? 0.26F : 0.0F), -2.4F, 3.3F);
      var0.rightArm.xRot = var2;
      var0.leftArm.xRot = var2;
      var0.rightArm.yRot = var0.head.yRot - 0.62F;
      var0.leftArm.yRot = var0.head.yRot + 0.62F;
      var0.rightArm.zRot = 0.0F;
      var0.leftArm.zRot = 0.0F;
   }
}
